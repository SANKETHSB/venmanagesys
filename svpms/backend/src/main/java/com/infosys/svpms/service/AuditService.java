package com.infosys.svpms.service;

import com.infosys.svpms.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDateTime;

public interface AuditService {
    void log(Long actorId, String actorType, String actorName, String action,
             String entityType, Long entityId, String description);
    void log(Long actorId, String actorType, String actorName, String action,
             String entityType, Long entityId, String oldValue, String newValue, String description);
    Page<AuditLog> getLogs(Long actorId, String action, String entityType,
                           LocalDateTime from, LocalDateTime to, Pageable pageable);
    byte[] exportCsv(String entityType);
}
