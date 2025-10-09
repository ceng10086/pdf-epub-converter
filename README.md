# PDF to EPUB Converter

A Java-based toolkit that wraps the open source **pdf2epubEX** workflow to transform PDF documents into fixed-layout EPUB 3 books. The project offers both a command-line interface and a Spring Boot service so the converter can run as a standalone tool or as part of a distributed task system.

## Modules

- `converter-core` – shared conversion logic that launches the original `pdf2epubEX` script (local or Docker) and keeps detailed logs.
- `converter-cli` – Picocli command-line tool for single or batch conversions.
- `converter-service` – REST service exposing asynchronous conversion jobs with live log streaming.

## Prerequisites

- Java 21
- Maven 3.9+
- Docker (required when running in the default `DOCKER` execution mode)

The converter reuses the `pdf2epubEX` script from the bundled repository. The Docker image published by `dodeeric/pdf2epubex` already contains that script together with all native dependencies (`pdf2htmlEX`, `poppler`, etc.), so no custom compilation is necessary.

## Build

```powershell
mvn clean install
```

This command builds all modules and assembles the CLI fat jar under `converter-cli/target/converter-cli-1.0.0-SNAPSHOT-jar-with-dependencies.jar`.

## Command-Line Usage

```powershell
java -jar converter-cli/target/converter-cli-1.0.0-SNAPSHOT-jar-with-dependencies.jar `
  --mode DOCKER `
  --docker-image dodeeric/pdf2epubex:latest `
  --image-format JPG `
  --dpi 150 `
  test-pdf/test-pdf-1.pdf
```

Key options:

- `--mode` – `DOCKER` (default) or `LOCAL` when you have a native `pdf2epubEX` binary.
- `--docker-image` / `--docker-extra-arg` – override Docker settings.
- `--output-dir`, `--output-name` – control generated EPUB filenames.
- Metadata overrides (`--title`, `--author`, `--language`, etc.) map directly to the original script prompts.

Multiple PDF paths can be passed to convert in batch.

### Windows Path Notes

When Docker Desktop is installed, bind mounts like `C:\work\books:/temp` are supported. The CLI handles normalized Windows paths automatically, so just supply the standard Windows path to the PDF.

## REST Service

Start the service:

```powershell
mvn -pl converter-service spring-boot:run
```

Submit a job:

```http
POST http://localhost:8080/api/jobs
Content-Type: application/json

{
  "files": [
    {
      "pdfPath": "C:/Users/admin/Downloads/demo/pdf-epub-converter/test-pdf/test-pdf-1.pdf"
    }
  ],
  "options": {
    "imageFormat": "JPG",
    "dpi": 150
  }
}
```

Retrieve status (includes live logs and outputs):

```http
GET http://localhost:8080/api/jobs/{jobId}
```

Configuration defaults live in `converter-service/src/main/resources/application.yml`. Adjust execution mode, Docker image, or default conversion options there.

## Logging & Progress

All converter output is captured and stored alongside each job, mirroring the verbose console messages from the original script. The REST API returns these logs, making it easy to monitor long-running conversions.

## Testing with Sample PDFs

```powershell
java -jar .\converter-cli\target\converter-cli-1.0.0-SNAPSHOT-jar-with-dependencies.jar `
  --mode DOCKER `
  .\test-pdf\test-pdf-1.pdf `
  .\test-pdf\test-pdf-2.pdf
```

After completion, corresponding EPUB files appear next to the input PDFs (or in the directory specified via `--output-dir`).

## Acknowledgements

The conversion workflow is powered by the upstream [pdf2epubEX](https://github.com/dodeeric/pdf2epubEX) project, which builds on `pdf2htmlEX`. This project deliberately reuses those scripts rather than re-implementing the PDF-to-EPUB pipeline.
