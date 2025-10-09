package com.example.converter.core;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Captures the outcome of a converter invocation.
 */
public final class PdfConversionResult {

    private final Path outputFile;
    private final Instant startedAt;
    private final Instant finishedAt;
    private final List<String> logs;

    public PdfConversionResult(Path outputFile, Instant startedAt, Instant finishedAt, List<String> logs) {
        this.outputFile = Objects.requireNonNull(outputFile, "outputFile");
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt");
        this.finishedAt = Objects.requireNonNull(finishedAt, "finishedAt");
        this.logs = logs == null ? List.of() : List.copyOf(logs);
    }

    public Path getOutputFile() {
        return outputFile;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public Duration getDuration() {
        return Duration.between(startedAt, finishedAt);
    }

    public List<String> getLogs() {
        return Collections.unmodifiableList(logs);
    }
}
