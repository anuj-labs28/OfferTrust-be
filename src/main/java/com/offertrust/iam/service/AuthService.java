package com.offertrust.iam.service;

import com.offertrust.iam.dto.AuthResponse;
import com.offertrust.iam.dto.LoginRequest;
import com.offertrust.iam.dto.RefreshTokenRequest;
import com.offertrust.iam.dto.RegisterRequest;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    AuthResponse refreshToken(RefreshTokenRequest request);
}
