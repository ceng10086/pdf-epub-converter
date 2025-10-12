package com.example.converter.service.config;

import com.example.converter.core.ExecutionMode;
import com.example.converter.core.ImageFormat;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "converter")
public class ConverterProperties {

    private final Pdf2Epub pdf2epub = new Pdf2Epub();
    private final Defaults defaults = new Defaults();
    private final Worker worker = new Worker();

    public Pdf2Epub getPdf2epub() {
        return pdf2epub;
    }

    public Defaults getDefaults() {
        return defaults;
    }

    public Worker getWorker() {
        return worker;
    }

    public static class Pdf2Epub {
        private ExecutionMode executionMode = ExecutionMode.DOCKER;
    private String dockerImage = "pdf-epub-converter/pdf2epub:local";
        private List<String> dockerExtraArgs = new ArrayList<>();
        private Path localExecutable;
        private boolean respondToReflowPrompt;

        public ExecutionMode getExecutionMode() {
            return executionMode;
        }

        public void setExecutionMode(ExecutionMode executionMode) {
            this.executionMode = executionMode;
        }

        public String getDockerImage() {
            return dockerImage;
        }

        public void setDockerImage(String dockerImage) {
            this.dockerImage = dockerImage;
        }

        public List<String> getDockerExtraArgs() {
            return dockerExtraArgs;
        }

        public void setDockerExtraArgs(List<String> dockerExtraArgs) {
            this.dockerExtraArgs = dockerExtraArgs;
        }

        public Path getLocalExecutable() {
            return localExecutable;
        }

        public void setLocalExecutable(Path localExecutable) {
            this.localExecutable = localExecutable;
        }

        public boolean isRespondToReflowPrompt() {
            return respondToReflowPrompt;
        }

        public void setRespondToReflowPrompt(boolean respondToReflowPrompt) {
            this.respondToReflowPrompt = respondToReflowPrompt;
        }
    }

    public static class Defaults {
        private ImageFormat imageFormat = ImageFormat.JPG;
        private int dpi = 150;
        private boolean showPdfInfo;
        private String title;
        private String author;
        private String publisher;
        private String year;
        private String language;
        private String isbn;
        private String subject;

        public ImageFormat getImageFormat() {
            return imageFormat;
        }

        public void setImageFormat(ImageFormat imageFormat) {
            this.imageFormat = imageFormat;
        }

        public int getDpi() {
            return dpi;
        }

        public void setDpi(int dpi) {
            this.dpi = dpi;
        }

        public boolean isShowPdfInfo() {
            return showPdfInfo;
        }

        public void setShowPdfInfo(boolean showPdfInfo) {
            this.showPdfInfo = showPdfInfo;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getAuthor() {
            return author;
        }

        public void setAuthor(String author) {
            this.author = author;
        }

        public String getPublisher() {
            return publisher;
        }

        public void setPublisher(String publisher) {
            this.publisher = publisher;
        }

        public String getYear() {
            return year;
        }

        public void setYear(String year) {
            this.year = year;
        }

        public String getLanguage() {
            return language;
        }

        public void setLanguage(String language) {
            this.language = language;
        }

        public String getIsbn() {
            return isbn;
        }

        public void setIsbn(String isbn) {
            this.isbn = isbn;
        }

        public String getSubject() {
            return subject;
        }

        public void setSubject(String subject) {
            this.subject = subject;
        }
    }

    public static class Worker {
        private int maxConcurrent = Math.max(2, Runtime.getRuntime().availableProcessors() / 2);
        private long pollIntervalMillis = 2000L;

        public int getMaxConcurrent() {
            return maxConcurrent;
        }

        public void setMaxConcurrent(int maxConcurrent) {
            this.maxConcurrent = maxConcurrent;
        }

        public long getPollIntervalMillis() {
            return pollIntervalMillis;
        }

        public void setPollIntervalMillis(long pollIntervalMillis) {
            this.pollIntervalMillis = pollIntervalMillis;
        }
    }
}
