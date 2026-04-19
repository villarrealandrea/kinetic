package com.kinetic.docproc.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public class ProcessStartRequest {

    @JsonProperty("source_folder")
    @Size(max = 2048)
    private String sourceFolder;

    @JsonProperty("batch_size")
    @Min(1)
    @Max(500)
    private Integer batchSize;

    public String getSourceFolder() {
        return sourceFolder;
    }

    public void setSourceFolder(String sourceFolder) {
        this.sourceFolder = sourceFolder;
    }

    public Integer getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(Integer batchSize) {
        this.batchSize = batchSize;
    }
}
