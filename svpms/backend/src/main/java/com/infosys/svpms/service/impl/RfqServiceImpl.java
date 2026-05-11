package com.infosys.svpms.service.impl;

import com.infosys.svpms.dto.request.*;
import com.infosys.svpms.dto.response.*;
import com.infosys.svpms.entity.*;
import com.infosys.svpms.exception.*;
import com.infosys.svpms.repository.*;
import com.infosys.svpms.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor @Slf4j
public class RfqServiceImpl implements RfqService {

    private final RFQRepository rfqRepo;
    private final RfqItemRepository itemRepo;
    private final RfqVendorInviteRepository inviteRepo;
    private final RfqAttachmentRepository attachmentRepo;
    private final RfqRevisionHistoryRepository revisionHistoryRepo;
    private final VendorRepository vendorRepo;
    private final UserRepository userRepo;
    private final QuotationRepository quotationRepo;
    private final AuditService audit;
    private final NotificationService notif;
    private static final AtomicInteger SEQ = new AtomicInteger(1000);
    
    @org.springframework.beans.factory.annotation.Value("${file.upload-dir:./uploads}")
    private String uploadDir;

    @Override @Transactional
    public RfqResponse create(RfqRequest req, String actorEmail) {
        User actor = userRepo.findByEmail(actorEmail).orElseThrow();
        
        // Duplicate RFQ warning - check for similar title in last 30 days
        List<RFQ> recentRfqs = rfqRepo.findByCreatedAtAfter(LocalDateTime.now().minusDays(30));
        boolean hasSimilar = recentRfqs.stream()
            .anyMatch(r -> r.getTitle().equalsIgnoreCase(req.getTitle().trim()));
        
        if (hasSimilar) {
            log.warn("Potential duplicate RFQ detected: {}", req.getTitle());
            // Log warning but allow creation (business decision)
            audit.log(actor.getId(),"USER",actor.getName(),"DUPLICATE_RFQ_WARNING","RFQ",0L,
                "Potential duplicate RFQ: "+req.getTitle());
        }
        
        // Validate deadline is in future
        if (req.getDeadline().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Deadline must be in the future");
        }
        
        // Validate at least one item
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new BusinessException("RFQ must have at least one item");
        }
        
        // Validate all quantities > 0
        boolean hasInvalidQuantity = req.getItems().stream()
            .anyMatch(item -> item.getQuantity() == null || item.getQuantity() <= 0);
        if (hasInvalidQuantity) {
            throw new BusinessException("All item quantities must be greater than 0");
        }
        
        String rfqNum = "RFQ-" + DateTimeFormatter.ofPattern("yyyyMM").format(LocalDateTime.now()) + "-" + SEQ.incrementAndGet();

        RFQ rfq = RFQ.builder()
            .rfqNumber(rfqNum).title(req.getTitle()).description(req.getDescription())
            .terms(req.getTerms()).deadline(req.getDeadline())
            .createdBy(actor).status(RFQ.RFQStatus.OPEN).build();

        List<RfqItem> items = req.getItems().stream().map(i -> RfqItem.builder()
            .rfq(rfq).itemName(i.getItemName()).description(i.getDescription())
            .quantity(i.getQuantity()).unit(i.getUnit()).specifications(i.getSpecifications()).build()
        ).collect(Collectors.toList());
        rfq.setItems(items);

        RFQ saved = rfqRepo.save(rfq);

        // Invite vendors
        List<Vendor> vendors = vendorRepo.findAllById(req.getInvitedVendorIds())
            .stream().filter(v -> v.getStatus() == Vendor.VendorStatus.APPROVED).collect(Collectors.toList());
        if (vendors.isEmpty()) throw new BusinessException("No approved vendors found in the invite list.");

        vendors.forEach(v -> {
            inviteRepo.save(RfqVendorInvite.builder().rfq(saved).vendor(v).build());
            notif.send(v.getId(),"VENDOR","New RFQ: "+rfqNum,
                "You've been invited to submit a quotation for: "+req.getTitle(),
                Notification.NotificationType.RFQ_ASSIGNED, saved.getId(), "RFQ");
        });

        audit.log(actor.getId(),"USER",actor.getName(),"RFQ_CREATED","RFQ",saved.getId(),"RFQ created: "+rfqNum);
        return toResponse(saved);
    }

    @Override @Transactional
    public RfqResponse update(Long id, RfqRequest req, String actorEmail) {
        RFQ rfq = rfqRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("RFQ","id",id));
        User actor = userRepo.findByEmail(actorEmail).orElseThrow();
        
        // US 05: Editing disabled after award
        if (rfq.getStatus() == RFQ.RFQStatus.AWARDED) {
            throw new BusinessException("Cannot edit RFQ after it has been awarded.");
        }
        
        // US 05: Editing allowed only before deadline
        if (LocalDateTime.now().isAfter(rfq.getDeadline())) {
            throw new BusinessException("Cannot edit RFQ after deadline has passed.");
        }
        
        if (rfq.getStatus() != RFQ.RFQStatus.OPEN)
            throw new BusinessException("Only OPEN RFQs can be updated.");
        
        // Validate deadline is in future
        if (req.getDeadline().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Deadline must be in the future");
        }
        
        // US 05: Prevent deletion of mandatory data
        if (req.getTitle() == null || req.getTitle().trim().isEmpty()) {
            throw new BusinessException("RFQ title is mandatory and cannot be deleted.");
        }
        if (req.getTerms() == null || req.getTerms().trim().isEmpty()) {
            throw new BusinessException("RFQ terms are mandatory and cannot be deleted.");
        }
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new BusinessException("RFQ must have at least one item. Cannot delete all items.");
        }
        
        // US 05: Save current state to revision history before updating
        saveRevisionHistory(rfq, actor, "RFQ updated");
        
        // US 05: Track field-level changes for audit
        StringBuilder changes = new StringBuilder();
        if (!rfq.getTitle().equals(req.getTitle())) {
            audit.log(actor.getId(),"USER",actor.getName(),"RFQ_FIELD_CHANGED","RFQ",id,
                rfq.getTitle(), req.getTitle(), "Title changed");
            changes.append("Title changed; ");
        }
        if (!rfq.getDescription().equals(req.getDescription())) {
            audit.log(actor.getId(),"USER",actor.getName(),"RFQ_FIELD_CHANGED","RFQ",id,
                rfq.getDescription(), req.getDescription(), "Description changed");
            changes.append("Description changed; ");
        }
        if (!rfq.getTerms().equals(req.getTerms())) {
            audit.log(actor.getId(),"USER",actor.getName(),"RFQ_FIELD_CHANGED","RFQ",id,
                rfq.getTerms(), req.getTerms(), "Terms changed");
            changes.append("Terms changed; ");
        }
        
        // Check if deadline is being modified
        boolean deadlineChanged = !rfq.getDeadline().equals(req.getDeadline());
        if (deadlineChanged) {
            log.warn("RFQ {} deadline modified from {} to {}", rfq.getRfqNumber(), rfq.getDeadline(), req.getDeadline());
            audit.log(actor.getId(),"USER",actor.getName(),"RFQ_DEADLINE_MODIFIED","RFQ",id,
                "Deadline changed", rfq.getDeadline().toString(), req.getDeadline().toString());
            changes.append("Deadline changed; ");
            
            // Notify all invited vendors about deadline change
            inviteRepo.findByRfqId(id).forEach(invite -> {
                notif.send(invite.getVendor().getId(),"VENDOR",
                    "RFQ Deadline Modified: "+rfq.getRfqNumber(),
                    "The deadline for '"+rfq.getTitle()+"' has been changed to "+req.getDeadline(),
                    Notification.NotificationType.GENERAL, id, "RFQ");
            });
        }
        
        // Validate quantities
        boolean hasInvalidQuantity = req.getItems().stream()
            .anyMatch(item -> item.getQuantity() == null || item.getQuantity() <= 0);
        if (hasInvalidQuantity) {
            throw new BusinessException("All item quantities must be greater than 0");
        }
        
        // Track item changes
        if (rfq.getItems().size() != req.getItems().size()) {
            changes.append("Items count changed; ");
        }
        
        rfq.setTitle(req.getTitle()); 
        rfq.setDescription(req.getDescription());
        rfq.setTerms(req.getTerms()); 
        rfq.setDeadline(req.getDeadline());
        rfq.setRevisionNumber(rfq.getRevisionNumber() + 1);

        rfq.getItems().clear();
        req.getItems().forEach(i -> rfq.getItems().add(RfqItem.builder()
            .rfq(rfq).itemName(i.getItemName()).description(i.getDescription())
            .quantity(i.getQuantity()).unit(i.getUnit()).specifications(i.getSpecifications()).build()));

        RFQ saved = rfqRepo.save(rfq);
        
        // Notify vendors about update
        inviteRepo.findByRfqId(id).forEach(invite -> {
            notif.send(invite.getVendor().getId(),"VENDOR",
                "RFQ Updated: "+rfq.getRfqNumber(),
                "RFQ '"+rfq.getTitle()+"' has been updated. Revision: "+saved.getRevisionNumber(),
                Notification.NotificationType.GENERAL, id, "RFQ");
        });
        
        audit.log(actor.getId(),"USER",actor.getName(),"RFQ_UPDATED","RFQ",id,
            "RFQ updated, rev "+saved.getRevisionNumber()+". Changes: "+changes.toString());
        return toResponse(saved);
    }

    @Override
    public RfqResponse getById(Long id) {
        return toResponse(rfqRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("RFQ","id",id)));
    }

    @Override
    public Page<RfqResponse> getAll(String search, RFQ.RFQStatus status, Pageable pageable) {
        return rfqRepo.searchRFQs(search, status, pageable).map(this::toResponse);
    }

    @Override
    public Page<RfqResponse> getForVendor(Long vendorId, Pageable pageable) {
        return rfqRepo.findRFQsForVendor(vendorId, pageable).map(this::toResponse);
    }

    @Override @Transactional
    public RfqResponse inviteVendors(Long rfqId, List<Long> vendorIds, String actorEmail) {
        RFQ rfq = rfqRepo.findById(rfqId).orElseThrow(() -> new ResourceNotFoundException("RFQ","id",rfqId));
        User actor = userRepo.findByEmail(actorEmail).orElseThrow();
        vendorIds.forEach(vid -> {
            if (!inviteRepo.existsByRfqIdAndVendorId(rfqId, vid)) {
                vendorRepo.findById(vid).filter(v -> v.getStatus() == Vendor.VendorStatus.APPROVED)
                    .ifPresent(v -> {
                        inviteRepo.save(RfqVendorInvite.builder().rfq(rfq).vendor(v).build());
                        notif.send(v.getId(),"VENDOR","RFQ Invitation: "+rfq.getRfqNumber(),
                            "You've been invited to: "+rfq.getTitle(),
                            Notification.NotificationType.RFQ_ASSIGNED, rfqId, "RFQ");
                    });
            }
        });
        audit.log(actor.getId(),"USER",actor.getName(),"VENDORS_INVITED","RFQ",rfqId,"Invited vendors to RFQ");
        return toResponse(rfqRepo.findById(rfqId).get());
    }

    @Override @Transactional
    public RfqResponse close(Long id, String actorEmail) {
        RFQ rfq = rfqRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("RFQ","id",id));
        User actor = userRepo.findByEmail(actorEmail).orElseThrow();
        rfq.setStatus(RFQ.RFQStatus.CLOSED);
        RFQ saved = rfqRepo.save(rfq);
        audit.log(actor.getId(),"USER",actor.getName(),"RFQ_CLOSED","RFQ",id,"Manually closed by "+actor.getName());
        return toResponse(saved);
    }

    @Override @Transactional
    public RfqResponse award(Long rfqId, Long quotationId, String awardReason, String actorEmail) {
        RFQ rfq = rfqRepo.findById(rfqId).orElseThrow(() -> new ResourceNotFoundException("RFQ","id",rfqId));
        User actor = userRepo.findByEmail(actorEmail).orElseThrow();
        if (rfq.getStatus() == RFQ.RFQStatus.AWARDED)
            throw new BusinessException("RFQ has already been awarded.");
        Quotation winning = quotationRepo.findById(quotationId)
            .orElseThrow(() -> new ResourceNotFoundException("Quotation","id",quotationId));
        if (!winning.getRfq().getId().equals(rfqId))
            throw new BusinessException("Quotation does not belong to this RFQ.");

        // Mark winner
        winning.setStatus(Quotation.QuotationStatus.AWARDED);
        winning.setAwarded(true);
        quotationRepo.save(winning);

        // Reject others
        quotationRepo.findByRfqId(rfqId).stream()
            .filter(q -> !q.getId().equals(quotationId))
            .forEach(q -> { q.setStatus(Quotation.QuotationStatus.REJECTED); quotationRepo.save(q);
                notif.send(q.getVendor().getId(),"VENDOR","RFQ Award Notification",
                    "RFQ "+rfq.getRfqNumber()+" was awarded to another vendor.",
                    Notification.NotificationType.RFQ_AWARDED, rfqId, "RFQ");
            });

        rfq.setStatus(RFQ.RFQStatus.AWARDED);
        rfq.setAwardedVendor(winning.getVendor());
        rfq.setAwardReason(awardReason);
        rfq.setAwardedAt(LocalDateTime.now());
        RFQ saved = rfqRepo.save(rfq);

        // Winner notification
        notif.send(winning.getVendor().getId(),"VENDOR","🏆 RFQ Awarded to You!",
            "Congratulations! Your quotation for "+rfq.getTitle()+" has been selected.",
            Notification.NotificationType.RFQ_AWARDED, rfqId, "RFQ");

        // Update vendor stats
        winning.getVendor().setTotalRfqsWon(winning.getVendor().getTotalRfqsWon() + 1);
        vendorRepo.save(winning.getVendor());

        audit.log(actor.getId(),"USER",actor.getName(),"RFQ_AWARDED","RFQ",rfqId,"Awarded to vendor: "+winning.getVendor().getCompanyName());
        return toResponse(saved);
    }

    @Override @Transactional
    public void autoCloseExpired() {
        List<RFQ> expired = rfqRepo.findExpiredOpenRFQs(LocalDateTime.now());
        expired.forEach(rfq -> {
            rfq.setStatus(RFQ.RFQStatus.CLOSED);
            rfqRepo.save(rfq);
            log.info("Auto-closed RFQ: {}", rfq.getRfqNumber());
            audit.log(0L,"SYSTEM","SCHEDULER","RFQ_AUTO_CLOSED","RFQ",rfq.getId(),"Auto-closed: deadline passed");
        });
    }

    @Override @Transactional
    public void uploadAttachment(Long rfqId, org.springframework.web.multipart.MultipartFile file, String actorEmail) {
        RFQ rfq = rfqRepo.findById(rfqId)
            .orElseThrow(() -> new ResourceNotFoundException("RFQ","id",rfqId));
        User actor = userRepo.findByEmail(actorEmail).orElseThrow();
        
        if (rfq.getStatus() != RFQ.RFQStatus.OPEN) {
            throw new BusinessException("Can only upload attachments to OPEN RFQs");
        }
        
        // US 05: Attachment versioning - mark old attachments with same name as inactive
        List<RfqAttachment> existingAttachments = attachmentRepo.findByRfqId(rfqId);
        existingAttachments.stream()
            .filter(att -> att.getFileName().equals(file.getOriginalFilename()) && att.isActive())
            .forEach(att -> {
                att.setActive(false);
                attachmentRepo.save(att);
                log.info("Marked attachment {} as inactive for versioning", att.getFileName());
            });
        
        String fileName = java.util.UUID.randomUUID() + "_" + file.getOriginalFilename();
        java.nio.file.Path path = java.nio.file.Paths.get(uploadDir, "rfq", String.valueOf(rfqId));
        
        try {
            java.nio.file.Files.createDirectories(path);
            java.nio.file.Files.copy(file.getInputStream(), path.resolve(fileName), 
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            log.error("File upload failed: {}", e.getMessage());
            throw new RuntimeException("Failed to store attachment");
        }
        
        // Get next revision number for this attachment
        int nextRevision = existingAttachments.stream()
            .filter(att -> att.getFileName().equals(file.getOriginalFilename()))
            .mapToInt(RfqAttachment::getRevisionNumber)
            .max()
            .orElse(0) + 1;
        
        RfqAttachment attachment = RfqAttachment.builder()
            .rfq(rfq)
            .fileName(file.getOriginalFilename())
            .filePath(path.resolve(fileName).toString())
            .fileSize(file.getSize())
            .fileType(file.getContentType())
            .revisionNumber(nextRevision)
            .isActive(true)
            .build();
        
        attachmentRepo.save(attachment);
        audit.log(actor.getId(),"USER",actor.getName(),"RFQ_ATTACHMENT_UPLOADED","RFQ",rfqId,
            "Uploaded attachment: "+file.getOriginalFilename()+" (rev "+nextRevision+")");
    }

    @Override
    public List<Map<String, Object>> getAttachments(Long rfqId) {
        return attachmentRepo.findByRfqId(rfqId).stream()
            .filter(RfqAttachment::isActive) // Only return active attachments
            .map(att -> {
                Map<String, Object> map = new java.util.HashMap<>();
                map.put("id", att.getId());
                map.put("fileName", att.getFileName());
                map.put("fileSize", att.getFileSize());
                map.put("fileType", att.getFileType());
                map.put("revisionNumber", att.getRevisionNumber());
                map.put("uploadedAt", att.getUploadedAt());
                return map;
            })
            .collect(Collectors.toList());
    }

    @Override
    public List<RfqRevisionHistoryResponse> getRevisionHistory(Long rfqId) {
        rfqRepo.findById(rfqId).orElseThrow(() -> new ResourceNotFoundException("RFQ","id",rfqId));
        
        return revisionHistoryRepo.findByRfqIdOrderByRevisionNumberDesc(rfqId).stream()
            .map(this::toRevisionHistoryResponse)
            .collect(Collectors.toList());
    }

    @Override
    public RfqRevisionHistoryResponse getRevisionByNumber(Long rfqId, int revisionNumber) {
        rfqRepo.findById(rfqId).orElseThrow(() -> new ResourceNotFoundException("RFQ","id",rfqId));
        
        RfqRevisionHistory revision = revisionHistoryRepo.findByRfqIdAndRevisionNumber(rfqId, revisionNumber);
        if (revision == null) {
            throw new ResourceNotFoundException("RFQ Revision", "revisionNumber", (long) revisionNumber);
        }
        
        return toRevisionHistoryResponse(revision);
    }

    @Override
    public byte[] exportRfqRevision(Long rfqId, int revisionNumber) {
        RfqRevisionHistory revision = revisionHistoryRepo.findByRfqIdAndRevisionNumber(rfqId, revisionNumber);
        if (revision == null) {
            throw new ResourceNotFoundException("RFQ Revision", "revisionNumber", (long) revisionNumber);
        }
        
        StringBuilder export = new StringBuilder();
        export.append("RFQ REVISION EXPORT\n");
        export.append("===================\n\n");
        export.append("RFQ Number: ").append(revision.getRfqNumber()).append("\n");
        export.append("Revision: ").append(revision.getRevisionNumber()).append("\n");
        export.append("Title: ").append(revision.getTitle()).append("\n");
        export.append("Status: ").append(revision.getStatus()).append("\n");
        export.append("Deadline: ").append(revision.getDeadline()).append("\n");
        export.append("Modified By: ").append(revision.getModifiedByName()).append("\n");
        export.append("Modified At: ").append(revision.getCreatedAt()).append("\n\n");
        export.append("Description:\n").append(revision.getDescription()).append("\n\n");
        export.append("Terms:\n").append(revision.getTerms()).append("\n\n");
        export.append("Items:\n").append(revision.getItemsSnapshot()).append("\n\n");
        export.append("Change Description: ").append(revision.getChangeDescription()).append("\n");
        
        return export.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    // Helper method to save revision history
    private void saveRevisionHistory(RFQ rfq, User actor, String changeDescription) {
        try {
            // Create JSON snapshot of items
            StringBuilder itemsJson = new StringBuilder("[");
            if (rfq.getItems() != null) {
                itemsJson.append(rfq.getItems().stream()
                    .map(item -> String.format("{\"itemName\":\"%s\",\"quantity\":%d,\"unit\":\"%s\"}",
                        item.getItemName(), item.getQuantity(), item.getUnit()))
                    .collect(Collectors.joining(",")));
            }
            itemsJson.append("]");
            
            RfqRevisionHistory history = RfqRevisionHistory.builder()
                .rfqId(rfq.getId())
                .rfqNumber(rfq.getRfqNumber())
                .revisionNumber(rfq.getRevisionNumber())
                .title(rfq.getTitle())
                .description(rfq.getDescription())
                .terms(rfq.getTerms())
                .deadline(rfq.getDeadline())
                .status(rfq.getStatus())
                .itemsSnapshot(itemsJson.toString())
                .modifiedBy(actor.getId())
                .modifiedByName(actor.getName())
                .changeDescription(changeDescription)
                .build();
            
            revisionHistoryRepo.save(history);
            log.info("Saved revision history for RFQ {} rev {}", rfq.getRfqNumber(), rfq.getRevisionNumber());
        } catch (Exception e) {
            log.error("Failed to save revision history: {}", e.getMessage());
            // Don't fail the main operation if revision history fails
        }
    }

    private RfqRevisionHistoryResponse toRevisionHistoryResponse(RfqRevisionHistory r) {
        // Parse items from JSON snapshot
        List<RfqItemResponse> items = new ArrayList<>();
        try {
            String itemsJson = r.getItemsSnapshot();
            if (itemsJson != null && !itemsJson.equals("[]")) {
                // Simple JSON parsing for items
                itemsJson = itemsJson.substring(1, itemsJson.length() - 1); // Remove [ ]
                if (!itemsJson.isEmpty()) {
                    String[] itemArray = itemsJson.split("\\},\\{");
                    for (String itemStr : itemArray) {
                        itemStr = itemStr.replace("{", "").replace("}", "");
                        String[] fields = itemStr.split(",");
                        RfqItemResponse item = RfqItemResponse.builder()
                            .itemName(extractJsonValue(fields[0]))
                            .quantity(Integer.parseInt(extractJsonValue(fields[1])))
                            .unit(extractJsonValue(fields[2]))
                            .build();
                        items.add(item);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse items snapshot: {}", e.getMessage());
        }
        
        return RfqRevisionHistoryResponse.builder()
            .id(r.getId())
            .rfqId(r.getRfqId())
            .rfqNumber(r.getRfqNumber())
            .revisionNumber(r.getRevisionNumber())
            .title(r.getTitle())
            .description(r.getDescription())
            .terms(r.getTerms())
            .deadline(r.getDeadline())
            .status(r.getStatus())
            .items(items)
            .modifiedByName(r.getModifiedByName())
            .changeDescription(r.getChangeDescription())
            .createdAt(r.getCreatedAt())
            .build();
    }

    private String extractJsonValue(String field) {
        String[] parts = field.split(":");
        if (parts.length > 1) {
            return parts[1].replace("\"", "").trim();
        }
        return "";
    }

    private RfqResponse toResponse(RFQ r) {
        List<VendorResponse> invited = inviteRepo.findByRfqId(r.getId()).stream().map(inv -> {
            Vendor v = inv.getVendor();
            return VendorResponse.builder().id(v.getId()).companyName(v.getCompanyName())
                .email(v.getEmail()).gstNumber(v.getGstNumber()).status(v.getStatus()).build();
        }).collect(Collectors.toList());

        return RfqResponse.builder()
            .id(r.getId()).rfqNumber(r.getRfqNumber()).title(r.getTitle())
            .description(r.getDescription()).terms(r.getTerms()).deadline(r.getDeadline())
            .status(r.getStatus()).revisionNumber(r.getRevisionNumber())
            .createdByName(r.getCreatedBy() != null ? r.getCreatedBy().getName() : null)
            .createdById(r.getCreatedBy() != null ? r.getCreatedBy().getId() : null)
            .awardedVendorName(r.getAwardedVendor() != null ? r.getAwardedVendor().getCompanyName() : null)
            .awardedVendorId(r.getAwardedVendor() != null ? r.getAwardedVendor().getId() : null)
            .awardReason(r.getAwardReason()).awardedAt(r.getAwardedAt())
            .items(r.getItems() == null ? List.of() : r.getItems().stream().map(i ->
                RfqItemResponse.builder().id(i.getId()).itemName(i.getItemName())
                .description(i.getDescription()).quantity(i.getQuantity())
                .unit(i.getUnit()).specifications(i.getSpecifications()).build()
            ).collect(Collectors.toList()))
            .invitedVendors(invited)
            .quotationCount(r.getQuotations() != null ? r.getQuotations().size() : 0)
            .createdAt(r.getCreatedAt()).updatedAt(r.getUpdatedAt())
            .build();
    }
}
