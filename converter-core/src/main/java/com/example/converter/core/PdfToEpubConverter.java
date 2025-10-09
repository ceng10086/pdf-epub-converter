package com.example.converter.core;

/**
 * Converts PDF files into fixed-layout EPUB files.
 */
public interface PdfToEpubConverter {

    PdfConversionResult convert(PdfConversionRequest request);
}
