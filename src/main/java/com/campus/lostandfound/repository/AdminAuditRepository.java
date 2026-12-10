package com.campus.lostandfound.repository;

import com.campus.lostandfound.model.AdminAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AdminAuditRepository extends JpaRepository<AdminAudit, Long> {
    List<AdminAudit> findTop100ByOrderByCreatedAtDesc();
}
