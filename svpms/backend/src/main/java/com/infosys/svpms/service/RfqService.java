package com.infosys.svpms.service;

import com.infosys.svpms.dto.request.RfqRequest;
import com.infosys.svpms.dto.response.RfqResponse;
import com.infosys.svpms.dto.response.RfqRevisionHistoryResponse;
import com.infosys.svpms.entity.RFQ;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Map;

public interface RfqService {
    RfqResponse create(RfqRequest req, String actorEmail);
    RfqResponse update(Long id, RfqRequest req, String actorEmail);
    RfqResponse getById(Long id);
    Page<RfqResponse> getAll(String search, RFQ.RFQStatus status, Pageable pageable);
    Page<RfqResponse> getForVendor(Long vendorId, Pageable pageable);
    RfqResponse inviteVendors(Long rfqId, List<Long> vendorIds, String actorEmail);
    RfqResponse close(Long id, String actorEmail);
    RfqResponse award(Long rfqId, Long quotationId, String awardReason, String actorEmail);
    void autoCloseExpired();
    void uploadAttachment(Long rfqId, MultipartFile file, String actorEmail);
    List<Map<String, Object>> getAttachments(Long rfqId);
    List<RfqRevisionHistoryResponse> getRevisionHistory(Long rfqId);
    RfqRevisionHistoryResponse getRevisionByNumber(Long rfqId, int revisionNumber);
    byte[] exportRfqRevision(Long rfqId, int revisionNumber);
}
