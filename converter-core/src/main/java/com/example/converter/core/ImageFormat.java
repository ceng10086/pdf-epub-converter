package com.example.converter.core;

/**
 * Supported rasterization formats exposed by pdf2epubEX.
 */
public enum ImageFormat {
    PNG("png"),
    JPG("jpg"),
    SVG("svg");

    private final String cliValue;

    ImageFormat(String cliValue) {
        this.cliValue = cliValue;
    }

    public String getCliValue() {
        return cliValue;
    }
}
