package com.kinetic.docproc.web;

import com.kinetic.docproc.service.ProcessApplicationService;
import com.kinetic.docproc.web.dto.ActivityLogEntryDto;
import com.kinetic.docproc.web.dto.ProcessResponse;
import com.kinetic.docproc.web.dto.ProcessStartRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/process")
@Tag(name = "Process", description = "Document processing control and monitoring")
public class ProcessController {

    private final ProcessApplicationService processApplicationService;

    public ProcessController(ProcessApplicationService processApplicationService) {
        this.processApplicationService = processApplicationService;
    }

    @PostMapping("/start")
    @Operation(summary = "Start a new analysis process")
    public ResponseEntity<ProcessResponse> start(@Valid @RequestBody(required = false) ProcessStartRequest body) {
        ProcessStartRequest req = body != null ? body : new ProcessStartRequest();
        ProcessResponse created = processApplicationService.startProcess(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/stop/{process_id}")
    @Operation(summary = "Stop a specific process")
    public ProcessResponse stop(@PathVariable("process_id") UUID processId) {
        return processApplicationService.stopProcess(processId);
    }

    @PostMapping("/pause/{process_id}")
    @Operation(summary = "Pause a running process")
    public ProcessResponse pause(@PathVariable("process_id") UUID processId) {
        return processApplicationService.pauseProcess(processId);
    }

    @PostMapping("/resume/{process_id}")
    @Operation(summary = "Resume a paused process")
    public ProcessResponse resume(@PathVariable("process_id") UUID processId) {
        return processApplicationService.resumeProcess(processId);
    }

    @GetMapping("/status/{process_id}")
    @Operation(summary = "Query the status of a process")
    public ProcessResponse status(@PathVariable("process_id") UUID processId) {
        return processApplicationService.getStatus(processId);
    }

    @GetMapping("/list")
    @Operation(summary = "List all processes and their states")
    public List<ProcessResponse> list() {
        return processApplicationService.listProcesses();
    }

    @GetMapping("/results/{process_id}")
    @Operation(summary = "Get analysis results")
    public ProcessResponse results(@PathVariable("process_id") UUID processId) {
        return processApplicationService.getResults(processId);
    }

    @GetMapping("/logs/{process_id}")
    @Operation(summary = "List persisted activity logs for a process")
    public List<ActivityLogEntryDto> logs(@PathVariable("process_id") UUID processId) {
        return processApplicationService.getActivityLogs(processId);
    }
}
