package com.latticematrix.matrixestate.business.impl;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "spring.mail.enabled", havingValue = "true", matchIfMissing = false)
public class EmailService {

    private final JavaMailSender mailSender;

    @Async
    public void sendOtpEmail(String toEmail, String otp) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(toEmail);
            message.setSubject("Password Reset OTP - Matrix Estates");
            message.setText("Your One-Time Password (OTP) for resetting your password is:\n\n"
                    + otp + "\n\n"
                    + "This OTP is valid for 10 minutes.\n"
                    + "Do not share this code with anyone.");

            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send OTP email: {}", e.getMessage());
        }
    }

    @Async
    public void sendUserWelcomeEmailWithResetLink(String toEmail, String username, String resetLink) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(toEmail);
            message.setSubject("Welcome to Matrix Estates - Set Your Password");
            message.setText("Hello " + username + ",\n\n"
                    + "Your account has been created.\n\n"
                    + "Please set your password using the link below:\n"
                    + resetLink + "\n\n"
                    + "This link will expire soon for security reasons.\n\n"
                    + "Matrix Estates Team");

            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send reset-link email: {}", e.getMessage());
        }
    }

    @Async
    public void sendWelcomeEmailWithCredentials(String toEmail, String name, String username, String password) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(toEmail);
            message.setSubject("Welcome to Matrix Estates - Your Credentials");
            message.setText("Hello " + name + ",\n\n"
                    + "Your account has been created successfully.\n\n"
                    + "Here are your login credentials:\n"
                    + "Username: " + username + "\n"
                    + "Password: " + password + "\n\n"
                    + "Please login and change your password immediately for security reasons.\n\n"
                    + "Regards,\nMatrix Estates Team");

            mailSender.send(message);
            log.info("Credentials email sent to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send credentials email: {}", e.getMessage());
        }
    }

    @Async
    public void sendPasswordChangedEmail(String toEmail, String username) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(toEmail);
            message.setSubject("Password Change Notification");
            message.setText("Hello " + username + ",\n\n"
                    + "Your password has been changed successfully.\n\n"
                    + "If you did not perform this action, contact support immediately.\n\n"
                    + "Matrix Estates Team");

            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send password changed notification: {}", e.getMessage());
        }
    }

    @Async
    public void sendCompanyRegistrationEmail(String toEmail, String companyName) {
        log.info("Sending company registration email to {}", toEmail);
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(toEmail);
            message.setSubject("Welcome to Matrix Estates - Company Registration");
            message.setText(
                    "Hello " + companyName + ",\n\n" +
                            "Your company has been successfully registered in Matrix Estates CRM.\n\n" +
                            "You may now log in using the credentials provided to your admin.\n\n" +
                            "Regards,\nMatrix Estates Team");

            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send company registration email to {}: {}", toEmail, e.getMessage());
        }
    }

}
