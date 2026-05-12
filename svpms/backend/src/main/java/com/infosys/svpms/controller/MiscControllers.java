package com.infosys.svpms.controller;

import com.infosys.svpms.dto.response.*;
import com.infosys.svpms.entity.*;
import com.infosys.svpms.repository.*;
import com.infosys.svpms.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications")
class NotificationController {
    private final NotificationService notifService;
    private final UserRepository userRepo;
    private final VendorRepository vendorRepo;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Page<Notification>>> getMine(
            @AuthenticationPrincipal UserDetails ud,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var info = resolveActor(ud.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("Notifications",
            notifService.getMyNotifications((Long) info[0], (String) info[1],
                PageRequest.of(page, size))));
    }

    @GetMapping("/unread-count")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount(@AuthenticationPrincipal UserDetails ud) {
        var info = resolveActor(ud.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("Count",
            Map.of("count", notifService.getUnreadCount((Long) info[0], (String) info[1]))));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable Long id, @AuthenticationPrincipal UserDetails ud) {
        var info = resolveActor(ud.getUsername());
        notifService.markRead(id, (Long) info[0]);
        return ResponseEntity.ok(ApiResponse.ok("Marked as read"));
    }

    @PatchMapping("/read-all")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> markAllRead(@AuthenticationPrincipal UserDetails ud) {
        var info = resolveActor(ud.getUsername());
        notifService.markAllRead((Long) info[0], (String) info[1]);
        return ResponseEntity.ok(ApiResponse.ok("All marked as read"));
    }

    /**
     * US 13 AC #10: Get notification preferences
     */
    @GetMapping("/preferences")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get notification preferences (US 13 AC #10)", 
               description = "Retrieve user's notification preference settings")
    public ResponseEntity<ApiResponse<Map<Notification.NotificationType, Boolean>>> getPreferences(
            @AuthenticationPrincipal UserDetails ud) {
        var info = resolveActor(ud.getUsername());
        // Cast notifService to NotificationServiceImpl to access preferences methods
        if (notifService instanceof com.infosys.svpms.service.impl.NotificationServiceImpl impl) {
            return ResponseEntity.ok(ApiResponse.ok("Notification preferences",
                impl.getPreferences((Long) info[0], (String) info[1])));
        }
        return ResponseEntity.ok(ApiResponse.ok("Notification preferences", Map.of()));
    }

    /**
     * US 13 AC #10: Update notification preferences
     */
    @PutMapping("/preferences")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update notification preferences (US 13 AC #10)", 
               description = "Enable or disable specific notification types")
    public ResponseEntity<ApiResponse<Void>> updatePreferences(
            @RequestBody Map<Notification.NotificationType, Boolean> preferences,
            @AuthenticationPrincipal UserDetails ud) {
        var info = resolveActor(ud.getUsername());
        if (notifService instanceof com.infosys.svpms.service.impl.NotificationServiceImpl impl) {
            impl.updatePreferences((Long) info[0], (String) info[1], preferences);
        }
        return ResponseEntity.ok(ApiResponse.ok("Notification preferences updated"));
    }

    private Object[] resolveActor(String email) {
        var u = userRepo.findByEmail(email);
        if (u.isPresent()) return new Object[]{u.get().getId(), "USER"};
        var v = vendorRepo.findByEmail(email);
        if (v.isPresent()) return new Object[]{v.get().getId(), "VENDOR"};
        return new Object[]{0L, "USER"};
    }
}

@RestController
@RequestMapping("/audit-logs")
@RequiredArgsConstructor
@Tag(name = "Audit & Compliance")
class AuditController {
    private final AuditService auditService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','COMPLIANCE_OFFICER')")
    public ResponseEntity<ApiResponse<Page<AuditLog>>> getLogs(
            @RequestParam(required = false) Long actorId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        LocalDateTime from = fromDate != null ? LocalDateTime.parse(fromDate) : null;
        LocalDateTime to = toDate != null ? LocalDateTime.parse(toDate) : null;
        return ResponseEntity.ok(ApiResponse.ok("Audit logs",
            auditService.getLogs(actorId, action, entityType, from, to, PageRequest.of(page, size))));
    }

    @GetMapping("/export")
    @PreAuthorize("hasAnyRole('ADMIN','COMPLIANCE_OFFICER')")
    @Operation(summary = "Export audit logs as CSV")
    public ResponseEntity<byte[]> exportCsv(@RequestParam(required = false) String entityType) {
        byte[] csv = auditService.exportCsv(entityType);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=audit-logs.csv")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(csv);
    }
}

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard")
class DashboardController {
    private final com.infosys.svpms.service.impl.DashboardServiceImpl dashboardService;

    @GetMapping("/kpis")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER','COMPLIANCE_OFFICER')")
    @Operation(summary = "Get procurement KPI metrics")
    public ResponseEntity<ApiResponse<DashboardResponse>> getKpis() {
        return ResponseEntity.ok(ApiResponse.ok("Dashboard stats", dashboardService.getStats()));
    }
}
