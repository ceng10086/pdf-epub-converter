package com.example.converter.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Helper to convert multiple PDFs sequentially.
 */
public class BatchPdfConversionService {

    private final PdfToEpubConverter converter;

    public BatchPdfConversionService(PdfToEpubConverter converter) {
        this.converter = Objects.requireNonNull(converter, "converter");
    }

    public List<PdfConversionResult> convertAll(List<PdfConversionRequest> requests) {
        List<PdfConversionResult> results = new ArrayList<>();
        for (PdfConversionRequest request : requests) {
            results.add(converter.convert(request));
        }
        return results;
    }
}
