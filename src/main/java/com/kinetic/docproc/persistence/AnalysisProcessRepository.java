package com.kinetic.docproc.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnalysisProcessRepository extends JpaRepository<AnalysisProcessEntity, UUID> {

    List<AnalysisProcessEntity> findAllByOrderByCreatedAtDesc();
}
