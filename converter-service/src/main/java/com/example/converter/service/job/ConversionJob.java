package com.example.converter.service.job;

import com.example.converter.core.PdfConversionResult;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public class ConversionJob {

    private final UUID id;
    private final ConversionJobRequest request;
    private final Instant createdAt;
    private final List<String> logs = new CopyOnWriteArrayList<>();
    private final List<Path> outputs = new CopyOnWriteArrayList<>();

    private volatile ConversionStatus status = ConversionStatus.PENDING;
    private volatile Instant startedAt;
    private volatile Instant finishedAt;
    private volatile String error;

    public ConversionJob(UUID id, ConversionJobRequest request, Instant createdAt) {
        this.id = id;
        this.request = request;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public ConversionJobRequest getRequest() {
        return request;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public ConversionStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public String getError() {
        return error;
    }

    public List<String> getLogs() {
        return new ArrayList<>(logs);
    }

    public List<Path> getOutputs() {
        return new ArrayList<>(outputs);
    }

    public void appendLog(String line) {
        logs.add(line);
    }

    public void markRunning() {
        this.status = ConversionStatus.RUNNING;
        this.startedAt = Instant.now();
    }

    public void markSucceeded(List<PdfConversionResult> results) {
        this.status = ConversionStatus.SUCCEEDED;
        this.finishedAt = Instant.now();
        results.stream().map(PdfConversionResult::getOutputFile).forEach(outputs::add);
    }

    public void markFailed(Exception exception) {
        this.status = ConversionStatus.FAILED;
        this.finishedAt = Instant.now();
        this.error = exception.getMessage();
        if (exception.getCause() != null) {
            this.error += ": " + exception.getCause().getMessage();
        }
    }
}
