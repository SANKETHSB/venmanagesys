package com.infosys.svpms.repository;
import com.infosys.svpms.entity.RFQ;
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
public interface RFQRepository extends JpaRepository<RFQ, Long> {
    Optional<RFQ> findByRfqNumber(String rfqNumber);
    boolean existsByRfqNumber(String rfqNumber);
    List<RFQ> findByStatus(RFQ.RFQStatus status);

    @Query("SELECT r FROM RFQ r WHERE r.status = 'OPEN' AND r.deadline <= :now")
    List<RFQ> findExpiredOpenRFQs(@Param("now") LocalDateTime now);

    @Query("SELECT DISTINCT r FROM RFQ r JOIN r.vendorInvites vi WHERE vi.vendor.id = :vendorId")
    Page<RFQ> findRFQsForVendor(@Param("vendorId") Long vendorId, Pageable pageable);

    @Query("SELECT r FROM RFQ r WHERE (:search IS NULL OR LOWER(r.title) LIKE LOWER(CONCAT('%',:search,'%')) OR LOWER(r.rfqNumber) LIKE LOWER(CONCAT('%',:search,'%'))) AND (:status IS NULL OR r.status = :status)")
    Page<RFQ> searchRFQs(@Param("search") String search, @Param("status") RFQ.RFQStatus status, Pageable pageable);

    List<RFQ> findByCreatedAtAfter(LocalDateTime date);
    
    long countByStatus(RFQ.RFQStatus status);
}
