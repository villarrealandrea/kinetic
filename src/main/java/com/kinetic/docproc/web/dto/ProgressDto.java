package com.kinetic.docproc.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ProgressDto {

    @JsonProperty("total_files")
    private int totalFiles;

    @JsonProperty("processed_files")
    private int processedFiles;

    private double percentage;

    public ProgressDto() {}

    public ProgressDto(int totalFiles, int processedFiles, double percentage) {
        this.totalFiles = totalFiles;
        this.processedFiles = processedFiles;
        this.percentage = percentage;
    }

    public int getTotalFiles() {
        return totalFiles;
    }

    public void setTotalFiles(int totalFiles) {
        this.totalFiles = totalFiles;
    }

    public int getProcessedFiles() {
        return processedFiles;
    }

    public void setProcessedFiles(int processedFiles) {
        this.processedFiles = processedFiles;
    }

    public double getPercentage() {
        return percentage;
    }

    public void setPercentage(double percentage) {
        this.percentage = percentage;
    }
}
