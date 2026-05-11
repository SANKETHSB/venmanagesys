package com.infosys.svpms.dto.response;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ComplianceDocResponse {
    private Long id;
    private Long vendorId;
    private String vendorName;
    private String documentType;
    private String fileName;
    private Long fileSize;
    private LocalDate issueDate;
    private LocalDate expiryDate;
    private boolean isExpired;
    private int version;
    private LocalDateTime uploadedAt;
}
