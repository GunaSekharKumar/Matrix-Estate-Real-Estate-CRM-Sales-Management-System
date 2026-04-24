package com.latticematrix.matrixestate.controller;

import com.latticematrix.matrixestate.business.AuthBusiness;
import com.latticematrix.matrixestate.model.AuthResponse;
import com.latticematrix.matrixestate.model.ForgotPasswordRequest;
import com.latticematrix.matrixestate.model.LoginRequest;
import com.latticematrix.matrixestate.model.ResetPasswordRequest;
import com.latticematrix.matrixestate.model.VerifyOtpRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthBusiness authBusiness;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        log.info(" Login API called | username={}", request.getEmail());
        return ResponseEntity.ok(authBusiness.login(request));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<String> sendOtp(@RequestBody ForgotPasswordRequest request) {
        log.info(" Forgot-password API called | email={}", request.getEmail());
        authBusiness.sendOtp(request.getEmail());
        return ResponseEntity.ok("OTP sent successfully to your email.");
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<String> verifyOtp(@RequestBody VerifyOtpRequest request) {
        log.info(" Verify-OTP API called | email={} | otp={}", request.getEmail(), request.getOtp());
        boolean isValid = authBusiness.verifyOtp(request.getEmail(), request.getOtp());
        return isValid
                ? ResponseEntity.ok("OTP Verified.")
                : ResponseEntity.badRequest().body("Invalid OTP.");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(@RequestBody ResetPasswordRequest request) {
        log.info(" Reset-password API called | email={}", request.getEmail());
        authBusiness.resetPassword(request.getEmail(), request.getOtp(), request.getNewPassword());
        return ResponseEntity.ok("Password reset successfully.");
    }
}
