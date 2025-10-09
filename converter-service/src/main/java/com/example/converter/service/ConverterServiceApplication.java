package com.example.converter.service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ConverterServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConverterServiceApplication.class, args);
    }
}
