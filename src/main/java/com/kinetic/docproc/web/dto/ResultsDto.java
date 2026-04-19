package com.kinetic.docproc.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class ResultsDto {

    @JsonProperty("total_words")
    private long totalWords;

    @JsonProperty("total_lines")
    private long totalLines;

    @JsonProperty("total_chars")
    private long totalChars;

    @JsonProperty("most_frequent_words")
    private List<String> mostFrequentWords;

    @JsonProperty("files_processed")
    private List<String> filesProcessed;

    @JsonProperty("content_summary")
    private String contentSummary;

    public ResultsDto() {}

    public long getTotalWords() {
        return totalWords;
    }

    public void setTotalWords(long totalWords) {
        this.totalWords = totalWords;
    }

    public long getTotalLines() {
        return totalLines;
    }

    public void setTotalLines(long totalLines) {
        this.totalLines = totalLines;
    }

    public long getTotalChars() {
        return totalChars;
    }

    public void setTotalChars(long totalChars) {
        this.totalChars = totalChars;
    }

    public List<String> getMostFrequentWords() {
        return mostFrequentWords;
    }

    public void setMostFrequentWords(List<String> mostFrequentWords) {
        this.mostFrequentWords = mostFrequentWords;
    }

    public List<String> getFilesProcessed() {
        return filesProcessed;
    }

    public void setFilesProcessed(List<String> filesProcessed) {
        this.filesProcessed = filesProcessed;
    }

    public String getContentSummary() {
        return contentSummary;
    }

    public void setContentSummary(String contentSummary) {
        this.contentSummary = contentSummary;
    }
}
