package com.dearus.repository;

import com.dearus.domain.AdminAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.UUID;

public interface AdminAuditRepository extends JpaRepository<AdminAudit, UUID> {
    List<AdminAudit> findAllBySubject_IdOrderByCreatedAtDesc(UUID subjectId, Pageable pageable);
}
