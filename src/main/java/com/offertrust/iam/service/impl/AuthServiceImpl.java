package com.offertrust.iam.service.impl;

import com.offertrust.candidate.domain.CandidateProfile;
import com.offertrust.candidate.repository.CandidateProfileRepository;
import com.offertrust.core.exception.BadRequestException;
import com.offertrust.core.exception.DuplicateResourceException;
import com.offertrust.core.exception.ForbiddenException;
import com.offertrust.core.exception.ResourceNotFoundException;
import com.offertrust.core.security.JwtService;
import com.offertrust.core.security.UserPrincipal;
import com.offertrust.iam.domain.User;
import com.offertrust.iam.dto.AuthResponse;
import com.offertrust.iam.dto.LoginRequest;
import com.offertrust.iam.dto.RefreshTokenRequest;
import com.offertrust.iam.dto.RegisterRequest;
import com.offertrust.iam.enums.Role;
import com.offertrust.iam.repository.UserRepository;
import com.offertrust.iam.service.AuthService;
import com.offertrust.organization.domain.HrProfile;
import com.offertrust.organization.domain.Organization;
import com.offertrust.organization.repository.HrProfileRepository;
import com.offertrust.organization.repository.OrganizationRepository;
import com.offertrust.verification.domain.PlacementCoordinatorProfile;
import com.offertrust.verification.enums.ApplicationStatus;
import com.offertrust.verification.repository.PlacementCoordinatorProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final HrProfileRepository hrProfileRepository;
    private final OrganizationRepository organizationRepository;
    private final PlacementCoordinatorProfileRepository coordinatorProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new DuplicateResourceException("An account with this email already exists");
        }
        if (request.getRole() == Role.PLATFORM_ADMIN) {
            throw new ForbiddenException("Self-registration as PLATFORM_ADMIN is not permitted");
        }

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(request.getEmail().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .active(true)
                .blacklisted(false)
                .build();
        user = userRepository.save(user);

        if (request.getRole() == Role.CANDIDATE) {
            candidateProfileRepository.save(CandidateProfile.builder().user(user).build());
        } else if (request.getRole() == Role.HR || request.getRole() == Role.COMPANY_ADMIN) {
            if (request.getOrganizationId() == null) {
                throw new BadRequestException("Organization ID is required for HR / Company Admin registration");
            }
            Organization org = organizationRepository.findById(request.getOrganizationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
            hrProfileRepository.save(HrProfile.builder()
                    .user(user)
                    .organization(org)
                    .designation(request.getDesignation())
                    .workEmail(user.getEmail())
                    .verifiedHr(false)
                    .applicationStatus(ApplicationStatus.PENDING)
                    .companyAuthorized(false)
                    .build());
        } else if (request.getRole() == Role.PLACEMENT_COORDINATOR) {
            coordinatorProfileRepository.save(PlacementCoordinatorProfile.builder()
                    .user(user)
                    .contactNumber(request.getContactNumber())
                    .personalEmail(request.getPersonalEmail())
                    .collegeName(request.getCollegeName())
                    .officialCollegeEmail(request.getOfficialCollegeEmail() != null
                            ? request.getOfficialCollegeEmail()
                            : user.getEmail())
                    .employeeId(request.getEmployeeId())
                    .applicationStatus(ApplicationStatus.PENDING)
                    .build());
        }

        return buildAuthResponse(new UserPrincipal(user));
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail().trim().toLowerCase(), request.getPassword())
        );

        User user = userRepository.findByEmailIgnoreCase(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.isBlacklisted()) {
            throw new ForbiddenException("Account is blacklisted. Please submit an appeal through support.");
        }

        return buildAuthResponse(new UserPrincipal(user));
    }

    @Override
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String token = request.getRefreshToken();
        if (!jwtService.isRefreshToken(token)) {
            throw new BadRequestException("Invalid or expired refresh token");
        }
        String email = jwtService.extractUsername(token);
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return buildAuthResponse(new UserPrincipal(user));
    }

    private AuthResponse buildAuthResponse(UserPrincipal principal) {
        return AuthResponse.builder()
                .userId(principal.getId())
                .fullName(principal.getFullName())
                .email(principal.getUsername())
                .role(principal.getRole())
                .accessToken(jwtService.generateAccessToken(principal))
                .refreshToken(jwtService.generateRefreshToken(principal))
                .build();
    }
}
