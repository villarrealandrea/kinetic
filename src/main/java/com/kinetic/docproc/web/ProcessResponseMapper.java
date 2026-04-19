package com.kinetic.docproc.web;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kinetic.docproc.persistence.AnalysisProcessEntity;
import com.kinetic.docproc.web.dto.ProcessResponse;
import com.kinetic.docproc.web.dto.ProgressDto;
import com.kinetic.docproc.web.dto.ResultsDto;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ProcessResponseMapper {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_INSTANT;

    private final ObjectMapper objectMapper;

    public ProcessResponseMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ProcessResponse toResponse(AnalysisProcessEntity e) {
        ProcessResponse r = new ProcessResponse();
        r.setProcessId(e.getId().toString());
        r.setStatus(e.getStatus());
        if (e.getStartedAt() != null) {
            r.setStartedAt(ISO.format(e.getStartedAt()));
        }
        if (e.getEstimatedCompletion() != null) {
            r.setEstimatedCompletion(ISO.format(e.getEstimatedCompletion()));
        }

        int total = Math.max(0, e.getTotalFiles());
        int done = Math.max(0, e.getProcessedFiles());
        double pct = total == 0 ? 0.0 : (done * 100.0 / total);
        r.setProgress(new ProgressDto(total, done, Math.round(pct * 10.0) / 10.0));

        ResultsDto res = new ResultsDto();
        res.setTotalWords(e.getTotalWords());
        res.setTotalLines(e.getTotalLines());
        res.setTotalChars(e.getTotalChars());
        res.setMostFrequentWords(readList(e.getMostFrequentWordsJson()));
        res.setFilesProcessed(readList(e.getFilesProcessedJson()));
        res.setContentSummary(e.getSummaryText());
        r.setResults(res);
        return r;
    }

    private List<String> readList(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }
}
