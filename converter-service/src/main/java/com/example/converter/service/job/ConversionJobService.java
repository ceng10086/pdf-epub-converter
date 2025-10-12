package com.example.converter.service.job;

import com.example.converter.core.Pdf2EpubExConverter;
import com.example.converter.core.Pdf2EpubExSettings;
import com.example.converter.core.PdfConversionOptions;
import com.example.converter.core.PdfConversionRequest;
import com.example.converter.core.PdfConversionResult;
import com.example.converter.core.PdfToEpubConverter;
import com.example.converter.service.config.ConverterProperties;
import com.example.converter.service.persistence.ConversionJobEntity;
import com.example.converter.service.persistence.ConversionJobLogEntity;
import com.example.converter.service.persistence.ConversionJobLogRepository;
import com.example.converter.service.persistence.ConversionJobRepository;
import com.example.converter.service.persistence.ConversionTaskEntity;
import com.example.converter.service.persistence.ConversionTaskRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class ConversionJobService {

    private static final Logger log = LoggerFactory.getLogger(ConversionJobService.class);

    private final ConversionJobRepository jobRepository;
    private final ConversionTaskRepository taskRepository;
    private final ConversionJobLogRepository logRepository;
    private final Pdf2EpubExSettings settings;
    private final ExecutorService workerPool;
    private final ExecutorService dispatcher;
    private final int maxConcurrent;
    private final long pollIntervalMillis;
    private final AtomicInteger activeWorkers = new AtomicInteger();
    private final TransactionTemplate transactionTemplate;

    public ConversionJobService(ConversionJobRepository jobRepository,
                                ConversionTaskRepository taskRepository,
                                ConversionJobLogRepository logRepository,
                                Pdf2EpubExSettings settings,
                                ConverterProperties properties,
                                PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.taskRepository = taskRepository;
        this.logRepository = logRepository;
        this.settings = settings;
        this.maxConcurrent = Math.max(1, properties.getWorker().getMaxConcurrent());
        this.pollIntervalMillis = Math.max(500L, properties.getWorker().getPollIntervalMillis());
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.workerPool = Executors.newFixedThreadPool(this.maxConcurrent, runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("conversion-worker-" + thread.getId());
            thread.setDaemon(true);
            return thread;
        });
        this.dispatcher = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("conversion-dispatcher");
            thread.setDaemon(true);
            return thread;
        });
    }

    @PostConstruct
    public void startDispatcher() {
        dispatcher.submit(this::dispatchLoop);
    }

    @PreDestroy
    public void shutdown() {
        dispatcher.shutdownNow();
        workerPool.shutdownNow();
    }

    @Transactional
    public ConversionJobView submit(ConversionJobRequest request) {
        if (request.tasks().isEmpty()) {
            throw new IllegalArgumentException("At least one conversion task is required");
        }
        Instant now = Instant.now();
        ConversionJobEntity job = new ConversionJobEntity();
        job.setId(UUID.randomUUID());
        job.setCreatedAt(now);
        job.setStatus(ConversionStatus.PENDING);
        job.setTotalTasks(request.tasks().size());
        job.setCompletedTasks(0);
        job.applyOptions(request.options());
        jobRepository.save(job);

        int index = 0;
        for (ConversionTaskDefinition definition : request.tasks()) {
            validateTask(definition);
            ConversionTaskEntity task = new ConversionTaskEntity();
            task.setJob(job);
            task.setOrderIndex(index++);
            task.setPdfPath(definition.pdfPath().toString());
            task.setOutputDirectory(definition.outputDirectory().map(Path::toString).orElse(null));
            task.setOutputFileName(definition.outputFileName().orElse(null));
            task.setCreatedAt(now);
            task.setStatus(ConversionStatus.PENDING);
            taskRepository.save(task);
        }
    appendLog(job, now, "Job accepted with " + request.tasks().size() + " task(s)");
    List<ConversionTaskView> taskViews = taskRepository.findByJobId(job.getId()).stream()
        .map(this::toTaskView)
        .toList();
    List<String> logLines = logRepository.findByJobId(job.getId()).stream()
        .map(ConversionJobLogEntity::getMessage)
        .toList();
    return toView(job, taskViews, logLines, List.of());
    }

    @Transactional(readOnly = true)
    public Optional<ConversionJobView> find(UUID id) {
        return jobRepository.findById(id).map(job -> {
            List<ConversionTaskEntity> tasks = taskRepository.findByJobId(id);
            List<ConversionTaskView> taskViews = tasks.stream()
                    .map(this::toTaskView)
                    .toList();
            List<ConversionJobLogEntity> logs = logRepository.findByJobId(id);
            List<String> logLines = logs.stream().map(ConversionJobLogEntity::getMessage).toList();
            List<String> outputs = tasks.stream()
                    .map(ConversionTaskEntity::getProducedFile)
                    .filter(s -> s != null && !s.isBlank())
                    .toList();
            return toView(job, taskViews, logLines, outputs);
        });
    }

    private void dispatchLoop() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                int availableSlots = maxConcurrent - activeWorkers.get();
                if (availableSlots <= 0) {
                    sleep();
                    continue;
                }
                List<TaskWorkItem> items = new ArrayList<>();
                for (int i = 0; i < availableSlots; i++) {
                    Optional<TaskWorkItem> next = claimNextTask();
                    if (next.isEmpty()) {
                        break;
                    }
                    items.add(next.get());
                }
                if (items.isEmpty()) {
                    sleep();
                    continue;
                }
                for (TaskWorkItem item : items) {
                    activeWorkers.incrementAndGet();
                    workerPool.submit(() -> {
                        try {
                            processTask(item);
                        } finally {
                            activeWorkers.decrementAndGet();
                        }
                    });
                }
            } catch (Exception ex) {
                log.error("Dispatcher loop encountered an error", ex);
                sleep();
            }
        }
    }

    private void sleep() {
        try {
            Thread.sleep(pollIntervalMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    protected Optional<TaskWorkItem> claimNextTask() {
        return transactionTemplate.execute(status -> {
            List<ConversionTaskEntity> queued = taskRepository.findQueuedTasks(
                    ConversionStatus.PENDING,
                    Set.of(ConversionStatus.PENDING, ConversionStatus.RUNNING),
                    PageRequest.of(0, maxConcurrent));
            Instant now = Instant.now();
            for (ConversionTaskEntity candidate : queued) {
                int updated = taskRepository.transitionTo(candidate.getId(), ConversionStatus.PENDING, ConversionStatus.RUNNING, now);
                if (updated == 1) {
                    ConversionJobEntity job = jobRepository.findById(candidate.getJob().getId())
                            .orElseThrow(() -> new IllegalStateException("Job not found for task " + candidate.getId()));
                    jobRepository.markRunning(job.getId(), ConversionStatus.RUNNING, now);
                    appendLog(job, now, "Task " + candidate.getPdfPath() + " started");
                    return Optional.of(new TaskWorkItem(
                            candidate.getId(),
                            job.getId(),
                            candidate.getPdfPath(),
                            candidate.getOutputDirectory(),
                            candidate.getOutputFileName(),
                            job.toOptions()
                    ));
                }
            }
            return Optional.<TaskWorkItem>empty();
        });
    }

    private void processTask(TaskWorkItem workItem) {
        UUID jobId = workItem.jobId();
        try {
            PdfToEpubConverter converter = new Pdf2EpubExConverter(settings, line -> appendLog(jobId, line));
            PdfConversionRequest.Builder builder = PdfConversionRequest.builder(resolvePdfPath(workItem.pdfPath()))
                    .options(workItem.options());
            if (workItem.outputFileName() != null) {
                builder.targetFileName(workItem.outputFileName());
            }
            PdfConversionResult result = converter.convert(builder.build());
            Path output = result.getOutputFile();
            if (workItem.outputDirectory() != null && !workItem.outputDirectory().isBlank()) {
                output = moveOutput(output, Paths.get(workItem.outputDirectory()), jobId);
            }
            result.getLogs().forEach(line -> appendLog(jobId, line));
            appendLog(jobId, "Task " + workItem.pdfPath() + " finished: " + output);
            onTaskSucceeded(workItem, output, result.getFinishedAt());
        } catch (Exception ex) {
            log.error("Task {} failed", workItem.pdfPath(), ex);
            appendLog(jobId, "Task " + workItem.pdfPath() + " failed: " + ex.getMessage());
            onTaskFailed(workItem, ex);
        }
    }

    private Path moveOutput(Path produced, Path outputDirectory, UUID jobId) {
        try {
            Path targetDir = outputDirectory.toAbsolutePath().normalize();
            if (!Files.exists(targetDir)) {
                Files.createDirectories(targetDir);
            }
            Path destination = targetDir.resolve(produced.getFileName());
            Files.move(produced, destination);
            appendLog(jobId, "Moved output to " + destination);
            return destination;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to move output file", ex);
        }
    }

    protected void onTaskSucceeded(TaskWorkItem item, Path producedFile, Instant finishedAt) {
        transactionTemplate.executeWithoutResult(status -> {
            taskRepository.complete(item.taskId(), ConversionStatus.SUCCEEDED, finishedAt, producedFile.toString(), null);
            ConversionJobEntity job = jobRepository.findById(item.jobId())
                    .orElseThrow(() -> new IllegalStateException("Job not found: " + item.jobId()));
            job.incrementCompletedTasks();
            if (job.getCompletedTasks() >= job.getTotalTasks()) {
                job.setStatus(ConversionStatus.SUCCEEDED);
                job.setFinishedAt(finishedAt);
                logRepository.save(new ConversionJobLogEntity(job, finishedAt, "Job completed successfully"));
            }
            jobRepository.save(job);
        });
    }

    protected void onTaskFailed(TaskWorkItem item, Exception ex) {
        transactionTemplate.executeWithoutResult(status -> {
            Instant now = Instant.now();
            String message = ex.getMessage();
            if (ex.getCause() != null) {
                message = message + ": " + ex.getCause().getMessage();
            }
            taskRepository.complete(item.taskId(), ConversionStatus.FAILED, now, null, message);
            ConversionJobEntity job = jobRepository.findById(item.jobId())
                    .orElseThrow(() -> new IllegalStateException("Job not found: " + item.jobId()));
            job.setStatus(ConversionStatus.FAILED);
            job.setFinishedAt(now);
            job.setError(message);
            jobRepository.save(job);
            taskRepository.markPendingTasks(item.jobId(), ConversionStatus.FAILED, "Cancelled because job failed", now);
            logRepository.save(new ConversionJobLogEntity(job, now, "Job failed: " + message));
        });
    }

    private ConversionJobView toView(ConversionJobEntity job,
                                     List<ConversionTaskView> tasks,
                                     List<String> logs,
                                     List<String> outputs) {
        return new ConversionJobView(
                job.getId(),
                job.getStatus(),
                job.getCreatedAt(),
                job.getStartedAt(),
                job.getFinishedAt(),
                job.getError(),
                job.getProgress(),
                job.getTotalTasks(),
                job.getCompletedTasks(),
                logs,
                outputs,
                tasks
        );
    }

    private ConversionTaskView toTaskView(ConversionTaskEntity task) {
        return new ConversionTaskView(
                task.getId(),
                task.getPdfPath(),
                task.getOutputDirectory(),
                task.getOutputFileName(),
                task.getProducedFile(),
                task.getStatus(),
                task.getStartedAt(),
                task.getFinishedAt(),
                task.getError()
        );
    }

    protected void appendLog(UUID jobId, String message) {
        transactionTemplate.executeWithoutResult(status -> {
            ConversionJobEntity job = jobRepository.getReferenceById(jobId);
            logRepository.save(new ConversionJobLogEntity(job, Instant.now(), message));
        });
    }

    protected void appendLog(ConversionJobEntity job, Instant timestamp, String message) {
        logRepository.save(new ConversionJobLogEntity(job, timestamp, message));
    }

    private Path resolvePdfPath(String pdfPath) {
        Path path = Paths.get(pdfPath).toAbsolutePath().normalize();
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("Source PDF does not exist: " + pdfPath);
        }
        if (!Files.isRegularFile(path)) {
            throw new IllegalArgumentException("Source PDF is not a file: " + pdfPath);
        }
        return path;
    }

    private void validateTask(ConversionTaskDefinition definition) {
        Path pdf = definition.pdfPath();
        if (!Files.exists(pdf)) {
            throw new IllegalArgumentException("Source PDF not found: " + pdf);
        }
        if (!Files.isRegularFile(pdf)) {
            throw new IllegalArgumentException("Source PDF must be a regular file: " + pdf);
        }
        if (!pdf.toString().toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Source file must have .pdf extension: " + pdf);
        }
        definition.outputDirectory().ifPresent(dir -> {
            Path absoluteDir = dir.toAbsolutePath().normalize();
            if (Files.exists(absoluteDir) && !Files.isDirectory(absoluteDir)) {
                throw new IllegalArgumentException("Output directory is not a directory: " + dir);
            }
        });
    }

    private record TaskWorkItem(Long taskId,
                                UUID jobId,
                                String pdfPath,
                                String outputDirectory,
                                String outputFileName,
                                PdfConversionOptions options) {
    }
}
