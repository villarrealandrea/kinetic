package com.kinetic.docproc.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.kinetic.docproc.domain.ProcessStatus;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProcessResponse {

    @JsonProperty("process_id")
    private String processId;

    private ProcessStatus status;

    private ProgressDto progress;

    @JsonProperty("started_at")
    private String startedAt;

    @JsonProperty("estimated_completion")
    private String estimatedCompletion;

    private ResultsDto results;

    public String getProcessId() {
        return processId;
    }

    public void setProcessId(String processId) {
        this.processId = processId;
    }

    public ProcessStatus getStatus() {
        return status;
    }

    public void setStatus(ProcessStatus status) {
        this.status = status;
    }

    public ProgressDto getProgress() {
        return progress;
    }

    public void setProgress(ProgressDto progress) {
        this.progress = progress;
    }

    public String getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(String startedAt) {
        this.startedAt = startedAt;
    }

    public String getEstimatedCompletion() {
        return estimatedCompletion;
    }

    public void setEstimatedCompletion(String estimatedCompletion) {
        this.estimatedCompletion = estimatedCompletion;
    }

    public ResultsDto getResults() {
        return results;
    }

    public void setResults(ResultsDto results) {
        this.results = results;
    }
}
