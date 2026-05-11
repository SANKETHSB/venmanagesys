package com.infosys.svpms.repository;
import com.infosys.svpms.entity.PurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    Optional<PurchaseOrder> findByPoNumber(String poNumber);
    boolean existsByRfqId(Long rfqId);
    List<PurchaseOrder> findByVendorId(Long vendorId);

    @Query("SELECT p FROM PurchaseOrder p WHERE (:vendorId IS NULL OR p.vendor.id = :vendorId) AND (:status IS NULL OR p.status = :status)")
    Page<PurchaseOrder> filterPOs(@Param("vendorId") Long vendorId, @Param("status") PurchaseOrder.POStatus status, Pageable pageable);
    
    // US 10: Analytics queries
    List<PurchaseOrder> findByVendorIdAndGeneratedAtBetween(Long vendorId, LocalDateTime start, LocalDateTime end);
}
