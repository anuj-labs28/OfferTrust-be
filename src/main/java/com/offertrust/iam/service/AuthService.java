package com.offertrust.iam.service;

import com.offertrust.iam.dto.AuthResponse;
import com.offertrust.iam.dto.LoginRequest;
import com.offertrust.iam.dto.RefreshTokenRequest;
import com.offertrust.iam.dto.RegisterRequest;
import com.offertrust.iam.dto.UpdateMyProfileRequest;
import com.offertrust.iam.dto.UserProfileResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    AuthResponse refreshToken(RefreshTokenRequest request);
    UserProfileResponse getMyProfile(Long userId);
    UserProfileResponse updateMyProfile(Long userId, UpdateMyProfileRequest request);
}
