package com.infosys.svpms.service.impl;

import com.infosys.svpms.dto.request.PORequest;
import com.infosys.svpms.dto.response.POResponse;
import com.infosys.svpms.entity.*;
import com.infosys.svpms.exception.*;
import com.infosys.svpms.repository.*;
import com.infosys.svpms.service.*;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

@Service @RequiredArgsConstructor @Slf4j
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

    private final PurchaseOrderRepository repo;
    private final RFQRepository rfqRepo;
    private final QuotationRepository quotationRepo;
    private final UserRepository userRepo;
    private final AuditService audit;
    private final NotificationService notif;
    private static final AtomicInteger SEQ = new AtomicInteger(5000);

    @Override @Transactional
    public POResponse generate(Long rfqId, PORequest req, String actorEmail) {
        if (repo.existsByRfqId(rfqId)) throw new DuplicateException("Purchase Order already exists for this RFQ.");
        RFQ rfq = rfqRepo.findById(rfqId).orElseThrow(() -> new ResourceNotFoundException("RFQ","id",rfqId));
        if (rfq.getStatus() != RFQ.RFQStatus.AWARDED) throw new BusinessException("RFQ must be AWARDED to generate a PO.");
        User actor = userRepo.findByEmail(actorEmail).orElseThrow();
        Quotation winning = quotationRepo.findByRfqId(rfqId).stream()
            .filter(Quotation::isAwarded).findFirst()
            .orElseThrow(() -> new BusinessException("No awarded quotation found."));
        String poNum = "PO-" + DateTimeFormatter.ofPattern("yyyyMM").format(LocalDateTime.now()) + "-" + SEQ.incrementAndGet();
        PurchaseOrder po = PurchaseOrder.builder()
            .poNumber(poNum).rfq(rfq).quotation(winning).vendor(rfq.getAwardedVendor())
            .totalAmount(winning.getTotalAmount().multiply(java.math.BigDecimal.valueOf(1 + winning.getTaxPercentage()/100.0)).setScale(2, java.math.RoundingMode.HALF_UP))
            .currency(winning.getCurrency()).deliveryDate(req.getDeliveryDate())
            .shippingAddress(req.getShippingAddress()).paymentTerms(req.getPaymentTerms())
            .specialInstructions(req.getSpecialInstructions())
            .generatedBy(actor).build();
        PurchaseOrder saved = repo.save(po);
        notif.send(rfq.getAwardedVendor().getId(),"VENDOR","Purchase Order Issued: "+poNum,
            "A Purchase Order has been issued to your company for RFQ: "+rfq.getRfqNumber(),
            Notification.NotificationType.PO_ISSUED, saved.getId(), "PurchaseOrder");
        audit.log(actor.getId(),"USER",actor.getName(),"PO_GENERATED","PurchaseOrder",saved.getId(),"PO: "+poNum);
        return toResponse(saved);
    }

    @Override
    public POResponse getById(Long id) {
        return toResponse(repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder","id",id)));
    }

    @Override
    public Page<POResponse> getAll(Long vendorId, PurchaseOrder.POStatus status, Pageable pageable) {
        return repo.filterPOs(vendorId, status, pageable).map(this::toResponse);
    }

    @Override @Transactional
    public POResponse updateStatus(Long id, PurchaseOrder.POStatus status, String actorEmail) {
        PurchaseOrder po = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder","id",id));
        User actor = userRepo.findByEmail(actorEmail).orElseThrow();
        po.setStatus(status);
        PurchaseOrder saved = repo.save(po);
        audit.log(actor.getId(),"USER",actor.getName(),"PO_STATUS_UPDATED","PurchaseOrder",id,"Status: "+status);
        return toResponse(saved);
    }

    @Override
    public byte[] exportPdf(Long id) {
        PurchaseOrder po = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder","id",id));
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4);
            PdfWriter.getInstance(doc, baos);
            doc.open();
            Font titleFont = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD, BaseColor.DARK_GRAY);
            Font headFont = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD);
            Font normalFont = new Font(Font.FontFamily.HELVETICA, 10);
            doc.add(new Paragraph("PURCHASE ORDER", titleFont));
            doc.add(new Paragraph("PO Number: " + po.getPoNumber(), headFont));
            doc.add(new Paragraph("Date: " + po.getGeneratedAt().toLocalDate(), normalFont));
            doc.add(Chunk.NEWLINE);
            doc.add(new Paragraph("Vendor: " + po.getVendor().getCompanyName(), headFont));
            doc.add(new Paragraph("GST: " + po.getVendor().getGstNumber(), normalFont));
            doc.add(Chunk.NEWLINE);
            doc.add(new Paragraph("RFQ: " + po.getRfq().getRfqNumber() + " - " + po.getRfq().getTitle(), normalFont));
            doc.add(new Paragraph("Total Amount: " + po.getCurrency() + " " + po.getTotalAmount(), headFont));
            doc.add(new Paragraph("Delivery Date: " + po.getDeliveryDate(), normalFont));
            doc.add(new Paragraph("Shipping Address: " + po.getShippingAddress(), normalFont));
            if (po.getPaymentTerms() != null) doc.add(new Paragraph("Payment Terms: " + po.getPaymentTerms(), normalFont));
            if (po.getSpecialInstructions() != null) doc.add(new Paragraph("Special Instructions: " + po.getSpecialInstructions(), normalFont));
            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("PDF export failed: {}", e.getMessage());
            return new byte[0];
        }
    }

    private POResponse toResponse(PurchaseOrder po) {
        return POResponse.builder()
            .id(po.getId()).poNumber(po.getPoNumber())
            .rfqId(po.getRfq().getId()).rfqNumber(po.getRfq().getRfqNumber())
            .vendorId(po.getVendor().getId()).vendorName(po.getVendor().getCompanyName())
            .quotationId(po.getQuotation().getId())
            .totalAmount(po.getTotalAmount()).currency(po.getCurrency())
            .deliveryDate(po.getDeliveryDate()).shippingAddress(po.getShippingAddress())
            .paymentTerms(po.getPaymentTerms()).specialInstructions(po.getSpecialInstructions())
            .status(po.getStatus()).generatedByName(po.getGeneratedBy().getName())
            .generatedAt(po.getGeneratedAt())
            .build();
    }
}
