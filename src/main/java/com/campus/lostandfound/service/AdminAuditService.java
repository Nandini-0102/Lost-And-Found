package com.campus.lostandfound.service;

import com.campus.lostandfound.model.AdminAudit;
import com.campus.lostandfound.repository.AdminAuditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAuditService {
    private final AdminAuditRepository repository;

    public AdminAuditService(AdminAuditRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(String actor, String action, String details) {
        AdminAudit audit = new AdminAudit();
        audit.setActorRollNumber(actor);
        audit.setAction(action);
        audit.setDetails(details);
        repository.save(audit);
    }
}
