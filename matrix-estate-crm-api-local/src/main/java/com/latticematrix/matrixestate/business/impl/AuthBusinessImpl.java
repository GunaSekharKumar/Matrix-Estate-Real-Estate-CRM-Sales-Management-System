package com.latticematrix.matrixestate.business.impl;

import java.time.LocalDateTime;
import java.util.Random;
import java.util.stream.Collectors;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.latticematrix.matrixestate.business.AuthBusiness;
import com.latticematrix.matrixestate.config.security.jwt.JwtUtils;
import com.latticematrix.matrixestate.entity.Role;
import com.latticematrix.matrixestate.entity.User;
import com.latticematrix.matrixestate.model.AuthResponse;
import com.latticematrix.matrixestate.model.LoginRequest;
import com.latticematrix.matrixestate.repository.UserRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of Authentication Logic.
 * Updated for Email-Only Login.
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class AuthBusinessImpl implements AuthBusiness {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final EmailService emailService;

    @Override
    public AuthResponse login(LoginRequest request) {
        String inputEmail = (request.getEmail() != null) ? request.getEmail() : request.getEmail();

        if (inputEmail == null || request.getPassword() == null) {
            throw new IllegalArgumentException("Email and password are required.");
        }

        // Authenticate using the Email
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(inputEmail.trim(), request.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);

        User user = userRepository.findByEmail(inputEmail.trim())
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        String token = jwtUtils.generateToken(authentication, user);

        String roles = user.getRoles()
                .stream()
                .map(Role::getName)
                .collect(Collectors.joining(","));

        Long companyId = null;
        String companyName = null;

        if (user.getCompany() != null) {
            companyId = user.getCompany().getId();
            companyName = user.getCompany().getCompanyName();
        } else {
            companyName = "LATTICE MATRIX ESTATE";
        }

        return new AuthResponse(token, user.getEmail(), roles, companyId, user.getId(), companyName);
    }

    @Override
    public void sendOtp(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("User not found with email: " + email));

        String otp = String.format("%06d", new Random().nextInt(999999));

        user.setResetOtp(otp);
        user.setResetOtpExpiry(LocalDateTime.now().plusMinutes(10));
        userRepository.save(user);

        emailService.sendOtpEmail(email, otp);
    }

    @Override
    public boolean verifyOtp(String email, String otp) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("User not found with email: " + email));

        if (user.getResetOtp() == null || !user.getResetOtp().equals(otp)) {
            throw new IllegalArgumentException("Invalid OTP.");
        }

        if (user.getResetOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("OTP has expired.");
        }

        return true;
    }

    @Override
    public void resetPassword(String email, String otp, String newPassword) {
        verifyOtp(email, otp);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetOtp(null);
        user.setResetOtpExpiry(null);
        userRepository.save(user);

        // [CHANGED] Pass Name instead of Username for better personalization
        emailService.sendPasswordChangedEmail(user.getEmail(), user.getName());
    }
}