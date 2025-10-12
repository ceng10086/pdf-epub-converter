package com.example.converter.service.web;

import com.example.converter.core.PdfConversionOptions;
import com.example.converter.service.config.ConverterProperties;
import com.example.converter.service.job.ConversionJobRequest;
import com.example.converter.service.job.ConversionJobService;
import com.example.converter.service.job.ConversionJobView;
import com.example.converter.service.job.ConversionTaskDefinition;
import com.example.converter.service.job.ConversionTaskView;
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
    ConversionJobView job = jobService.submit(jobRequest);
    log.info("Submitted job {} with {} task(s)", job.id(), tasks.size());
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

    private ConversionJobResponseDto toDto(ConversionJobView job) {
        ConversionJobResponseDto dto = new ConversionJobResponseDto();
        dto.setId(job.id());
        dto.setStatus(job.status());
        dto.setCreatedAt(job.createdAt());
        dto.setStartedAt(job.startedAt());
        dto.setFinishedAt(job.finishedAt());
        dto.setError(job.error());
        dto.setLogs(job.logs());
        dto.setOutputs(job.outputs());
        dto.setProgress(job.progress());
        dto.setTotalTasks(job.totalTasks());
        dto.setCompletedTasks(job.completedTasks());
        dto.setTasks(job.tasks().stream().map(this::toTaskDto).toList());
        return dto;
    }

    private ConversionTaskResponseDto toTaskDto(ConversionTaskView task) {
        ConversionTaskResponseDto dto = new ConversionTaskResponseDto();
        dto.setId(task.id());
        dto.setPdfPath(task.pdfPath());
        dto.setOutputDirectory(task.outputDirectory());
        dto.setOutputFileName(task.outputFileName());
        dto.setProducedFile(task.producedFile());
        dto.setStatus(task.status());
        dto.setStartedAt(task.startedAt());
        dto.setFinishedAt(task.finishedAt());
        dto.setError(task.error());
        return dto;
    }
}
