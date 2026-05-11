package com.infosys.svpms.service.impl;

import com.infosys.svpms.dto.response.ComplianceDocResponse;
import com.infosys.svpms.entity.*;
import com.infosys.svpms.exception.ResourceNotFoundException;
import com.infosys.svpms.repository.*;
import com.infosys.svpms.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.File;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor @Slf4j
public class ComplianceDocumentServiceImpl implements ComplianceDocumentService {

    private final ComplianceDocumentRepository repo;
    private final VendorRepository vendorRepo;
    private final UserRepository userRepo;
    private final AuditService audit;

    @Value("${file.upload-dir:./uploads}")
    private String uploadDir;

    @Override @Transactional
    public ComplianceDocResponse upload(Long vendorId, String documentType,
                                         String issueDate, String expiryDate,
                                         MultipartFile file, String actorEmail) {
        Vendor vendor = vendorRepo.findById(vendorId)
            .orElseThrow(() -> new ResourceNotFoundException("Vendor","id",vendorId));

        // Prevent editing compliance docs for APPROVED vendors
        if (vendor.getStatus() == Vendor.VendorStatus.APPROVED) {
            throw new com.infosys.svpms.exception.BusinessException(
                "Cannot upload/modify compliance documents for APPROVED vendors. Contact admin for changes.");
        }

        String fileName = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path path = Paths.get(uploadDir, "compliance", String.valueOf(vendorId));
        try {
            Files.createDirectories(path);
            Files.copy(file.getInputStream(), path.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            log.error("File upload failed: {}", e.getMessage());
            throw new RuntimeException("Failed to store file.");
        }

        // Get current version
        List<ComplianceDocument> existing = repo.findByVendorId(vendorId);
        long count = existing.stream().filter(d -> d.getDocumentType().equals(documentType)).count();

        ComplianceDocument doc = ComplianceDocument.builder()
            .vendor(vendor).documentType(documentType)
            .fileName(file.getOriginalFilename())
            .filePath(path.resolve(fileName).toString())
            .fileSize(file.getSize())
            .issueDate(LocalDate.parse(issueDate))
            .expiryDate(LocalDate.parse(expiryDate))
            .version((int) count + 1)
            .build();

        ComplianceDocument saved = repo.save(doc);

        Long actorId = vendorRepo.findByEmail(actorEmail)
            .map(Vendor::getId)
            .orElse(userRepo.findByEmail(actorEmail).map(User::getId).orElse(0L));
        audit.log(actorId,"VENDOR",vendor.getCompanyName(),"COMPLIANCE_DOC_UPLOADED","ComplianceDocument",saved.getId(),"Uploaded: "+documentType);

        return toResponse(saved);
    }

    @Override
    public List<ComplianceDocResponse> getByVendor(Long vendorId) {
        return repo.findByVendorId(vendorId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override @Transactional
    public void delete(Long docId, String actorEmail) {
        ComplianceDocument doc = repo.findById(docId)
            .orElseThrow(() -> new ResourceNotFoundException("Document","id",docId));
        try { Files.deleteIfExists(Paths.get(doc.getFilePath())); } catch (Exception ignored) {}
        repo.delete(doc);
    }

    @Override
    public ResponseEntity<Resource> downloadDocument(Long docId) {
        ComplianceDocument doc = repo.findById(docId)
            .orElseThrow(() -> new ResourceNotFoundException("Document","id",docId));
        
        try {
            Path filePath = Paths.get(doc.getFilePath());
            Resource resource = new UrlResource(filePath.toUri());
            
            if (resource.exists() && resource.isReadable()) {
                String contentType = Files.probeContentType(filePath);
                if (contentType == null) {
                    contentType = "application/octet-stream";
                }
                
                return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                        "inline; filename=\"" + doc.getFileName() + "\"")
                    .body(resource);
            } else {
                throw new RuntimeException("File not found or not readable");
            }
        } catch (Exception e) {
            log.error("Error downloading file: {}", e.getMessage());
            throw new RuntimeException("Failed to download file");
        }
    }

    private ComplianceDocResponse toResponse(ComplianceDocument d) {
        return ComplianceDocResponse.builder()
            .id(d.getId()).vendorId(d.getVendor().getId())
            .vendorName(d.getVendor().getCompanyName())
            .documentType(d.getDocumentType()).fileName(d.getFileName())
            .fileSize(d.getFileSize()).issueDate(d.getIssueDate())
            .expiryDate(d.getExpiryDate()).isExpired(d.isExpired())
            .version(d.getVersion()).uploadedAt(d.getUploadedAt())
            .build();
    }
}
