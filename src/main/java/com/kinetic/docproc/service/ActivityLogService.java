package com.kinetic.docproc.service;

import com.kinetic.docproc.persistence.ActivityLogEntity;
import com.kinetic.docproc.persistence.ActivityLogRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogService(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    @Transactional
    public void append(UUID processId, String level, String message) {
        ActivityLogEntity row = new ActivityLogEntity();
        row.setProcessId(processId);
        row.setCreatedAt(Instant.now());
        row.setLevel(level);
        row.setMessage(message);
        activityLogRepository.save(row);
    }
}
