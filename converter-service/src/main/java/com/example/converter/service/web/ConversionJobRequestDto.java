package com.example.converter.service.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.ArrayList;
import java.util.List;

public class ConversionJobRequestDto {

    @NotEmpty
    @Valid
    private List<ConversionFileDto> files = new ArrayList<>();

    @Valid
    private ConversionOptionsDto options;

    public List<ConversionFileDto> getFiles() {
        return files;
    }

    public void setFiles(List<ConversionFileDto> files) {
        this.files = files;
    }

    public ConversionOptionsDto getOptions() {
        return options;
    }

    public void setOptions(ConversionOptionsDto options) {
        this.options = options;
    }
}
