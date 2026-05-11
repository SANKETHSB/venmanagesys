package com.infosys.svpms.service;

import com.infosys.svpms.dto.request.VendorRegisterRequest;
import com.infosys.svpms.dto.response.VendorApprovalHistoryResponse;
import com.infosys.svpms.dto.response.VendorResponse;
import com.infosys.svpms.entity.Vendor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface VendorService {
    VendorResponse register(VendorRegisterRequest req);
    VendorResponse approve(Long id, String actorEmail);
    VendorResponse reject(Long id, String reason, String actorEmail);
    VendorResponse suspend(Long id, String reason, String actorEmail);
    VendorResponse getById(Long id);
    Page<VendorResponse> getAll(String search, Vendor.VendorStatus status, Pageable pageable);
    List<VendorResponse> getApproved();
    VendorResponse getMyProfile(String email);
    Vendor findByEmail(String email);
    List<VendorApprovalHistoryResponse> getApprovalHistory(Long vendorId);
}
