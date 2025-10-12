package com.example.converter.service.persistence;

import com.example.converter.core.ImageFormat;
import com.example.converter.core.PdfConversionOptions;
import com.example.converter.service.job.ConversionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "conversion_job")
public class ConversionJobEntity {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ConversionStatus status = ConversionStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(length = 1024)
    private String error;

    @Column(name = "total_tasks", nullable = false)
    private int totalTasks;

    @Column(name = "completed_tasks", nullable = false)
    private int completedTasks;

    @Enumerated(EnumType.STRING)
    @Column(name = "image_format", nullable = false, length = 8)
    private ImageFormat imageFormat = ImageFormat.JPG;

    @Column(nullable = false)
    private int dpi = 150;

    @Column(name = "show_pdf_info", nullable = false)
    private boolean showPdfInfo;

    private String title;
    private String author;
    private String publisher;

    @Column(name = "publication_year")
    private String publicationYear;

    private String language;
    private String isbn;
    private String subject;

    @Version
    @Column(nullable = false)
    private long version;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public ConversionStatus getStatus() {
        return status;
    }

    public void setStatus(ConversionStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(Instant finishedAt) {
        this.finishedAt = finishedAt;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public int getTotalTasks() {
        return totalTasks;
    }

    public void setTotalTasks(int totalTasks) {
        this.totalTasks = totalTasks;
    }

    public int getCompletedTasks() {
        return completedTasks;
    }

    public void setCompletedTasks(int completedTasks) {
        this.completedTasks = completedTasks;
    }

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

    public String getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(String publicationYear) {
        this.publicationYear = publicationYear;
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

    public long getVersion() {
        return version;
    }

    public void incrementCompletedTasks() {
        this.completedTasks += 1;
    }

    public double getProgress() {
        if (totalTasks == 0) {
            return 1.0d;
        }
        return Math.min(1.0d, (double) completedTasks / (double) totalTasks);
    }

    public void applyOptions(PdfConversionOptions options) {
        Objects.requireNonNull(options, "options");
        this.imageFormat = options.getImageFormat();
        this.dpi = options.getDpi();
        this.showPdfInfo = options.isShowPdfInfo();
        this.title = options.getTitle().orElse(null);
        this.author = options.getAuthor().orElse(null);
        this.publisher = options.getPublisher().orElse(null);
        this.publicationYear = options.getPublicationYear().orElse(null);
        this.language = options.getLanguage().orElse(null);
        this.isbn = options.getIsbn().orElse(null);
        this.subject = options.getSubject().orElse(null);
    }

    public PdfConversionOptions toOptions() {
        PdfConversionOptions.Builder builder = PdfConversionOptions.builder()
                .imageFormat(imageFormat)
                .dpi(dpi)
                .showPdfInfo(showPdfInfo);
        builder.title(title);
        builder.author(author);
        builder.publisher(publisher);
        builder.publicationYear(publicationYear);
        builder.language(language);
        builder.isbn(isbn);
        builder.subject(subject);
        return builder.build();
    }
}
