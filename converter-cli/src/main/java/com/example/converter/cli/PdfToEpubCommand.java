package com.example.converter.cli;

import com.example.converter.core.BatchPdfConversionService;
import com.example.converter.core.ExecutionMode;
import com.example.converter.core.ImageFormat;
import com.example.converter.core.Pdf2EpubExConverter;
import com.example.converter.core.Pdf2EpubExSettings;
import com.example.converter.core.PdfConversionOptions;
import com.example.converter.core.PdfConversionRequest;
import com.example.converter.core.PdfConversionResult;
import com.example.converter.core.PdfToEpubConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

@CommandLine.Command(name = "pdf-epub", mixinStandardHelpOptions = true, version = "1.0", description = "Batch convert PDF files to fixed-layout EPUB using pdf2epubEX.")
public class PdfToEpubCommand implements Callable<Integer> {

    private static final Logger log = LoggerFactory.getLogger(PdfToEpubCommand.class);

    @CommandLine.Parameters(arity = "1..*", paramLabel = "PDF", description = "One or more PDF files to convert")
    private List<Path> inputPdfs;

    @CommandLine.Option(names = "--mode", defaultValue = "DOCKER", description = "Execution mode: ${COMPLETION-CANDIDATES}")
    private ExecutionMode executionMode;

    @CommandLine.Option(names = "--docker-image", defaultValue = "pdf-epub-converter/pdf2epub:local", description = "Docker image used in DOCKER mode")
    private String dockerImage;

    @CommandLine.Option(names = "--docker-extra-arg", description = "Additional docker run argument", split = ",")
    private List<String> dockerExtraArgs = new ArrayList<>();

    @CommandLine.Option(names = "--local-exec", description = "Path to pdf2epubEX executable when using LOCAL mode")
    private Path localExecutable;

    @CommandLine.Option(names = "--image-format", defaultValue = "JPG", description = "Image format used inside EPUB: ${COMPLETION-CANDIDATES}")
    private ImageFormat imageFormat;

    @CommandLine.Option(names = "--dpi", defaultValue = "150", description = "Bitmap DPI when image-format is png or jpg")
    private int dpi;

    @CommandLine.Option(names = "--show-pdf-info", defaultValue = "false", description = "Request verbose PDF info from pdf2epubEX")
    private boolean showPdfInfo;

    @CommandLine.Option(names = "--title", description = "Override title metadata")
    private String title;

    @CommandLine.Option(names = "--author", description = "Override author metadata")
    private String author;

    @CommandLine.Option(names = "--publisher", description = "Override publisher metadata")
    private String publisher;

    @CommandLine.Option(names = "--year", description = "Override publication year metadata")
    private String year;

    @CommandLine.Option(names = "--language", description = "Override language metadata")
    private String language;

    @CommandLine.Option(names = "--isbn", description = "Override ISBN metadata")
    private String isbn;

    @CommandLine.Option(names = "--subject", description = "Override subject metadata")
    private String subject;

    @CommandLine.Option(names = "--output-dir", description = "Directory where the generated EPUB files should be moved")
    private Path outputDirectory;

    @CommandLine.Option(names = "--output-name", description = "Explicit EPUB file name (applied when converting a single PDF)")
    private String outputName;

    @CommandLine.Option(names = "--respond-reflow", defaultValue = "false", description = "Send fixed-layout answer when the reflow question appears")
    private boolean respondReflow;

    @Override
    public Integer call() {
        validateOptions();

        Pdf2EpubExSettings settings = Pdf2EpubExSettings.builder()
                .executionMode(executionMode)
                .dockerImage(dockerImage)
                .dockerExtraArgs(dockerExtraArgs)
                .localExecutable(localExecutable)
                .respondToReflowPrompt(respondReflow)
                .build();

        PdfConversionOptions options = buildOptions();
        PdfToEpubConverter converter = new Pdf2EpubExConverter(settings, line -> System.out.println(line));
        BatchPdfConversionService batchService = new BatchPdfConversionService(converter);

        List<PdfConversionRequest> requests = new ArrayList<>();
        for (Path pdf : inputPdfs) {
            Path absolutePdf = pdf.toAbsolutePath().normalize();
            PdfConversionRequest.Builder builder = PdfConversionRequest.builder(absolutePdf)
                    .options(options);
            if (outputName != null && inputPdfs.size() == 1) {
                builder.targetFileName(outputName);
            }
            requests.add(builder.build());
        }

        List<PdfConversionResult> results = batchService.convertAll(requests);
        postProcess(results);
        log.info("Converted {} file(s)", results.size());
        return 0;
    }

    private void postProcess(List<PdfConversionResult> results) {
        if (outputDirectory == null) {
            return;
        }
        Path targetDir = outputDirectory.toAbsolutePath().normalize();
        if (!Files.exists(targetDir)) {
            try {
                Files.createDirectories(targetDir);
            } catch (Exception e) {
                throw new IllegalStateException("Unable to create output directory " + targetDir, e);
            }
        }
        for (PdfConversionResult result : results) {
            Path destination = targetDir.resolve(result.getOutputFile().getFileName());
            try {
                Files.move(result.getOutputFile(), destination);
                log.info("Moved {} to {}", result.getOutputFile(), destination);
            } catch (Exception e) {
                throw new IllegalStateException("Failed to move " + result.getOutputFile() + " to " + destination, e);
            }
        }
    }

    private PdfConversionOptions buildOptions() {
        PdfConversionOptions.Builder builder = PdfConversionOptions.builder()
                .imageFormat(imageFormat)
                .dpi(dpi)
                .showPdfInfo(showPdfInfo);
        builder.title(title);
        builder.author(author);
        builder.publisher(publisher);
        builder.publicationYear(year);
        builder.language(language);
        builder.isbn(isbn);
        builder.subject(subject);
        return builder.build();
    }

    private void validateOptions() {
        if (executionMode == ExecutionMode.LOCAL && localExecutable == null) {
            throw new IllegalArgumentException("--local-exec must be provided in LOCAL mode");
        }
        if (inputPdfs.size() > 1 && outputName != null) {
            throw new IllegalArgumentException("--output-name can only be used when converting a single PDF");
        }
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new PdfToEpubCommand()).execute(args);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }
}
