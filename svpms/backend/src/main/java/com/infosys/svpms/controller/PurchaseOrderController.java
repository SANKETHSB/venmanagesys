package com.infosys.svpms.controller;

import com.infosys.svpms.dto.request.PORequest;
import com.infosys.svpms.dto.response.*;
import com.infosys.svpms.entity.PurchaseOrder;
import com.infosys.svpms.service.PurchaseOrderService;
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
import java.util.Map;

@RestController
@RequestMapping("/purchase-orders")
@RequiredArgsConstructor
@Tag(name = "Purchase Order Management")
public class PurchaseOrderController {

    private final PurchaseOrderService poService;

    @PostMapping("/rfq/{rfqId}")
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    @Operation(summary = "Generate PO from awarded RFQ")
    public ResponseEntity<ApiResponse<POResponse>> generate(
            @PathVariable Long rfqId,
            @Valid @RequestBody PORequest req,
            @AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Purchase Order generated", poService.generate(rfqId, req, ud.getUsername())));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER','COMPLIANCE_OFFICER')")
    @Operation(summary = "List all POs with filters")
    public ResponseEntity<ApiResponse<Page<POResponse>>> getAll(
            @RequestParam(required = false) Long vendorId,
            @RequestParam(required = false) PurchaseOrder.POStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok("POs fetched",
            poService.getAll(vendorId, status, PageRequest.of(page, size, Sort.by("generatedAt").descending()))));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<POResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("PO fetched", poService.getById(id)));
    }

    @GetMapping("/{id}/export")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER','VENDOR')")
    @Operation(summary = "Download PO as PDF")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long id) {
        byte[] pdf = poService.exportPdf(id);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=PO-" + id + ".pdf")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdf);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER')")
    @Operation(summary = "Update PO status")
    public ResponseEntity<ApiResponse<POResponse>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserDetails ud) {
        PurchaseOrder.POStatus status = PurchaseOrder.POStatus.valueOf(body.get("status"));
        return ResponseEntity.ok(ApiResponse.ok("PO status updated", poService.updateStatus(id, status, ud.getUsername())));
    }
}
