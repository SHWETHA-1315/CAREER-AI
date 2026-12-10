package com.careerai.api;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface ResumeAnalysisRepository extends JpaRepository<ResumeAnalysisRecord, UUID> {
    Optional<ResumeAnalysisRecord> findFirstByOwnerEmailOrderByCreatedAtDesc(String ownerEmail);
}
