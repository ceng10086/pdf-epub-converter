package com.example.converter.service.job;

import java.nio.file.Path;
import java.util.Optional;

public record ConversionTaskDefinition(Path pdfPath, Optional<Path> outputDirectory, Optional<String> outputFileName) {
}
