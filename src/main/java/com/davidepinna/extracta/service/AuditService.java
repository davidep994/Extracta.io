package com.davidepinna.extracta.service;

import com.davidepinna.extracta.model.AuditLog;
import com.davidepinna.extracta.model.Company;
import com.davidepinna.extracta.model.UserAccount;
import com.davidepinna.extracta.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void record(Company company, UserAccount user, String action,
                       String entityType, Long entityId, String details) {
        auditLogRepository.save(new AuditLog(company, user, action, entityType, entityId, details));
    }
}
