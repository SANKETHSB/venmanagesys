package com.infosys.svpms.controller;

import com.infosys.svpms.dto.request.*;
import com.infosys.svpms.dto.response.*;
import com.infosys.svpms.entity.RFQ;
import com.infosys.svpms.service.RfqService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/rfqs")
@RequiredArgsConstructor
@Tag(name = "RFQ Management")
public class RfqController {

    private final RfqService rfqService;

    @PostMapping
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    @Operation(summary = "Create new RFQ")
    public ResponseEntity<ApiResponse<RfqResponse>> create(
            @Valid @RequestBody RfqRequest req,
            @AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("RFQ created", rfqService.create(req, ud.getUsername())));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER','COMPLIANCE_OFFICER')")
    @Operation(summary = "List all RFQs")
    public ResponseEntity<ApiResponse<Page<RfqResponse>>> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) RFQ.RFQStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok("RFQs fetched",
            rfqService.getAll(search, status, PageRequest.of(page, size, Sort.by("createdAt").descending()))));
    }

    @GetMapping("/vendor/{vendorId}")
    @PreAuthorize("hasRole('VENDOR')")
    @Operation(summary = "Get RFQs for a vendor")
    public ResponseEntity<ApiResponse<Page<RfqResponse>>> getForVendor(
            @PathVariable Long vendorId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Vendor RFQs fetched",
            rfqService.getForVendor(vendorId, PageRequest.of(page, size))));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<RfqResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("RFQ fetched", rfqService.getById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    @Operation(summary = "Update RFQ (only OPEN)")
    public ResponseEntity<ApiResponse<RfqResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody RfqRequest req,
            @AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.ok(ApiResponse.ok("RFQ updated", rfqService.update(id, req, ud.getUsername())));
    }

    @PostMapping("/{id}/invite-vendors")
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    @Operation(summary = "Invite additional vendors")
    public ResponseEntity<ApiResponse<RfqResponse>> inviteVendors(
            @PathVariable Long id,
            @RequestBody Map<String, List<Long>> body,
            @AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.ok(ApiResponse.ok("Vendors invited",
            rfqService.inviteVendors(id, body.get("vendorIds"), ud.getUsername())));
    }

    @PatchMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER')")
    @Operation(summary = "Manually close RFQ")
    public ResponseEntity<ApiResponse<RfqResponse>> close(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.ok(ApiResponse.ok("RFQ closed", rfqService.close(id, ud.getUsername())));
    }

    @PatchMapping("/{id}/award")
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    @Operation(summary = "Award RFQ to a vendor")
    public ResponseEntity<ApiResponse<RfqResponse>> award(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails ud) {
        Long quotationId = Long.valueOf(body.get("quotationId").toString());
        String reason = body.getOrDefault("awardReason", "Best value").toString();
        return ResponseEntity.ok(ApiResponse.ok("RFQ awarded", rfqService.award(id, quotationId, reason, ud.getUsername())));
    }

    @PostMapping("/{id}/attachments")
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    @Operation(summary = "Upload attachment to RFQ")
    public ResponseEntity<ApiResponse<String>> uploadAttachment(
            @PathVariable Long id,
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file,
            @AuthenticationPrincipal UserDetails ud) {
        rfqService.uploadAttachment(id, file, ud.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("Attachment uploaded successfully"));
    }

    @GetMapping("/{id}/attachments")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get RFQ attachments")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getAttachments(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Attachments fetched", rfqService.getAttachments(id)));
    }

    @GetMapping("/{id}/revisions")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get RFQ revision history")
    public ResponseEntity<ApiResponse<List<RfqRevisionHistoryResponse>>> getRevisionHistory(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Revision history fetched", rfqService.getRevisionHistory(id)));
    }

    @GetMapping("/{id}/revisions/{revisionNumber}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get specific RFQ revision (read-only)")
    public ResponseEntity<ApiResponse<RfqRevisionHistoryResponse>> getRevisionByNumber(
            @PathVariable Long id,
            @PathVariable int revisionNumber) {
        return ResponseEntity.ok(ApiResponse.ok("Revision fetched", rfqService.getRevisionByNumber(id, revisionNumber)));
    }

    @GetMapping("/{id}/revisions/{revisionNumber}/export")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER')")
    @Operation(summary = "Export RFQ revision as text file")
    public ResponseEntity<byte[]> exportRevision(
            @PathVariable Long id,
            @PathVariable int revisionNumber) {
        byte[] export = rfqService.exportRfqRevision(id, revisionNumber);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=rfq_revision_" + id + "_" + revisionNumber + ".txt")
            .contentType(MediaType.TEXT_PLAIN)
            .body(export);
    }
}
