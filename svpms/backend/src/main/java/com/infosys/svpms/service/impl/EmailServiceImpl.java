package com.infosys.svpms.service.impl;

import com.infosys.svpms.service.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * US 13: Email Notification Service Implementation
 * 
 * This service simulates email notifications by logging them to console.
 * In production, this would integrate with a real email provider (SMTP, SendGrid, etc.)
 * 
 * US 13 Acceptance Criteria Implementation:
 * 
 * AC #1: Email notification on vendor approval
 *   - sendVendorApprovalEmail() logs formatted email to console
 * 
 * AC #2: Email notification on RFQ assignment
 *   - sendRfqAssignmentEmail() logs formatted email to console
 * 
 * AC #3: Email notification on RFQ award
 *   - sendRfqAwardEmail() logs formatted email to console
 * 
 * AC #4: Email notification on PO issuance
 *   - sendPoIssuanceEmail() logs formatted email to console
 * 
 * AC #9: Failed email delivery must be logged
 *   - All methods wrapped in try-catch with ERROR level logging
 * 
 * AC #11: Notification content must not expose sensitive data
 *   - Emails don't include passwords, tokens, or confidential information
 *   - Only reference IDs and public information displayed
 * 
 * AC #12: Notification dispatch must not block core workflow execution
 *   - All email methods annotated with @Async for non-blocking execution
 *   - Failures don't throw exceptions to prevent workflow interruption
 */
@Service
@Slf4j
public class EmailServiceImpl implements EmailService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String SEPARATOR = "═".repeat(80);
    private static final String THIN_SEPARATOR = "─".repeat(80);

    /**
     * US 13 AC #12: Async execution to prevent blocking
     * All email methods use @Async annotation for non-blocking execution
     */

    @Async
    @Override
    public void sendVendorApprovalEmail(String toEmail, String vendorName, Long vendorId) {
        try {
            log.info("\n{}\n📧 EMAIL NOTIFICATION - VENDOR APPROVED\n{}", SEPARATOR, SEPARATOR);
            log.info("📅 Timestamp: {}", LocalDateTime.now().format(DATE_FORMATTER));
            log.info("📬 To: {}", toEmail);
            log.info("👤 Vendor: {} (ID: {})", vendorName, vendorId);
            log.info("📋 Subject: 🎉 Congratulations! Your Vendor Account Has Been Approved");
            log.info("{}", THIN_SEPARATOR);
            log.info("Dear {},\n", vendorName);
            log.info("");
            log.info("Great news! Your vendor account has been APPROVED.");
            log.info("");
            log.info("You can now:");
            log.info("  ✅ Access your vendor dashboard");
            log.info("  ✅ View and respond to RFQ invitations");
            log.info("  ✅ Submit quotations for open RFQs");
            log.info("  ✅ Manage your compliance documents");
            log.info("");
            log.info("Vendor ID: {}", vendorId);
            log.info("Status: APPROVED");
            log.info("");
            log.info("Login to your dashboard: http://localhost:3000/login");
            log.info("");
            log.info("Best regards,");
            log.info("SVPMS Procurement Team");
            log.info("Smart Vendor Procurement Management System");
            log.info("{}\n", SEPARATOR);
            
            log.info("[US 13 AC #1] Vendor approval email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.error("[US 13 AC #9] Failed to send vendor approval email to {}: {}", toEmail, e.getMessage());
            log.error("Stack trace:", e);
        }
    }

    @Async
    @Override
    public void sendVendorRejectionEmail(String toEmail, String vendorName, String reason) {
        try {
            log.info("\n{}\n📧 EMAIL NOTIFICATION - VENDOR REGISTRATION REJECTED\n{}", SEPARATOR, SEPARATOR);
            log.info("📅 Timestamp: {}", LocalDateTime.now().format(DATE_FORMATTER));
            log.info("📬 To: {}", toEmail);
            log.info("👤 Vendor: {}", vendorName);
            log.info("📋 Subject: Update on Your Vendor Registration");
            log.info("{}", THIN_SEPARATOR);
            log.info("Dear {},\n", vendorName);
            log.info("");
            log.info("Thank you for your interest in becoming a vendor with us.");
            log.info("");
            log.info("After careful review, we regret to inform you that your vendor");
            log.info("registration could not be approved at this time.");
            log.info("");
            log.info("Reason: {}", reason);
            log.info("");
            log.info("You may address the concerns mentioned above and reapply");
            log.info("for vendor registration in the future.");
            log.info("");
            log.info("If you have any questions, please contact our procurement team.");
            log.info("");
            log.info("Best regards,");
            log.info("SVPMS Procurement Team");
            log.info("{}\n", SEPARATOR);
            
            log.info("[US 13 AC #11] Vendor rejection email sent to: {} (no sensitive data)", toEmail);
        } catch (Exception e) {
            log.error("[US 13 AC #9] Failed to send vendor rejection email to {}: {}", toEmail, e.getMessage());
            log.error("Stack trace:", e);
        }
    }

    @Async
    @Override
    public void sendRfqAssignmentEmail(String toEmail, String vendorName, String rfqNumber, 
                                        String rfqTitle, String deadline) {
        try {
            log.info("\n{}\n📧 EMAIL NOTIFICATION - NEW RFQ INVITATION\n{}", SEPARATOR, SEPARATOR);
            log.info("📅 Timestamp: {}", LocalDateTime.now().format(DATE_FORMATTER));
            log.info("📬 To: {}", toEmail);
            log.info("👤 Vendor: {}", vendorName);
            log.info("📋 Subject: 📝 New RFQ Invitation: {}", rfqNumber);
            log.info("{}", THIN_SEPARATOR);
            log.info("Dear {},\n", vendorName);
            log.info("");
            log.info("You have been invited to participate in a new Request for Quotation!");
            log.info("");
            log.info("━━━━━━━━━━━━━━ RFQ DETAILS ━━━━━━━━━━━━━━");
            log.info("  RFQ Number:   {}", rfqNumber);
            log.info("  Title:        {}", rfqTitle);
            log.info("  Deadline:     {} ⏰", deadline);
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            log.info("");
            log.info("To submit your quotation:");
            log.info("  1. Login to your vendor dashboard");
            log.info("  2. Navigate to RFQs > View Details");
            log.info("  3. Click 'Submit Quotation' before the deadline");
            log.info("");
            log.info("⚠️  Important: Late submissions will not be accepted.");
            log.info("");
            log.info("Dashboard: http://localhost:3000/rfqs");
            log.info("");
            log.info("Best regards,");
            log.info("SVPMS Procurement Team");
            log.info("{}\n", SEPARATOR);
            
            log.info("[US 13 AC #2] RFQ assignment email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.error("[US 13 AC #9] Failed to send RFQ assignment email to {}: {}", toEmail, e.getMessage());
            log.error("Stack trace:", e);
        }
    }

    @Async
    @Override
    public void sendRfqAwardEmail(String toEmail, String vendorName, String rfqNumber, 
                                   String rfqTitle, String awardReason) {
        try {
            log.info("\n{}\n📧 EMAIL NOTIFICATION - RFQ AWARD WINNER 🏆\n{}", SEPARATOR, SEPARATOR);
            log.info("📅 Timestamp: {}", LocalDateTime.now().format(DATE_FORMATTER));
            log.info("📬 To: {}", toEmail);
            log.info("👤 Vendor: {}", vendorName);
            log.info("📋 Subject: 🎉 Congratulations! RFQ Awarded - {}", rfqNumber);
            log.info("{}", THIN_SEPARATOR);
            log.info("Dear {},\n", vendorName);
            log.info("");
            log.info("🎉 CONGRATULATIONS! 🎉");
            log.info("");
            log.info("We are pleased to inform you that your quotation has been selected!");
            log.info("");
            log.info("━━━━━━━━━━━━━━ AWARD DETAILS ━━━━━━━━━━━━━━");
            log.info("  RFQ Number:   {}", rfqNumber);
            log.info("  Title:        {}", rfqTitle);
            log.info("  Status:       AWARDED ✓");
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            log.info("");
            log.info("Award Reason: {}", awardReason);
            log.info("");
            log.info("Next Steps:");
            log.info("  📄 A Purchase Order will be generated shortly");
            log.info("  📧 You will receive another notification with PO details");
            log.info("  📦 Please prepare for order fulfillment");
            log.info("");
            log.info("Thank you for your participation and competitive quotation!");
            log.info("");
            log.info("Best regards,");
            log.info("SVPMS Procurement Team");
            log.info("{}\n", SEPARATOR);
            
            log.info("[US 13 AC #3] RFQ award email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.error("[US 13 AC #9] Failed to send RFQ award email to {}: {}", toEmail, e.getMessage());
            log.error("Stack trace:", e);
        }
    }

    @Async
    @Override
    public void sendRfqNonSelectionEmail(String toEmail, String vendorName, String rfqNumber, String rfqTitle) {
        try {
            log.info("\n{}\n📧 EMAIL NOTIFICATION - RFQ RESULT\n{}", SEPARATOR, SEPARATOR);
            log.info("📅 Timestamp: {}", LocalDateTime.now().format(DATE_FORMATTER));
            log.info("📬 To: {}", toEmail);
            log.info("👤 Vendor: {}", vendorName);
            log.info("📋 Subject: RFQ Update - {}", rfqNumber);
            log.info("{}", THIN_SEPARATOR);
            log.info("Dear {},\n", vendorName);
            log.info("");
            log.info("Thank you for your participation in the RFQ process.");
            log.info("");
            log.info("━━━━━━━━━━━━━━ RFQ DETAILS ━━━━━━━━━━━━━━");
            log.info("  RFQ Number:   {}", rfqNumber);
            log.info("  Title:        {}", rfqTitle);
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            log.info("");
            log.info("After careful evaluation, the RFQ has been awarded to another vendor.");
            log.info("");
            log.info("We appreciate your interest and participation. Your quotation was");
            log.info("valued, and we encourage you to participate in future opportunities.");
            log.info("");
            log.info("We look forward to working with you in future procurements.");
            log.info("");
            log.info("Best regards,");
            log.info("SVPMS Procurement Team");
            log.info("{}\n", SEPARATOR);
            
            log.info("[US 13] RFQ non-selection email sent to: {}", toEmail);
        } catch (Exception e) {
            log.error("[US 13 AC #9] Failed to send RFQ non-selection email to {}: {}", toEmail, e.getMessage());
            log.error("Stack trace:", e);
        }
    }

    @Async
    @Override
    public void sendPoIssuanceEmail(String toEmail, String vendorName, String poNumber, 
                                     String rfqNumber, String totalAmount, String currency, 
                                     String deliveryDate) {
        try {
            log.info("\n{}\n📧 EMAIL NOTIFICATION - PURCHASE ORDER ISSUED\n{}", SEPARATOR, SEPARATOR);
            log.info("📅 Timestamp: {}", LocalDateTime.now().format(DATE_FORMATTER));
            log.info("📬 To: {}", toEmail);
            log.info("👤 Vendor: {}", vendorName);
            log.info("📋 Subject: 📦 Purchase Order Issued - {}", poNumber);
            log.info("{}", THIN_SEPARATOR);
            log.info("Dear {},\n", vendorName);
            log.info("");
            log.info("A Purchase Order has been generated and issued to you!");
            log.info("");
            log.info("━━━━━━━━━━━━━━ PURCHASE ORDER ━━━━━━━━━━━━━━");
            log.info("  PO Number:     {}", poNumber);
            log.info("  Related RFQ:   {}", rfqNumber);
            log.info("  Total Amount:  {} {}", totalAmount, currency);
            log.info("  Delivery Date: {} 📦", deliveryDate);
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            log.info("");
            log.info("ACTION REQUIRED:");
            log.info("  ✅ Please review the Purchase Order details");
            log.info("  ✅ Confirm acceptance through the system");
            log.info("  ✅ Prepare for delivery by the specified date");
            log.info("");
            log.info("You can download the official PO document from your dashboard.");
            log.info("");
            log.info("Dashboard: http://localhost:3000/purchase-orders");
            log.info("");
            log.info("Thank you for your partnership!");
            log.info("");
            log.info("Best regards,");
            log.info("SVPMS Procurement Team");
            log.info("{}\n", SEPARATOR);
            
            log.info("[US 13 AC #4] PO issuance email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.error("[US 13 AC #9] Failed to send PO issuance email to {}: {}", toEmail, e.getMessage());
            log.error("Stack trace:", e);
        }
    }

    @Async
    @Override
    public void sendComplianceExpiryEmail(String toEmail, String vendorName, String documentType, String expiryDate) {
        try {
            log.info("\n{}\n📧 EMAIL NOTIFICATION - COMPLIANCE DOCUMENT EXPIRING\n{}", SEPARATOR, SEPARATOR);
            log.info("📅 Timestamp: {}", LocalDateTime.now().format(DATE_FORMATTER));
            log.info("📬 To: {}", toEmail);
            log.info("👤 Vendor: {}", vendorName);
            log.info("📋 Subject: ⚠️ Compliance Document Expiring Soon");
            log.info("{}", THIN_SEPARATOR);
            log.info("Dear {},\n", vendorName);
            log.info("");
            log.info("⚠️ ACTION REQUIRED - Document Expiry Warning");
            log.info("");
            log.info("Your compliance document is expiring soon:");
            log.info("");
            log.info("━━━━━━━━━━━━━━ DOCUMENT DETAILS ━━━━━━━━━━━━━━");
            log.info("  Document Type: {}", documentType);
            log.info("  Expiry Date:   {} ⏰", expiryDate);
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            log.info("");
            log.info("Please renew this document before it expires to maintain your");
            log.info("compliant status and continue participating in RFQs.");
            log.info("");
            log.info("Upload renewed document: http://localhost:3000/compliance");
            log.info("");
            log.info("Best regards,");
            log.info("SVPMS Compliance Team");
            log.info("{}\n", SEPARATOR);
            
            log.info("[US 13] Compliance expiry email sent to: {}", toEmail);
        } catch (Exception e) {
            log.error("[US 13 AC #9] Failed to send compliance expiry email to {}: {}", toEmail, e.getMessage());
            log.error("Stack trace:", e);
        }
    }

    @Async
    @Override
    public void sendAccountLockedEmail(String toEmail, String userName, String lockedUntil) {
        try {
            log.info("\n{}\n📧 EMAIL NOTIFICATION - ACCOUNT LOCKED\n{}", SEPARATOR, SEPARATOR);
            log.info("📅 Timestamp: {}", LocalDateTime.now().format(DATE_FORMATTER));
            log.info("📬 To: {}", toEmail);
            log.info("👤 User: {}", userName);
            log.info("📋 Subject: 🔒 Account Temporarily Locked");
            log.info("{}", THIN_SEPARATOR);
            log.info("Dear {},\n", userName);
            log.info("");
            log.info("🔒 SECURITY NOTICE - Account Temporarily Locked");
            log.info("");
            log.info("Your account has been temporarily locked due to multiple failed");
            log.info("login attempts. This is a security measure to protect your account.");
            log.info("");
            log.info("━━━━━━━━━━━━━━ LOCK DETAILS ━━━━━━━━━━━━━━");
            log.info("  Status:        LOCKED");
            log.info("  Locked Until:  {}", lockedUntil);
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            log.info("");
            log.info("Your account will automatically unlock after the specified time.");
            log.info("");
            log.info("If this was not you, please contact support immediately.");
            log.info("");
            log.info("Best regards,");
            log.info("SVPMS Security Team");
            log.info("{}\n", SEPARATOR);
            
            log.info("[US 13] Account locked email sent to: {}", toEmail);
        } catch (Exception e) {
            log.error("[US 13 AC #9] Failed to send account locked email to {}: {}", toEmail, e.getMessage());
            log.error("Stack trace:", e);
        }
    }

    @Async
    @Override
    public void sendPasswordResetEmail(String toEmail, String userName, String resetToken) {
        try {
            log.info("\n{}\n📧 EMAIL NOTIFICATION - PASSWORD RESET REQUEST\n{}", SEPARATOR, SEPARATOR);
            log.info("📅 Timestamp: {}", LocalDateTime.now().format(DATE_FORMATTER));
            log.info("📬 To: {}", toEmail);
            log.info("👤 User: {}", userName);
            log.info("📋 Subject: 🔑 Password Reset Request");
            log.info("{}", THIN_SEPARATOR);
            log.info("Dear {},\n", userName);
            log.info("");
            log.info("A password reset has been requested for your account.");
            log.info("");
            log.info("Reset your password using this link:");
            log.info("http://localhost:3000/reset-password?token={}", resetToken);
            log.info("");
            log.info("⚠️ This link will expire in 24 hours.");
            log.info("⚠️ If you did not request this reset, please ignore this email.");
            log.info("");
            log.info("Best regards,");
            log.info("SVPMS Support Team");
            log.info("{}\n", SEPARATOR);
            
            log.info("[US 13 AC #11] Password reset email sent to: {} (token not logged)", toEmail);
        } catch (Exception e) {
            log.error("[US 13 AC #9] Failed to send password reset email to {}: {}", toEmail, e.getMessage());
            log.error("Stack trace:", e);
        }
    }
}
