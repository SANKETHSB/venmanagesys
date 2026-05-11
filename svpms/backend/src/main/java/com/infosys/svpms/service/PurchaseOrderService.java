package com.infosys.svpms.service;

import com.infosys.svpms.dto.request.PORequest;
import com.infosys.svpms.dto.response.POResponse;
import com.infosys.svpms.entity.PurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PurchaseOrderService {
    POResponse generate(Long rfqId, PORequest req, String actorEmail);
    POResponse getById(Long id);
    Page<POResponse> getAll(Long vendorId, PurchaseOrder.POStatus status, Pageable pageable);
    POResponse updateStatus(Long id, PurchaseOrder.POStatus status, String actorEmail);
    byte[] exportPdf(Long id);
}
