package com.latticematrix.matrixestate.business;

import com.latticematrix.matrixestate.model.AuthResponse;
import com.latticematrix.matrixestate.model.LoginRequest;

public interface AuthBusiness {

    AuthResponse login(LoginRequest request);

    void sendOtp(String email);

    boolean verifyOtp(String email, String otp);

    void resetPassword(String email, String otp, String newPassword);
}
