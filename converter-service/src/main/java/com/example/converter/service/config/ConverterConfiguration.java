package com.example.converter.service.config;

import com.example.converter.core.Pdf2EpubExSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConverterConfiguration {

    @Bean
    public Pdf2EpubExSettings pdf2EpubExSettings(ConverterProperties properties) {
        ConverterProperties.Pdf2Epub pdfProps = properties.getPdf2epub();
        return Pdf2EpubExSettings.builder()
                .executionMode(pdfProps.getExecutionMode())
                .dockerImage(pdfProps.getDockerImage())
                .dockerExtraArgs(pdfProps.getDockerExtraArgs())
                .localExecutable(pdfProps.getLocalExecutable())
                .respondToReflowPrompt(pdfProps.isRespondToReflowPrompt())
                .build();
    }
}
