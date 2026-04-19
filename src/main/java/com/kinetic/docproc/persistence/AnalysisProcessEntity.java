package com.kinetic.docproc.persistence;

import com.kinetic.docproc.domain.ProcessStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "analysis_process")
public class AnalysisProcessEntity {

    @Id
    @Column(nullable = false, updatable = false, length = 36)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProcessStatus status;

    @Column(nullable = false, length = 2048)
    private String sourceFolder;

    @Column(nullable = false)
    private int batchSize;

    @Column(nullable = false)
    private int totalFiles;

    @Column(nullable = false)
    private int processedFiles;

    @Column(nullable = false)
    private long totalWords;

    @Column(nullable = false)
    private long totalLines;

    @Column(nullable = false)
    private long totalChars;

    @Lob
    @Column
    private String summaryText;

    /** JSON array of strings, top frequent words */
    @Lob
    @Column
    private String mostFrequentWordsJson;

    /** JSON array of processed file names */
    @Lob
    @Column
    private String filesProcessedJson;

    @Column(nullable = false)
    private Instant createdAt;

    @Column
    private Instant startedAt;

    @Column
    private Instant completedAt;

    @Column
    private Instant estimatedCompletion;

    @Column(nullable = false)
    private boolean stopRequested;

    @Version
    private Long version;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public ProcessStatus getStatus() {
        return status;
    }

    public void setStatus(ProcessStatus status) {
        this.status = status;
    }

    public String getSourceFolder() {
        return sourceFolder;
    }

    public void setSourceFolder(String sourceFolder) {
        this.sourceFolder = sourceFolder;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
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

    public String getSummaryText() {
        return summaryText;
    }

    public void setSummaryText(String summaryText) {
        this.summaryText = summaryText;
    }

    public String getMostFrequentWordsJson() {
        return mostFrequentWordsJson;
    }

    public void setMostFrequentWordsJson(String mostFrequentWordsJson) {
        this.mostFrequentWordsJson = mostFrequentWordsJson;
    }

    public String getFilesProcessedJson() {
        return filesProcessedJson;
    }

    public void setFilesProcessedJson(String filesProcessedJson) {
        this.filesProcessedJson = filesProcessedJson;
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

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public Instant getEstimatedCompletion() {
        return estimatedCompletion;
    }

    public void setEstimatedCompletion(Instant estimatedCompletion) {
        this.estimatedCompletion = estimatedCompletion;
    }

    public boolean isStopRequested() {
        return stopRequested;
    }

    public void setStopRequested(boolean stopRequested) {
        this.stopRequested = stopRequested;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
