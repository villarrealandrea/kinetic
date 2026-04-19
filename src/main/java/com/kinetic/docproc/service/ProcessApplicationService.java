package com.kinetic.docproc.service;

import com.kinetic.docproc.config.DocProcProperties;
import com.kinetic.docproc.domain.ProcessStateMachine;
import com.kinetic.docproc.domain.ProcessStatus;
import com.kinetic.docproc.persistence.ActivityLogEntity;
import com.kinetic.docproc.persistence.ActivityLogRepository;
import com.kinetic.docproc.persistence.AnalysisProcessEntity;
import com.kinetic.docproc.persistence.AnalysisProcessRepository;
import com.kinetic.docproc.processing.FileSourceScanner;
import com.kinetic.docproc.web.ApiException;
import com.kinetic.docproc.web.ProcessResponseMapper;
import com.kinetic.docproc.web.dto.ActivityLogEntryDto;
import com.kinetic.docproc.web.dto.ProcessResponse;
import com.kinetic.docproc.web.dto.ProcessStartRequest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProcessApplicationService {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_INSTANT;

    private final AnalysisProcessRepository processRepository;
    private final ActivityLogRepository activityLogRepository;
    private final DocumentProcessingEngine documentProcessingEngine;
    private final DocProcProperties docProcProperties;
    private final FileSourceScanner fileSourceScanner;
    private final Executor docProcExecutor;
    private final ProcessBatchWriter processBatchWriter;
    private final ActivityLogService activityLogService;
    private final ProcessResponseMapper processResponseMapper;
    private final ProcessUpdateNotifier processUpdateNotifier;

    public ProcessApplicationService(
            AnalysisProcessRepository processRepository,
            ActivityLogRepository activityLogRepository,
            DocumentProcessingEngine documentProcessingEngine,
            DocProcProperties docProcProperties,
            FileSourceScanner fileSourceScanner,
            @Qualifier("docProcExecutor") Executor docProcExecutor,
            ProcessBatchWriter processBatchWriter,
            ActivityLogService activityLogService,
            ProcessResponseMapper processResponseMapper,
            ProcessUpdateNotifier processUpdateNotifier) {
        this.processRepository = processRepository;
        this.activityLogRepository = activityLogRepository;
        this.documentProcessingEngine = documentProcessingEngine;
        this.docProcProperties = docProcProperties;
        this.fileSourceScanner = fileSourceScanner;
        this.docProcExecutor = docProcExecutor;
        this.processBatchWriter = processBatchWriter;
        this.activityLogService = activityLogService;
        this.processResponseMapper = processResponseMapper;
        this.processUpdateNotifier = processUpdateNotifier;
    }

    @Transactional
    public ProcessResponse startProcess(ProcessStartRequest request) {
        Path folder = resolveFolder(request.getSourceFolder());
        if (!Files.exists(folder)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "source_folder does not exist: " + folder);
        }
        if (!Files.isDirectory(folder)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "source_folder must be a directory containing .txt files, not a single file path. "
                            + "Example: D:/Users/.../test — not a .docx/.pdf path. Export or save plain text as .txt inside that folder.");
        }
        List<Path> files = fileSourceScanner.listTextFiles(folder);
        if (files.isEmpty()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "No .txt files found in the source folder. The directory exists but contains no .txt files "
                            + "(only this folder is scanned, not subfolders). Add at least one .txt file or choose "
                            + "another directory.");
        }

        UUID id = UUID.randomUUID();
        Instant now = Instant.now();

        AnalysisProcessEntity entity = newEntity(id, folder, request, files.size(), now);
        entity.setMostFrequentWordsJson("[]");
        entity.setFilesProcessedJson("[]");
        processRepository.save(entity);
        activityLogService.append(
                id,
                "INFO",
                "Queued process for folder " + folder + " with " + files.size() + " text file(s)");

        try {
            docProcExecutor.execute(() -> documentProcessingEngine.run(id));
        } catch (RejectedExecutionException ex) {
            processBatchWriter.markFailedWhilePending(id);
            activityLogService.append(id, "ERROR", "Executor rejected task: " + ex.getMessage());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Processing queue is saturated");
        }

        processUpdateNotifier.notifyProcessUpdated(id);
        return processResponseMapper.toResponse(processRepository.findById(id).orElseThrow());
    }

    private AnalysisProcessEntity newEntity(
            UUID id, Path folder, ProcessStartRequest request, int totalFiles, Instant createdAt) {
        AnalysisProcessEntity e = new AnalysisProcessEntity();
        e.setId(id);
        e.setCreatedAt(createdAt);
        e.setStatus(ProcessStatus.PENDING);
        e.setSourceFolder(folder.toAbsolutePath().normalize().toString());
        int bs = request.getBatchSize() != null ? request.getBatchSize() : docProcProperties.getDefaultBatchSize();
        e.setBatchSize(bs);
        e.setTotalFiles(totalFiles);
        e.setProcessedFiles(0);
        e.setTotalWords(0);
        e.setTotalLines(0);
        e.setTotalChars(0);
        e.setSummaryText("");
        e.setStopRequested(false);
        return e;
    }

    private Path resolveFolder(String sourceFolder) {
        String raw =
                (sourceFolder == null || sourceFolder.isBlank())
                        ? docProcProperties.getDefaultSourceFolder()
                        : sourceFolder.strip();
        Path p = Path.of(raw).toAbsolutePath().normalize();
        return p;
    }

    @Transactional(readOnly = true)
    public ProcessResponse getStatus(UUID id) {
        AnalysisProcessEntity e =
                processRepository.findById(id).orElseThrow(() -> notFound(id));
        return processResponseMapper.toResponse(e);
    }

    @Transactional(readOnly = true)
    public List<ProcessResponse> listProcesses() {
        return processRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(processResponseMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProcessResponse getResults(UUID id) {
        return getStatus(id);
    }

    @Transactional(readOnly = true)
    public List<ActivityLogEntryDto> getActivityLogs(UUID id) {
        processRepository.findById(id).orElseThrow(() -> notFound(id));
        return activityLogRepository.findByProcessIdOrderByCreatedAtAsc(id).stream()
                .map(this::toLogDto)
                .toList();
    }

    private ActivityLogEntryDto toLogDto(ActivityLogEntity row) {
        return new ActivityLogEntryDto(
                ISO.format(row.getCreatedAt()), row.getLevel(), row.getMessage());
    }

    @Transactional
    public ProcessResponse stopProcess(UUID id) {
        AnalysisProcessEntity e =
                processRepository.findById(id).orElseThrow(() -> notFound(id));
        if (!ProcessStateMachine.canStop(e.getStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "Process in state " + e.getStatus() + " cannot be stopped");
        }
        ProcessStateMachine.validateTransition(e.getStatus(), ProcessStatus.STOPPED);
        e.setStopRequested(true);
        e.setStatus(ProcessStatus.STOPPED);
        e.setCompletedAt(Instant.now());
        processRepository.save(e);
        activityLogService.append(id, "INFO", "Process stopped by API");
        processUpdateNotifier.notifyProcessUpdated(id);
        return processResponseMapper.toResponse(e);
    }

    @Transactional
    public ProcessResponse pauseProcess(UUID id) {
        AnalysisProcessEntity e =
                processRepository.findById(id).orElseThrow(() -> notFound(id));
        if (!ProcessStateMachine.canPause(e.getStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "Process in state " + e.getStatus() + " cannot be paused");
        }
        ProcessStateMachine.validateTransition(e.getStatus(), ProcessStatus.PAUSED);
        e.setStatus(ProcessStatus.PAUSED);
        processRepository.save(e);
        activityLogService.append(id, "INFO", "Process paused by API");
        processUpdateNotifier.notifyProcessUpdated(id);
        return processResponseMapper.toResponse(e);
    }

    @Transactional
    public ProcessResponse resumeProcess(UUID id) {
        AnalysisProcessEntity e =
                processRepository.findById(id).orElseThrow(() -> notFound(id));
        if (!ProcessStateMachine.canResume(e.getStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "Process in state " + e.getStatus() + " cannot be resumed");
        }
        ProcessStateMachine.validateTransition(e.getStatus(), ProcessStatus.RUNNING);
        e.setStatus(ProcessStatus.RUNNING);
        processRepository.save(e);
        activityLogService.append(id, "INFO", "Process resumed by API");
        processUpdateNotifier.notifyProcessUpdated(id);
        return processResponseMapper.toResponse(e);
    }

    private ApiException notFound(UUID id) {
        return new ApiException(HttpStatus.NOT_FOUND, "Unknown process_id: " + id);
    }
}
