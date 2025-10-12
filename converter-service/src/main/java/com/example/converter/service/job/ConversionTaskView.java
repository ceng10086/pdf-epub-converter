package com.example.converter.service.job;

import java.time.Instant;

public record ConversionTaskView(
        Long id,
        String pdfPath,
        String outputDirectory,
        String outputFileName,
        String producedFile,
        ConversionStatus status,
        Instant startedAt,
        Instant finishedAt,
        String error
) {
}
