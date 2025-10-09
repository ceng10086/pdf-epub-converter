package com.example.converter.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PdfConversionOptionsTest {

    @Test
    void builderSetsDefaults() {
        PdfConversionOptions options = PdfConversionOptions.builder().build();
        assertEquals(ImageFormat.JPG, options.getImageFormat());
        assertEquals(150, options.getDpi());
    }

    @Test
    void invalidDpiThrows() {
        assertThrows(IllegalArgumentException.class, () -> PdfConversionOptions.builder().dpi(0).build());
    }
}
