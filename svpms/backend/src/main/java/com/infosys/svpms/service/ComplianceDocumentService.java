package com.infosys.svpms.service;

import com.infosys.svpms.dto.response.ComplianceDocResponse;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface ComplianceDocumentService {
    ComplianceDocResponse upload(Long vendorId, String documentType,
                                  String issueDate, String expiryDate,
                                  MultipartFile file, String actorEmail);
    List<ComplianceDocResponse> getByVendor(Long vendorId);
    void delete(Long docId, String actorEmail);
    ResponseEntity<Resource> downloadDocument(Long docId);
}
