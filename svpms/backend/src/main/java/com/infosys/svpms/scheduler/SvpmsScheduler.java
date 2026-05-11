package com.infosys.svpms.scheduler;

import com.infosys.svpms.entity.*;
import com.infosys.svpms.repository.*;
import com.infosys.svpms.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Component @RequiredArgsConstructor @Slf4j
public class SvpmsScheduler {

    private final RfqService rfqService;
    private final ComplianceDocumentRepository complianceRepo;
    private final VendorRepository vendorRepo;
    private final NotificationService notifService;
    private final AuditService auditService;

    @Value("${compliance.expiry.warning.days:30}")
    private int warningDays;

    @Scheduled(cron = "${scheduler.rfq.close-cron:0 0 * * * *}")
    public void autoCloseExpiredRFQs() {
        try {
            log.info("[SCHEDULER] Checking for expired RFQs...");
            rfqService.autoCloseExpired();
        } catch (Exception e) {
            log.error("[SCHEDULER] RFQ auto-close failed: {}", e.getMessage());
        }
    }

    @Scheduled(cron = "${scheduler.compliance.check-cron:0 0 8 * * *}")
    @Transactional
    public void checkComplianceExpiry() {
        try {
            log.info("[SCHEDULER] Running compliance expiry check...");
            LocalDate today = LocalDate.now();
            LocalDate threshold = today.plusDays(warningDays);

            // Mark actually expired documents
            List<ComplianceDocument> expired = complianceRepo.findExpiredDocuments(today);
            expired.forEach(doc -> {
                doc.setExpired(true);
                complianceRepo.save(doc);
                Vendor vendor = doc.getVendor();
                vendor.setCompliant(false);
                vendorRepo.save(vendor);
                notifService.send(vendor.getId(), "VENDOR",
                    "⚠️ Compliance Document Expired",
                    "Your document '" + doc.getDocumentType() + "' expired on " + doc.getExpiryDate() + ". Please upload a new version.",
                    Notification.NotificationType.COMPLIANCE_EXPIRY, doc.getId(), "ComplianceDocument");
                auditService.log(vendor.getId(),"VENDOR",vendor.getCompanyName(),
                    "COMPLIANCE_EXPIRED","ComplianceDocument",doc.getId(),"Document expired: "+doc.getDocumentType());
                log.info("[SCHEDULER] Marked expired: vendorId={}, doc={}", vendor.getId(), doc.getDocumentType());
            });

            // Warn about upcoming expirations
            List<ComplianceDocument> expiring = complianceRepo.findExpiringBefore(threshold);
            expiring.stream().filter(d -> !d.isExpiryWarningSent()).forEach(doc -> {
                notifService.send(doc.getVendor().getId(), "VENDOR",
                    "⚡ Document Expiring Soon",
                    "Your document '" + doc.getDocumentType() + "' will expire on " + doc.getExpiryDate() + ". Please renew it soon.",
                    Notification.NotificationType.COMPLIANCE_EXPIRY, doc.getId(), "ComplianceDocument");
                doc.setExpiryWarningSent(true);
                complianceRepo.save(doc);
            });
        } catch (Exception e) {
            log.error("[SCHEDULER] Compliance check failed: {}", e.getMessage());
        }
    }
}
