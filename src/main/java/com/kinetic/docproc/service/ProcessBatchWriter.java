package com.kinetic.docproc.service;

import com.kinetic.docproc.domain.ProcessStateMachine;
import com.kinetic.docproc.domain.ProcessStatus;
import com.kinetic.docproc.persistence.AnalysisProcessEntity;
import com.kinetic.docproc.persistence.AnalysisProcessRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProcessBatchWriter {

    private final AnalysisProcessRepository processRepository;

    public ProcessBatchWriter(AnalysisProcessRepository processRepository) {
        this.processRepository = processRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markRunning(UUID id) {
        AnalysisProcessEntity e = processRepository.findById(id).orElseThrow();
        if (e.getStatus() == ProcessStatus.RUNNING) {
            return;
        }
        if (e.getStatus() != ProcessStatus.PENDING) {
            return;
        }
        ProcessStateMachine.validateTransition(ProcessStatus.PENDING, ProcessStatus.RUNNING);
        e.setStatus(ProcessStatus.RUNNING);
        if (e.getStartedAt() == null) {
            e.setStartedAt(Instant.now());
        }
        processRepository.save(e);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveProgress(
            UUID id,
            int processedFiles,
            long totalWords,
            long totalLines,
            long totalChars,
            String mostFrequentWordsJson,
            String filesProcessedJson,
            String summaryText,
            Instant estimatedCompletion) {
        AnalysisProcessEntity e = processRepository.findById(id).orElseThrow();
        if (ProcessStateMachine.isTerminal(e.getStatus())) {
            return;
        }
        e.setProcessedFiles(processedFiles);
        e.setTotalWords(totalWords);
        e.setTotalLines(totalLines);
        e.setTotalChars(totalChars);
        e.setMostFrequentWordsJson(mostFrequentWordsJson);
        e.setFilesProcessedJson(filesProcessedJson);
        e.setSummaryText(summaryText);
        e.setEstimatedCompletion(estimatedCompletion);
        processRepository.save(e);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markCompleted(UUID id) {
        AnalysisProcessEntity e = processRepository.findById(id).orElseThrow();
        if (ProcessStateMachine.isTerminal(e.getStatus())) {
            return;
        }
        ProcessStateMachine.validateTransition(e.getStatus(), ProcessStatus.COMPLETED);
        e.setStatus(ProcessStatus.COMPLETED);
        e.setCompletedAt(Instant.now());
        e.setEstimatedCompletion(e.getCompletedAt());
        processRepository.save(e);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID id, String message) {
        AnalysisProcessEntity e = processRepository.findById(id).orElseThrow();
        if (ProcessStateMachine.isTerminal(e.getStatus())) {
            return;
        }
        ProcessStateMachine.validateTransition(e.getStatus(), ProcessStatus.FAILED);
        e.setStatus(ProcessStatus.FAILED);
        e.setCompletedAt(Instant.now());
        processRepository.save(e);
    }

    /** When the job never left the queue successfully (e.g. executor rejection). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailedWhilePending(UUID id) {
        AnalysisProcessEntity e = processRepository.findById(id).orElseThrow();
        if (e.getStatus() != ProcessStatus.PENDING) {
            return;
        }
        ProcessStateMachine.validateTransition(ProcessStatus.PENDING, ProcessStatus.FAILED);
        e.setStatus(ProcessStatus.FAILED);
        e.setCompletedAt(Instant.now());
        processRepository.save(e);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AnalysisProcessEntity refresh(UUID id) {
        return processRepository.findById(id).orElseThrow();
    }

}
