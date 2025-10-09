package com.example.converter.core;

import java.util.Objects;
import java.util.Optional;

/**
 * Immutable container describing how a PDF should be converted to EPUB.
 */
public final class PdfConversionOptions {

    private final ImageFormat imageFormat;
    private final int dpi;
    private final boolean showPdfInfo;
    private final Optional<String> title;
    private final Optional<String> author;
    private final Optional<String> publisher;
    private final Optional<String> publicationYear;
    private final Optional<String> language;
    private final Optional<String> isbn;
    private final Optional<String> subject;

    private PdfConversionOptions(Builder builder) {
        this.imageFormat = builder.imageFormat;
        this.dpi = builder.dpi;
        this.showPdfInfo = builder.showPdfInfo;
        this.title = Optional.ofNullable(builder.title).filter(s -> !s.isBlank());
        this.author = Optional.ofNullable(builder.author).filter(s -> !s.isBlank());
        this.publisher = Optional.ofNullable(builder.publisher).filter(s -> !s.isBlank());
        this.publicationYear = Optional.ofNullable(builder.publicationYear).filter(s -> !s.isBlank());
        this.language = Optional.ofNullable(builder.language).filter(s -> !s.isBlank());
        this.isbn = Optional.ofNullable(builder.isbn).filter(s -> !s.isBlank());
        this.subject = Optional.ofNullable(builder.subject).filter(s -> !s.isBlank());
    }

    public ImageFormat getImageFormat() {
        return imageFormat;
    }

    public int getDpi() {
        return dpi;
    }

    public boolean isShowPdfInfo() {
        return showPdfInfo;
    }

    public Optional<String> getTitle() {
        return title;
    }

    public Optional<String> getAuthor() {
        return author;
    }

    public Optional<String> getPublisher() {
        return publisher;
    }

    public Optional<String> getPublicationYear() {
        return publicationYear;
    }

    public Optional<String> getLanguage() {
        return language;
    }

    public Optional<String> getIsbn() {
        return isbn;
    }

    public Optional<String> getSubject() {
        return subject;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        return new Builder(this);
    }

    public static final class Builder {
        private ImageFormat imageFormat = ImageFormat.JPG;
        private int dpi = 150;
        private boolean showPdfInfo;
        private String title;
        private String author;
        private String publisher;
        private String publicationYear;
        private String language;
        private String isbn;
        private String subject;

        public Builder() {
        }

        private Builder(PdfConversionOptions options) {
            this.imageFormat = options.imageFormat;
            this.dpi = options.dpi;
            this.showPdfInfo = options.showPdfInfo;
            this.title = options.title.orElse(null);
            this.author = options.author.orElse(null);
            this.publisher = options.publisher.orElse(null);
            this.publicationYear = options.publicationYear.orElse(null);
            this.language = options.language.orElse(null);
            this.isbn = options.isbn.orElse(null);
            this.subject = options.subject.orElse(null);
        }

        public Builder imageFormat(ImageFormat imageFormat) {
            this.imageFormat = Objects.requireNonNull(imageFormat, "imageFormat");
            return this;
        }

        public Builder dpi(int dpi) {
            if (dpi <= 0) {
                throw new IllegalArgumentException("dpi must be positive");
            }
            this.dpi = dpi;
            return this;
        }

        public Builder showPdfInfo(boolean showPdfInfo) {
            this.showPdfInfo = showPdfInfo;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder author(String author) {
            this.author = author;
            return this;
        }

        public Builder publisher(String publisher) {
            this.publisher = publisher;
            return this;
        }

        public Builder publicationYear(String publicationYear) {
            this.publicationYear = publicationYear;
            return this;
        }

        public Builder language(String language) {
            this.language = language;
            return this;
        }

        public Builder isbn(String isbn) {
            this.isbn = isbn;
            return this;
        }

        public Builder subject(String subject) {
            this.subject = subject;
            return this;
        }

        public PdfConversionOptions build() {
            if (imageFormat == ImageFormat.SVG && dpi <= 0) {
                throw new IllegalArgumentException("dpi must be positive even when using SVG");
            }
            return new PdfConversionOptions(this);
        }
    }
}
