package com.infosys.svpms.repository;
import com.infosys.svpms.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByRecipientIdAndRecipientTypeOrderByCreatedAtDesc(Long recipientId, String recipientType, Pageable pageable);
    long countByRecipientIdAndRecipientTypeAndIsReadFalse(Long recipientId, String recipientType);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.recipientId = :id AND n.recipientType = :type")
    void markAllAsRead(@Param("id") Long id, @Param("type") String type);
}
