package com.example.converter.core;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Value object representing a concrete conversion request.
 */
public final class PdfConversionRequest {

    private final Path sourcePdf;
    private final Path workingDirectory;
    private final Optional<String> targetFileName;
    private final PdfConversionOptions options;
    private final Instant createdAt;

    private PdfConversionRequest(Builder builder) {
        this.sourcePdf = builder.sourcePdf;
        this.workingDirectory = builder.workingDirectory;
        this.targetFileName = Optional.ofNullable(builder.targetFileName).filter(s -> !s.isBlank());
        this.options = builder.options;
        this.createdAt = builder.createdAt == null ? Instant.now() : builder.createdAt;
    }

    public Path getSourcePdf() {
        return sourcePdf;
    }

    public Path getWorkingDirectory() {
        return workingDirectory;
    }

    public Optional<String> getTargetFileName() {
        return targetFileName;
    }

    public PdfConversionOptions getOptions() {
        return options;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static Builder builder(Path sourcePdf) {
        return new Builder(sourcePdf);
    }

    public static final class Builder {
        private final Path sourcePdf;
        private Path workingDirectory;
        private String targetFileName;
        private PdfConversionOptions options = PdfConversionOptions.builder().build();
        private Instant createdAt;

        private Builder(Path sourcePdf) {
            this.sourcePdf = Objects.requireNonNull(sourcePdf, "sourcePdf");
            this.workingDirectory = sourcePdf.toAbsolutePath().getParent();
        }

        public Builder workingDirectory(Path workingDirectory) {
            this.workingDirectory = Objects.requireNonNull(workingDirectory, "workingDirectory");
            return this;
        }

        public Builder targetFileName(String targetFileName) {
            this.targetFileName = targetFileName;
            return this;
        }

        public Builder options(PdfConversionOptions options) {
            this.options = Objects.requireNonNull(options, "options");
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
            return this;
        }

        public PdfConversionRequest build() {
            if (workingDirectory == null) {
                throw new IllegalArgumentException("workingDirectory must be provided");
            }
            return new PdfConversionRequest(this);
        }
    }
}
