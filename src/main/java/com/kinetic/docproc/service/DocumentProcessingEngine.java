package com.kinetic.docproc.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kinetic.docproc.domain.ProcessStateMachine;
import com.kinetic.docproc.domain.ProcessStatus;
import com.kinetic.docproc.persistence.AnalysisProcessEntity;
import com.kinetic.docproc.processing.FileSourceScanner;
import com.kinetic.docproc.processing.TextStatisticsExtractor;
import com.kinetic.docproc.processing.TextStatisticsExtractor.FileStats;
import com.kinetic.docproc.processing.WordFrequencyAggregator;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

@Service
public class DocumentProcessingEngine {

    private static final Logger log = LoggerFactory.getLogger(DocumentProcessingEngine.class);

    private final ProcessBatchWriter batchWriter;
    private final ActivityLogService activityLogService;
    private final FileSourceScanner fileSourceScanner;
    private final TextStatisticsExtractor textStatisticsExtractor;
    private final ObjectMapper objectMapper;
    private final ProcessUpdateNotifier processUpdateNotifier;

    public DocumentProcessingEngine(
            ProcessBatchWriter batchWriter,
            ActivityLogService activityLogService,
            FileSourceScanner fileSourceScanner,
            TextStatisticsExtractor textStatisticsExtractor,
            ObjectMapper objectMapper,
            ProcessUpdateNotifier processUpdateNotifier) {
        this.batchWriter = batchWriter;
        this.activityLogService = activityLogService;
        this.fileSourceScanner = fileSourceScanner;
        this.textStatisticsExtractor = textStatisticsExtractor;
        this.objectMapper = objectMapper;
        this.processUpdateNotifier = processUpdateNotifier;
    }

    public void run(UUID processId) {
        MDC.put("processId", processId.toString());
        try {
            batchWriter.markRunning(processId);
            activityLogService.append(processId, "INFO", "Worker started; entering RUNNING state");
            AnalysisProcessEntity cfg = batchWriter.refresh(processId);
            Path folder = Path.of(cfg.getSourceFolder()).normalize().toAbsolutePath();
            List<Path> files = fileSourceScanner.listTextFiles(folder);
            if (files.size() != cfg.getTotalFiles()) {
                activityLogService.append(
                        processId,
                        "WARN",
                        "File count changed since scheduling (was "
                                + cfg.getTotalFiles()
                                + ", now "
                                + files.size()
                                + "); using current scan.");
            }
            if (files.isEmpty()) {
                activityLogService.append(processId, "ERROR", "No .txt files found in folder");
                batchWriter.markFailed(processId, "empty");
                return;
            }

            Map<String, Long> globalWords = new HashMap<>();
            long totalWords = 0;
            long totalLines = 0;
            long totalChars = 0;
            List<String> processedNames = new ArrayList<>();
            StringBuilder combinedSummary = new StringBuilder();
            int batchSize = Math.max(1, cfg.getBatchSize());
            int processed = 0;
            Instant batchStartWall = Instant.now();

            while (processed < files.size()) {
                AnalysisProcessEntity live = batchWriter.refresh(processId);
                if (ProcessStateMachine.isTerminal(live.getStatus())) {
                    activityLogService.append(
                            processId, "INFO", "Terminal state " + live.getStatus() + "; stopping worker");
                    return;
                }
                while (live.getStatus() == ProcessStatus.PAUSED) {
                    Thread.sleep(300);
                    live = batchWriter.refresh(processId);
                    if (ProcessStateMachine.isTerminal(live.getStatus())) {
                        return;
                    }
                }
                if (live.getStatus() != ProcessStatus.RUNNING) {
                    return;
                }

                int end = Math.min(processed + batchSize, files.size());
                List<Path> slice = files.subList(processed, end);
                for (Path path : slice) {
                    String name = path.getFileName().toString();
                    try {
                        String content = Files.readString(path, StandardCharsets.UTF_8);
                        FileStats stats = textStatisticsExtractor.analyze(content);
                        totalWords += stats.words();
                        totalLines += stats.lines();
                        totalChars += stats.chars();
                        WordFrequencyAggregator.merge(globalWords, stats.wordFrequencies());
                        processedNames.add(name);
                        if (!stats.summarySnippet().isEmpty()) {
                            if (!combinedSummary.isEmpty()) {
                                combinedSummary.append("\n\n");
                            }
                            combinedSummary.append("[").append(name).append("] ").append(stats.summarySnippet());
                            if (combinedSummary.length() > 8000) {
                                combinedSummary.setLength(8000);
                                combinedSummary.append("…");
                            }
                        }
                    } catch (Exception ex) {
                        log.warn("Skip file {}: {}", name, ex.toString());
                        activityLogService.append(
                                processId, "WARN", "Skipped file " + name + ": " + ex.getMessage());
                        processedNames.add(name);
                    }
                }
                processed = end;
                List<String> top = WordFrequencyAggregator.topWords(globalWords, 5);
                Instant estimated =
                        estimateCompletion(
                                live.getTotalFiles(), processed, batchStartWall, Instant.now());
                batchWriter.saveProgress(
                        processId,
                        processed,
                        totalWords,
                        totalLines,
                        totalChars,
                        writeJson(top),
                        writeJson(processedNames),
                        combinedSummary.toString(),
                        estimated);
                processUpdateNotifier.notifyProcessUpdated(processId);
                activityLogService.append(
                        processId,
                        "INFO",
                        "Batch completed: processed "
                                + processed
                                + "/"
                                + live.getTotalFiles()
                                + " files");
            }

            while (true) {
                AnalysisProcessEntity finalCheck = batchWriter.refresh(processId);
                if (ProcessStateMachine.isTerminal(finalCheck.getStatus())) {
                    return;
                }
                if (finalCheck.getStatus() == ProcessStatus.PAUSED) {
                    Thread.sleep(300);
                    continue;
                }
                if (finalCheck.getStatus() == ProcessStatus.RUNNING) {
                    batchWriter.markCompleted(processId);
                    activityLogService.append(processId, "INFO", "Processing completed successfully");
                    processUpdateNotifier.notifyProcessUpdated(processId);
                    return;
                }
                return;
            }
        } catch (Exception ex) {
            log.error("Process {} failed", processId, ex);
            activityLogService.append(processId, "ERROR", "Failure: " + ex.getMessage());
            batchWriter.markFailed(processId, ex.getMessage());
            processUpdateNotifier.notifyProcessUpdated(processId);
        } finally {
            MDC.remove("processId");
        }
    }

    private Instant estimateCompletion(int totalFiles, int processed, Instant started, Instant now) {
        if (processed <= 0 || totalFiles <= 0) {
            return null;
        }
        Duration elapsed = Duration.between(started, now);
        if (elapsed.isZero() || elapsed.isNegative()) {
            return null;
        }
        double perFileMillis = (double) elapsed.toMillis() / processed;
        long remaining = totalFiles - processed;
        long etaMillis = now.toEpochMilli() + Math.round(perFileMillis * remaining);
        return Instant.ofEpochMilli(etaMillis);
    }

    private String writeJson(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
