package com.example.converter.service.web;

import com.example.converter.core.PdfConversionOptions;
import com.example.converter.service.config.ConverterProperties;
import com.example.converter.service.job.ConversionJob;
import com.example.converter.service.job.ConversionJobRequest;
import com.example.converter.service.job.ConversionJobService;
import com.example.converter.service.job.ConversionTaskDefinition;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
public class ConversionJobController {

    private static final Logger log = LoggerFactory.getLogger(ConversionJobController.class);

    private final ConversionJobService jobService;
    private final ConverterProperties properties;

    public ConversionJobController(ConversionJobService jobService, ConverterProperties properties) {
        this.jobService = jobService;
        this.properties = properties;
    }

    @PostMapping
    public ResponseEntity<ConversionJobResponseDto> createJob(@RequestBody @Valid ConversionJobRequestDto requestDto) {
        PdfConversionOptions options = mergeOptions(requestDto.getOptions());
        List<ConversionTaskDefinition> tasks = requestDto.getFiles().stream()
                .map(fileDto -> new ConversionTaskDefinition(
                        Paths.get(fileDto.getPdfPath()).toAbsolutePath().normalize(),
                        fileDto.getOutputDirectory() == null ? java.util.Optional.empty() : java.util.Optional.of(Paths.get(fileDto.getOutputDirectory()).toAbsolutePath().normalize()),
                        fileDto.getOutputFileName() == null ? java.util.Optional.empty() : java.util.Optional.of(fileDto.getOutputFileName()))).
                toList();

        ConversionJobRequest jobRequest = new ConversionJobRequest(tasks, options);
        ConversionJob job = jobService.submit(jobRequest);
        log.info("Submitted job {} with {} task(s)", job.getId(), tasks.size());
        return ResponseEntity.accepted().body(toDto(job));
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<ConversionJobResponseDto> getJob(@PathVariable UUID jobId) {
        return jobService.find(jobId)
                .map(job -> ResponseEntity.ok(toDto(job)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private PdfConversionOptions mergeOptions(ConversionOptionsDto optionsDto) {
        ConverterProperties.Defaults defaults = properties.getDefaults();
        PdfConversionOptions.Builder builder = PdfConversionOptions.builder()
                .imageFormat(defaults.getImageFormat())
                .dpi(defaults.getDpi())
                .showPdfInfo(defaults.isShowPdfInfo())
                .title(defaults.getTitle())
                .author(defaults.getAuthor())
                .publisher(defaults.getPublisher())
                .publicationYear(defaults.getYear())
                .language(defaults.getLanguage())
                .isbn(defaults.getIsbn())
                .subject(defaults.getSubject());

        if (optionsDto != null) {
            if (optionsDto.getImageFormat() != null) {
                builder.imageFormat(optionsDto.getImageFormat());
            }
            if (optionsDto.getDpi() != null) {
                builder.dpi(optionsDto.getDpi());
            }
            if (optionsDto.getShowPdfInfo() != null) {
                builder.showPdfInfo(optionsDto.getShowPdfInfo());
            }
            if (optionsDto.getTitle() != null) {
                builder.title(optionsDto.getTitle());
            }
            if (optionsDto.getAuthor() != null) {
                builder.author(optionsDto.getAuthor());
            }
            if (optionsDto.getPublisher() != null) {
                builder.publisher(optionsDto.getPublisher());
            }
            if (optionsDto.getYear() != null) {
                builder.publicationYear(optionsDto.getYear());
            }
            if (optionsDto.getLanguage() != null) {
                builder.language(optionsDto.getLanguage());
            }
            if (optionsDto.getIsbn() != null) {
                builder.isbn(optionsDto.getIsbn());
            }
            if (optionsDto.getSubject() != null) {
                builder.subject(optionsDto.getSubject());
            }
        }
        return builder.build();
    }

    private ConversionJobResponseDto toDto(ConversionJob job) {
        ConversionJobResponseDto dto = new ConversionJobResponseDto();
        dto.setId(job.getId());
        dto.setStatus(job.getStatus());
        dto.setCreatedAt(job.getCreatedAt());
        dto.setStartedAt(job.getStartedAt());
        dto.setFinishedAt(job.getFinishedAt());
        dto.setError(job.getError());
        dto.setLogs(job.getLogs());
        dto.setOutputs(job.getOutputs().stream().map(Path::toString).toList());
        return dto;
    }
}
