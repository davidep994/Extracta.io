package com.davidepinna.extracta.repository;

import com.davidepinna.extracta.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findAllByCompanyIdOrderByCreatedAtDesc(Long companyId);

    long countByCompanyIdAndAction(Long companyId, String action);
}
