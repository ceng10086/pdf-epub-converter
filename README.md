# PDF to EPUB Converter

A complete Java 21 toolchain for turning PDF documents into fixed-layout EPUB 3 books. The project wraps an embedded copy of the original **pdf2epubEX** shell workflow inside:

- `converter-core` – shared conversion engine, Docker invocation logic, and detailed result tracking.
- `converter-cli` – Picocli-based command-line client for local or batch conversions.
- `converter-service` – Spring Boot REST service with an asynchronous job queue, persistent status, and live logs.

## Requirements

- Java 21
- Maven 3.9+
- Docker Desktop (needed for the default Docker execution mode)
- Optional: MySQL 8.x if you want to persist conversion jobs (H2 in-memory profile is used by default for development/testing).

## Build the pdf2epub Docker Image

The project no longer depends on an external pdf2epubEX image. A reproducible image is maintained under `docker/pdf2epub` and bundles the upstream script plus the required native packages.

```powershell
docker build -t pdf-epub-converter/pdf2epub:local `
  c:/Users/admin/Downloads/demo/pdf-epub-converter/docker/pdf2epub
```

The default configuration in both the CLI and the service references this image tag (`pdf-epub-converter/pdf2epub:local`). Rebuild whenever the script or Dockerfile changes.

## Build & Test with Maven

```powershell
mvn clean install
```

This command runs unit tests, assembles the CLI “fat” JAR at `converter-cli/target/converter-cli-1.0.0-SNAPSHOT-jar-with-dependencies.jar`, and builds the Spring Boot service JAR.

To run service tests only:

```powershell
mvn -pl converter-service test
```

## Command-Line Usage

Convert one or more PDFs while keeping the generated EPUB files separate from the samples:

```powershell
java -jar converter-cli/target/converter-cli-1.0.0-SNAPSHOT-jar-with-dependencies.jar `
  --output-dir test-pdf/output `
  --output-name test-pdf-1-new.epub `
  test-pdf/test-pdf-1.pdf
```

Key options:

- `--mode` – `DOCKER` (default) or `LOCAL` when pointing at a native pdf2epubEX executable.
- `--docker-image`, `--docker-extra-arg` – override image name or provide extra `docker run` flags.
- `--output-dir`, `--output-name` – move/rename generated EPUBs after conversion. Useful when source directories already contain old results.
- Metadata overrides (`--title`, `--author`, `--language`, `--isbn`, `--subject`, etc.) are piped to the legacy shell script prompts.

The CLI normalizes Windows paths before mounting them into the container, so standard PowerShell paths work out of the box.

## REST Service

Start the service with Spring Boot:

```powershell
mvn -pl converter-service spring-boot:run
```

Submit a conversion job:

```http
POST http://localhost:8080/api/jobs
Content-Type: application/json

{
  "files": [
    {
      "pdfPath": "C:/Users/admin/Downloads/demo/pdf-epub-converter/test-pdf/test-pdf-1.pdf",
      "outputDirectory": "C:/Users/admin/Downloads/demo/pdf-epub-converter/test-pdf/output",
      "outputFileName": "test-pdf-1-from-api.epub"
    }
  ],
  "options": {
    "imageFormat": "JPG",
    "dpi": 150,
    "showPdfInfo": false
  }
}
```

Retrieve status, progress, logs, and generated file paths:

```http
GET http://localhost:8080/api/jobs/{jobId}
```

### Persistence & Worker configuration

- Conversion jobs, tasks, and logs are stored through Spring Data JPA entities.
- By default the service boots with an in-memory H2 database (`jdbc:h2:mem:converter`) while exposing a MySQL-compatible schema. Override via the `CONVERTER_DB_URL`, `CONVERTER_DB_USERNAME`, `CONVERTER_DB_PASSWORD`, and `CONVERTER_DB_DRIVER` environment variables to switch to MySQL.
- Worker pool settings (`converter.worker.max-concurrent`, `converter.worker.poll-interval-millis`) control parallel conversions and polling cadence. They default to a safe value based on CPU cores.

## Demo Conversion Using Provided PDFs

After building the Docker image and Maven artifacts, the following commands were used to validate the pipeline:

```powershell
java -jar converter-cli/target/converter-cli-1.0.0-SNAPSHOT-jar-with-dependencies.jar `
  --output-dir test-pdf/output `
  --output-name test-pdf-1-new.epub `
  test-pdf/test-pdf-1.pdf

java -jar converter-cli/target/converter-cli-1.0.0-SNAPSHOT-jar-with-dependencies.jar `
  --output-dir test-pdf/output `
  --output-name test-pdf-2-new.epub `
  test-pdf/test-pdf-2.pdf
```

Both commands completed successfully using the self-built `pdf-epub-converter/pdf2epub:local` Docker image, producing fresh EPUB files under `test-pdf/output/`.

## Acknowledgements

The conversion workflow is powered by Eric Dodemont’s [pdf2epubEX](https://github.com/dodeeric/pdf2epubEX) script and the `pdf2htmlEX` toolchain. The script has been vendored (MIT license) and lightly patched to better support non-interactive execution in this project.
