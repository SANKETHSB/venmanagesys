package com.infosys.svpms.service.impl;

import com.infosys.svpms.entity.AuditLog;
import com.infosys.svpms.repository.AuditLogRepository;
import com.infosys.svpms.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.util.List;

@Service @RequiredArgsConstructor @Slf4j
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository repo;

    @Async
    @Override
    public void log(Long actorId, String actorType, String actorName, String action,
                    String entityType, Long entityId, String description) {
        log(actorId, actorType, actorName, action, entityType, entityId, null, null, description);
    }

    @Async
    @Override
    public void log(Long actorId, String actorType, String actorName, String action,
                    String entityType, Long entityId, String oldValue, String newValue, String description) {
        try {
            repo.save(AuditLog.builder()
                .actorId(actorId).actorType(actorType).actorName(actorName)
                .action(action).entityType(entityType).entityId(entityId)
                .oldValue(oldValue).newValue(newValue).description(description)
                .build());
        } catch (Exception e) {
            log.error("Audit log failed: {}", e.getMessage());
        }
    }

    @Override
    public Page<AuditLog> getLogs(Long actorId, String action, String entityType,
                                   LocalDateTime from, LocalDateTime to, Pageable pageable) {
        return repo.filterLogs(actorId, action, entityType, from, to, pageable);
    }

    @Override
    public byte[] exportCsv(String entityType) {
        List<AuditLog> logs = entityType != null
            ? repo.filterLogs(null, null, entityType, null, null, Pageable.unpaged()).getContent()
            : repo.findAll();
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             PrintWriter pw = new PrintWriter(baos)) {
            pw.println("ID,Actor,ActorType,Action,Entity,EntityId,Description,Timestamp");
            logs.forEach(l -> pw.printf("%d,%s,%s,%s,%s,%d,%s,%s%n",
                l.getId(), l.getActorName(), l.getActorType(), l.getAction(),
                l.getEntityType(), l.getEntityId(),
                l.getDescription() != null ? l.getDescription().replace(",","") : "",
                l.getTimestamp()));
            pw.flush();
            return baos.toByteArray();
        } catch (Exception e) {
            return new byte[0];
        }
    }
}
