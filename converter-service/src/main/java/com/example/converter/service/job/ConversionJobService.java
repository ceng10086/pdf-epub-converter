package com.example.converter.service.job;

import com.example.converter.core.Pdf2EpubExConverter;
import com.example.converter.core.Pdf2EpubExSettings;
import com.example.converter.core.PdfConversionRequest;
import com.example.converter.core.PdfConversionResult;
import com.example.converter.core.PdfToEpubConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

@Service
public class ConversionJobService {

    private static final Logger log = LoggerFactory.getLogger(ConversionJobService.class);

    private final Pdf2EpubExSettings settings;
    private final Map<UUID, ConversionJob> jobs = new ConcurrentHashMap<>();
    private final ExecutorService executor;

    public ConversionJobService(Pdf2EpubExSettings settings) {
        this.settings = settings;
        this.executor = Executors.newFixedThreadPool(Math.max(2, Runtime.getRuntime().availableProcessors() / 2), threadFactory());
    }

    public ConversionJob submit(ConversionJobRequest request) {
        UUID id = UUID.randomUUID();
        ConversionJob job = new ConversionJob(id, request, Instant.now());
        jobs.put(id, job);
        executor.submit(() -> execute(job));
        return job;
    }

    public Optional<ConversionJob> find(UUID id) {
        return Optional.ofNullable(jobs.get(id));
    }

    private void execute(ConversionJob job) {
        job.markRunning();
        job.appendLog("Job started");
        try {
            PdfToEpubConverter converter = new Pdf2EpubExConverter(settings, job::appendLog);
            var results = new ArrayList<PdfConversionResult>();
            for (ConversionTaskDefinition task : job.getRequest().tasks()) {
                job.appendLog("Converting " + task.pdfPath());
                PdfConversionRequest.Builder builder = PdfConversionRequest.builder(task.pdfPath())
                        .options(job.getRequest().options());
                task.outputFileName().ifPresent(builder::targetFileName);
                PdfConversionRequest request = builder.build();
                PdfConversionResult result = converter.convert(request);
                results.add(result);
                job.appendLog("Finished " + task.pdfPath());
                task.outputDirectory().ifPresent(dir -> move(result, dir, job));
            }
            job.appendLog("Job completed successfully");
            job.markSucceeded(results);
        } catch (Exception ex) {
            log.error("Job {} failed", job.getId(), ex);
            job.appendLog("Job failed: " + ex.getMessage());
            job.markFailed(ex);
        }
    }

    private void move(PdfConversionResult result, Path directory, ConversionJob job) {
        try {
            Path targetDir = directory.toAbsolutePath().normalize();
            if (!Files.exists(targetDir)) {
                Files.createDirectories(targetDir);
            }
            Path destination = targetDir.resolve(result.getOutputFile().getFileName());
            Files.move(result.getOutputFile(), destination);
            job.appendLog("Moved file to " + destination);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to move output file", e);
        }
    }

    private ThreadFactory threadFactory() {
        return runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("conversion-job-" + thread.getId());
            thread.setDaemon(true);
            return thread;
        };
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }
}
