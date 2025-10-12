package com.example.converter.service.web;

import com.example.converter.service.job.ConversionStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class ConversionJobResponseDto {

    private UUID id;
    private ConversionStatus status;
    private Instant createdAt;
    private Instant startedAt;
    private Instant finishedAt;
    private String error;
    private List<String> logs;
    private List<String> outputs;
    private double progress;
    private int totalTasks;
    private int completedTasks;
    private List<ConversionTaskResponseDto> tasks;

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

    public List<String> getLogs() {
        return logs;
    }

    public void setLogs(List<String> logs) {
        this.logs = logs;
    }

    public List<String> getOutputs() {
        return outputs;
    }

    public void setOutputs(List<String> outputs) {
        this.outputs = outputs;
    }

    public double getProgress() {
        return progress;
    }

    public void setProgress(double progress) {
        this.progress = progress;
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

    public List<ConversionTaskResponseDto> getTasks() {
        return tasks;
    }

    public void setTasks(List<ConversionTaskResponseDto> tasks) {
        this.tasks = tasks;
    }
}
