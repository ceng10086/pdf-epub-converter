package com.example.converter.core;

/**
 * Wraps any checked exception thrown during conversion.
 */
public class PdfConversionException extends RuntimeException {

    public PdfConversionException(String message) {
        super(message);
    }

    public PdfConversionException(String message, Throwable cause) {
        super(message, cause);
    }
}
