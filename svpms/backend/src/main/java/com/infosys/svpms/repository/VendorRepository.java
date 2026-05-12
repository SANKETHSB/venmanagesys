package com.infosys.svpms.repository;

import com.infosys.svpms.entity.Vendor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface VendorRepository extends JpaRepository<Vendor, Long> {
    Optional<Vendor> findByEmail(String email);
    Optional<Vendor> findByGstNumber(String gstNumber);
    Optional<Vendor> findByRegistrationId(String registrationId);
    boolean existsByEmail(String email);
    boolean existsByGstNumber(String gstNumber);
    boolean existsByRegistrationId(String registrationId);
    List<Vendor> findByStatus(Vendor.VendorStatus status);

    /**
     * US 12 AC #1: Search vendors by name, GST, registration ID
     * US 12 AC #4: Multi-criteria filtering supported
     * US 12 AC #5: Results support pagination (via Pageable)
     * US 12 AC #6: Sorting (ascending/descending) via Pageable
     * US 12 AC #7: Case-insensitive search using LOWER()
     * US 12 AC #10: Optimized with indexed DB fields (company_name, gst_number, registration_id)
     * 
     * Search criteria:
     * - Company name (partial match, case-insensitive)
     * - GST number (partial match, case-insensitive)
     * - Registration ID (partial match, case-insensitive)
     * - Status filter (exact match, optional)
     * - Compliance status filter (exact match, optional)
     * 
     * @param search Search term for name, GST, or registration ID
     * @param status Vendor status filter (PENDING, APPROVED, REJECTED, SUSPENDED)
     * @param compliant Compliance status filter (true/false/null)
     * @param pageable Pagination and sorting parameters
     * @return Page of vendors matching criteria
     */
    @Query("SELECT v FROM Vendor v WHERE " +
           "(:search IS NULL OR :search = '' OR " +
           "LOWER(v.companyName) LIKE LOWER(CONCAT('%',:search,'%')) OR " +
           "LOWER(v.gstNumber) LIKE LOWER(CONCAT('%',:search,'%')) OR " +
           "LOWER(v.registrationId) LIKE LOWER(CONCAT('%',:search,'%'))) " +
           "AND (:status IS NULL OR v.status = :status) " +
           "AND (:compliant IS NULL OR v.compliant = :compliant)")
    Page<Vendor> searchVendors(
        @Param("search") String search, 
        @Param("status") Vendor.VendorStatus status, 
        @Param("compliant") Boolean compliant,
        Pageable pageable
    );
}
