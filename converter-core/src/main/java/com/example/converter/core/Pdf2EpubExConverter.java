package com.example.converter.core;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * pdf2epubEX-backed converter implementation.
 */
public class Pdf2EpubExConverter implements PdfToEpubConverter {

    private static final Logger log = LoggerFactory.getLogger(Pdf2EpubExConverter.class);

    private final Pdf2EpubExSettings settings;
    private final Consumer<String> liveLogConsumer;

    public Pdf2EpubExConverter(Pdf2EpubExSettings settings) {
        this(settings, null);
    }

    public Pdf2EpubExConverter(Pdf2EpubExSettings settings, Consumer<String> liveLogConsumer) {
    this.settings = Objects.requireNonNull(settings, "settings");
        this.liveLogConsumer = liveLogConsumer;
    }

    @Override
    public PdfConversionResult convert(PdfConversionRequest request) {
        validateRequest(request);
        Path pdf = request.getSourcePdf().toAbsolutePath().normalize();
        Path workingDir = request.getWorkingDirectory().toAbsolutePath().normalize();
        ensureFileWithinDirectory(pdf, workingDir);
        Instant started = Instant.now();
        Set<Path> existing = listExistingEpubs(workingDir);

        List<String> command = buildCommand(request);
        log.debug("Launching pdf2epubEX using command: {}", command);

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(workingDir.toFile());
        builder.redirectErrorStream(true);

        List<String> logs = new CopyOnWriteArrayList<>();

        try {
            Process process = builder.start();
            try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8))) {
                for (String answer : buildAnswers(request)) {
                    writer.write(answer);
                    writer.write('\n');
                    writer.flush();
                }
            }

            Thread collector = new Thread(() -> collectOutput(process.getInputStream(), logs));
            collector.setName("pdf2epubex-output");
            collector.setDaemon(true);
            collector.start();

            int exitCode = process.waitFor();
            collector.join();

            if (exitCode != 0) {
                throw new PdfConversionException("pdf2epubEX exited with code " + exitCode + "\n" + String.join(System.lineSeparator(), logs));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PdfConversionException("Execution interrupted", e);
        } catch (IOException e) {
            throw new PdfConversionException("Failed to execute pdf2epubEX", e);
        }

        Path produced = locateGeneratedFile(workingDir, existing)
                .orElseThrow(() -> new PdfConversionException("Conversion succeeded but no EPUB file was produced"));

        Path finalTarget = produced;
        if (request.getTargetFileName().isPresent()) {
            finalTarget = workingDir.resolve(request.getTargetFileName().get());
            try {
                Files.move(produced, finalTarget);
            } catch (IOException e) {
                throw new PdfConversionException("Failed to rename generated EPUB", e);
            }
        }

        Instant finished = Instant.now();
        logs.add("Generated EPUB: " + finalTarget);
        return new PdfConversionResult(finalTarget, started, finished, logs);
    }

    private void collectOutput(InputStream inputStream, List<String> logs) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                logs.add(line);
                if (liveLogConsumer != null) {
                    liveLogConsumer.accept(line);
                }
            }
        } catch (IOException e) {
            log.warn("Failed to read pdf2epubEX output", e);
        }
    }

    private List<String> buildCommand(PdfConversionRequest request) {
        Path pdf = request.getSourcePdf().toAbsolutePath().normalize();
        Path workingDir = request.getWorkingDirectory().toAbsolutePath().normalize();

        return switch (settings.getExecutionMode()) {
            case DOCKER -> buildDockerCommand(pdf, workingDir);
            case LOCAL -> buildLocalCommand(pdf);
        };
    }

    private List<String> buildDockerCommand(Path pdf, Path workingDir) {
        List<String> command = new ArrayList<>();
        command.add("docker");
        command.add("run");
        command.add("--rm");
        command.add("-i");
        command.add("-v");
        command.add(workingDir.toString() + ":/temp");
        command.addAll(settings.getDockerExtraArgs());
        command.add(settings.getDockerImage());
        command.add("pdf2epubEX");
        command.add(pdf.getFileName().toString());
        return command;
    }

    private List<String> buildLocalCommand(Path pdf) {
        List<String> command = new ArrayList<>();
        Path executable = settings.getLocalExecutable();
        command.add(executable.toString());
        command.add(pdf.toString());
        return command;
    }

    private List<String> buildAnswers(PdfConversionRequest request) {
        PdfConversionOptions options = request.getOptions();
        List<String> answers = new ArrayList<>();
        if (settings.isRespondToReflowPrompt()) {
            answers.add("f");
        }
        answers.add(options.isShowPdfInfo() ? "y" : "n");
        answers.add(options.getImageFormat().getCliValue());
        if (options.getImageFormat() != ImageFormat.SVG) {
            answers.add(Integer.toString(options.getDpi()));
        }
        answers.add(options.getTitle().orElse(StringUtils.EMPTY));
        answers.add(options.getAuthor().orElse(StringUtils.EMPTY));
        answers.add(options.getPublisher().orElse(StringUtils.EMPTY));
        answers.add(options.getPublicationYear().orElse(StringUtils.EMPTY));
        answers.add(options.getLanguage().orElse(StringUtils.EMPTY));
        answers.add(options.getIsbn().orElse(StringUtils.EMPTY));
        answers.add(options.getSubject().orElse(StringUtils.EMPTY));
        return answers;
    }

    private void validateRequest(PdfConversionRequest request) {
        if (!Files.exists(request.getSourcePdf())) {
            throw new PdfConversionException("Source PDF does not exist: " + request.getSourcePdf());
        }
        if (!Files.isRegularFile(request.getSourcePdf())) {
            throw new PdfConversionException("Source PDF is not a file: " + request.getSourcePdf());
        }
        if (!request.getSourcePdf().toString().toLowerCase().endsWith(".pdf")) {
            throw new PdfConversionException("Source file must have .pdf extension: " + request.getSourcePdf());
        }
        if (!Files.isDirectory(request.getWorkingDirectory())) {
            throw new PdfConversionException("Working directory does not exist: " + request.getWorkingDirectory());
        }
    }

    private void ensureFileWithinDirectory(Path file, Path directory) {
        if (!file.startsWith(directory)) {
            throw new PdfConversionException("Source PDF must reside in the working directory or its subdirectories");
        }
    }

    private Set<Path> listExistingEpubs(Path workingDir) {
        try {
            return Files.list(workingDir)
                    .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".epub"))
                    .collect(Collectors.toCollection(HashSet::new));
        } catch (IOException e) {
            throw new PdfConversionException("Failed to inspect working directory", e);
        }
    }

    private java.util.Optional<Path> locateGeneratedFile(Path workingDir, Set<Path> existingBefore) {
        try {
            return Files.list(workingDir)
                    .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".epub"))
                    .filter(path -> !existingBefore.contains(path))
                    .sorted((a, b) -> Long.compare(b.toFile().lastModified(), a.toFile().lastModified()))
                    .findFirst();
        } catch (IOException e) {
            throw new PdfConversionException("Failed to inspect generated EPUB files", e);
        }
    }
}
