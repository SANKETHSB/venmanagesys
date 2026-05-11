package com.infosys.svpms.repository;
import com.infosys.svpms.entity.ComplianceDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface ComplianceDocumentRepository extends JpaRepository<ComplianceDocument, Long> {
    List<ComplianceDocument> findByVendorId(Long vendorId);
    List<ComplianceDocument> findByVendorIdAndIsExpiredFalse(Long vendorId);

    @Query("SELECT d FROM ComplianceDocument d WHERE d.expiryDate <= :threshold AND d.isExpired = false")
    List<ComplianceDocument> findExpiringBefore(@Param("threshold") LocalDate threshold);

    @Query("SELECT d FROM ComplianceDocument d WHERE d.expiryDate < :today AND d.isExpired = false")
    List<ComplianceDocument> findExpiredDocuments(@Param("today") LocalDate today);
}
