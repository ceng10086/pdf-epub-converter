package com.example.converter.service.job;

import com.example.converter.core.PdfConversionOptions;

import java.util.List;

public record ConversionJobRequest(List<ConversionTaskDefinition> tasks, PdfConversionOptions options) {
}
