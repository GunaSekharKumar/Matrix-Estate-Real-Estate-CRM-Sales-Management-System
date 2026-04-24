package com.latticematrix.matrixestate.business.impl;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

/**
 * Dummy Email Service for local development
 * 
 * This service is used when spring.mail.enabled=false in application-local.yaml
 * It logs all email operations instead of actually sending emails,
 * allowing the application to run without SMTP configuration.
 * 
 * Usage: Replace the real EmailService in local environment
 */
@Service
@Slf4j
@ConditionalOnProperty(name = "spring.mail.enabled", havingValue = "false", matchIfMissing = true)
public class DummyEmailService {

    /**
     * Dummy OTP email - logs instead of sending
     */
    @Async
    public void sendOtpEmail(String toEmail, String otp) {
        log.info("═══════════════════════════════════════════════════════════");
        log.info("📧 DUMMY EMAIL SERVICE - OTP EMAIL");
        log.info("───────────────────────────────────────────────────────────");
        log.info("TO: {}", toEmail);
        log.info("SUBJECT: Password Reset OTP - Matrix Estates");
        log.info("───────────────────────────────────────────────────────────");
        log.info("Your One-Time Password (OTP) for resetting your password is:");
        log.info("");
        log.info("OTP: {}", otp);
        log.info("");
        log.info("This OTP is valid for 10 minutes.");
        log.info("Do not share this code with anyone.");
        log.info("═══════════════════════════════════════════════════════════");
    }

    /**
     * Dummy welcome email with reset link - logs instead of sending
     */
    @Async
    public void sendUserWelcomeEmailWithResetLink(String toEmail, String username, String resetLink) {
        log.info("═══════════════════════════════════════════════════════════");
        log.info("📧 DUMMY EMAIL SERVICE - WELCOME EMAIL WITH RESET LINK");
        log.info("───────────────────────────────────────────────────────────");
        log.info("TO: {}", toEmail);
        log.info("SUBJECT: Welcome to Matrix Estates - Set Your Password");
        log.info("───────────────────────────────────────────────────────────");
        log.info("Hello {},", username);
        log.info("");
        log.info("Your account has been created.");
        log.info("");
        log.info("Please set your password using the link below:");
        log.info("RESET LINK: {}", resetLink);
        log.info("");
        log.info("This link will expire soon for security reasons.");
        log.info("");
        log.info("Matrix Estates Team");
        log.info("═══════════════════════════════════════════════════════════");
    }

    /**
     * Dummy welcome email with credentials - logs instead of sending
     */
    @Async
    public void sendWelcomeEmailWithCredentials(String toEmail, String name, String username, String password) {
        log.info("═══════════════════════════════════════════════════════════");
        log.info("📧 DUMMY EMAIL SERVICE - WELCOME EMAIL WITH CREDENTIALS");
        log.info("───────────────────────────────────────────────────────────");
        log.info("TO: {}", toEmail);
        log.info("SUBJECT: Welcome to Matrix Estates - Your Credentials");
        log.info("───────────────────────────────────────────────────────────");
        log.info("Hello {},", name);
        log.info("");
        log.info("Your account has been created successfully.");
        log.info("");
        log.info("Here are your login credentials:");
        log.info("Username: {}", username);
        log.info("Password: {}", password);
        log.info("");
        log.info("Please login and change your password immediately for security reasons.");
        log.info("");
        log.info("Regards,");
        log.info("Matrix Estates Team");
        log.info("═══════════════════════════════════════════════════════════");
    }

    /**
     * Dummy password changed notification - logs instead of sending
     */
    @Async
    public void sendPasswordChangedEmail(String toEmail, String username) {
        log.info("═══════════════════════════════════════════════════════════");
        log.info("📧 DUMMY EMAIL SERVICE - PASSWORD CHANGED NOTIFICATION");
        log.info("───────────────────────────────────────────────────────────");
        log.info("TO: {}", toEmail);
        log.info("SUBJECT: Password Change Notification");
        log.info("───────────────────────────────────────────────────────────");
        log.info("Hello {},", username);
        log.info("");
        log.info("Your password has been changed successfully.");
        log.info("");
        log.info("If you did not perform this action, contact support immediately.");
        log.info("");
        log.info("Matrix Estates Team");
        log.info("═══════════════════════════════════════════════════════════");
    }

    /**
     * Dummy company registration email - logs instead of sending
     */
    @Async
    public void sendCompanyRegistrationEmail(String toEmail, String companyName) {
        log.info("═══════════════════════════════════════════════════════════");
        log.info("📧 DUMMY EMAIL SERVICE - COMPANY REGISTRATION EMAIL");
        log.info("───────────────────────────────────────────────────────────");
        log.info("TO: {}", toEmail);
        log.info("SUBJECT: Welcome to Matrix Estates - Company Registration");
        log.info("───────────────────────────────────────────────────────────");
        log.info("Hello {},", companyName);
        log.info("");
        log.info("Your company has been successfully registered in Matrix Estates CRM.");
        log.info("");
        log.info("You may now log in using the credentials provided to your admin.");
        log.info("");
        log.info("Regards,");
        log.info("Matrix Estates Team");
        log.info("═══════════════════════════════════════════════════════════");
    }
}
