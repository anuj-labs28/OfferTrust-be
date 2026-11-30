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
import com.offertrust.iam.dto.UpdateMyProfileRequest;
import com.offertrust.iam.dto.UserProfileResponse;
import com.offertrust.iam.enums.Role;
import com.offertrust.iam.repository.UserRepository;
import com.offertrust.iam.service.AuthService;
import com.offertrust.organization.domain.HrProfile;
import com.offertrust.organization.domain.Organization;
import com.offertrust.organization.enums.OrganizationStatus;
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
            Organization org;
            boolean isCompanyAdmin = request.getRole() == Role.COMPANY_ADMIN;
            if (request.getOrganizationId() != null) {
                org = organizationRepository.findById(request.getOrganizationId())
                        .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
            } else if (isCompanyAdmin) {
                String companyName = request.getCompanyName() != null ? request.getCompanyName().trim() : "";
                String rawDomain = request.getCompanyDomain() != null ? request.getCompanyDomain().trim().toLowerCase() : "";
                String companyDomain = rawDomain
                        .replaceFirst("^https?://", "")
                        .replaceFirst("^www\\.", "")
                        .replaceAll("/.*$", "");
                String regNumber = request.getRegistrationNumber() != null ? request.getRegistrationNumber().trim().toUpperCase() : "";
                if (companyName.isEmpty() || companyDomain.isEmpty() || regNumber.isEmpty()) {
                    throw new BadRequestException("Company name, official domain, and registration number are required to register a new company");
                }
                if (!companyDomain.matches("^[a-z0-9.-]+\\.[a-z]{2,}$")) {
                    throw new BadRequestException("Please enter a valid company domain (e.g. acmetech.com)");
                }
                if (organizationRepository.existsByDomainIgnoreCase(companyDomain)) {
                    throw new DuplicateResourceException("An organization with this domain is already registered");
                }
                if (organizationRepository.existsByRegistrationNumberIgnoreCase(regNumber)) {
                    throw new DuplicateResourceException("An organization with this registration number is already registered");
                }
                org = organizationRepository.save(Organization.builder()
                        .name(companyName)
                        .domain(companyDomain)
                        .registrationNumber(regNumber)
                        .industry(request.getIndustry() != null && !request.getIndustry().isBlank() ? request.getIndustry().trim() : null)
                        .website(request.getWebsite() != null && !request.getWebsite().isBlank() ? request.getWebsite().trim() : null)
                        .companyPan(request.getCompanyPan() != null && !request.getCompanyPan().isBlank() ? request.getCompanyPan().trim().toUpperCase() : null)
                        .gstNumber(request.getGstNumber() != null && !request.getGstNumber().isBlank() ? request.getGstNumber().trim().toUpperCase() : null)
                        .registeredAddress(request.getRegisteredAddress() != null && !request.getRegisteredAddress().isBlank() ? request.getRegisteredAddress().trim() : null)
                        .status(OrganizationStatus.PENDING)
                        .build());
            } else {
                throw new BadRequestException("Organization ID is required for HR registration");
            }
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

        if (user.getRole() == Role.HR || user.getRole() == Role.COMPANY_ADMIN) {
            hrProfileRepository.findByUserId(user.getId()).ifPresent(profile -> {
                if (profile.getOrganization() != null
                        && profile.getOrganization().getStatus() == OrganizationStatus.BLACKLISTED) {
                    throw new ForbiddenException("Organization is blacklisted. Access is suspended.");
                }
            });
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

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return buildUserProfileResponse(user);
    }

    @Override
    @Transactional
    public UserProfileResponse updateMyProfile(Long userId, UpdateMyProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setFullName(request.getFullName().trim());
        user = userRepository.save(user);

        if (user.getRole() == Role.HR || user.getRole() == Role.COMPANY_ADMIN) {
            HrProfile hrProfile = hrProfileRepository.findByUserId(userId).orElse(null);
            if (hrProfile != null) {
                if (request.getDesignation() != null) {
                    hrProfile.setDesignation(trimToNull(request.getDesignation()));
                }
                if (request.getWorkEmail() != null) {
                    String workEmail = trimToNull(request.getWorkEmail());
                    if (workEmail != null) {
                        hrProfile.setWorkEmail(workEmail.toLowerCase());
                    }
                }
                hrProfileRepository.save(hrProfile);

                if (user.getRole() == Role.COMPANY_ADMIN && hrProfile.getOrganization() != null) {
                    Organization org = hrProfile.getOrganization();
                    if (request.getIndustry() != null) org.setIndustry(trimToNull(request.getIndustry()));
                    if (request.getWebsite() != null) org.setWebsite(trimToNull(request.getWebsite()));
                    if (request.getCompanyPan() != null) {
                        String pan = trimToNull(request.getCompanyPan());
                        org.setCompanyPan(pan != null ? pan.toUpperCase() : null);
                    }
                    if (request.getGstNumber() != null) {
                        String gst = trimToNull(request.getGstNumber());
                        org.setGstNumber(gst != null ? gst.toUpperCase() : null);
                    }
                    if (request.getRegisteredAddress() != null) {
                        org.setRegisteredAddress(trimToNull(request.getRegisteredAddress()));
                    }
                    organizationRepository.save(org);
                }
            }
        } else if (user.getRole() == Role.PLACEMENT_COORDINATOR) {
            PlacementCoordinatorProfile pc = coordinatorProfileRepository.findByUserId(userId).orElse(null);
            if (pc != null) {
                if (request.getContactNumber() != null) pc.setContactNumber(trimToNull(request.getContactNumber()));
                if (request.getPersonalEmail() != null) {
                    String pe = trimToNull(request.getPersonalEmail());
                    pc.setPersonalEmail(pe != null ? pe.toLowerCase() : null);
                }
                if (request.getCollegeName() != null) pc.setCollegeName(trimToNull(request.getCollegeName()));
                if (request.getOfficialCollegeEmail() != null) {
                    String oce = trimToNull(request.getOfficialCollegeEmail());
                    pc.setOfficialCollegeEmail(oce != null ? oce.toLowerCase() : null);
                }
                if (request.getEmployeeId() != null) pc.setEmployeeId(trimToNull(request.getEmployeeId()));
                coordinatorProfileRepository.save(pc);
            }
        }

        return buildUserProfileResponse(user);
    }

    private UserProfileResponse buildUserProfileResponse(User user) {
        UserProfileResponse.UserProfileResponseBuilder builder = UserProfileResponse.builder()
                .userId(user.getId())
                .publicUuid(user.getPublicUuid())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .active(user.isActive())
                .blacklisted(user.isBlacklisted());

        if (user.getRole() == Role.HR || user.getRole() == Role.COMPANY_ADMIN) {
            hrProfileRepository.findByUserId(user.getId()).ifPresent(hr -> {
                builder.designation(hr.getDesignation())
                        .workEmail(hr.getWorkEmail())
                        .applicationStatus(hr.getApplicationStatus().name())
                        .companyAuthorized(hr.isCompanyAuthorized())
                        .canSearchCandidates(hr.isCanSearchCandidates())
                        .canUploadOfferLetters(hr.isCanUploadOfferLetters());
                Organization org = hr.getOrganization();
                if (org != null) {
                    builder.organizationId(org.getId())
                            .organizationName(org.getName())
                            .organizationDomain(org.getDomain())
                            .organizationRegistrationNumber(org.getRegistrationNumber())
                            .organizationStatus(org.getStatus().name())
                            .industry(org.getIndustry())
                            .website(org.getWebsite())
                            .companyPan(org.getCompanyPan())
                            .gstNumber(org.getGstNumber())
                            .registeredAddress(org.getRegisteredAddress());
                }
            });
        } else if (user.getRole() == Role.PLACEMENT_COORDINATOR) {
            coordinatorProfileRepository.findByUserId(user.getId()).ifPresent(pc ->
                    builder.contactNumber(pc.getContactNumber())
                            .personalEmail(pc.getPersonalEmail())
                            .collegeName(pc.getCollegeName())
                            .officialCollegeEmail(pc.getOfficialCollegeEmail())
                            .employeeId(pc.getEmployeeId())
                            .coordinatorApplicationStatus(pc.getApplicationStatus().name())
            );
        }

        return builder.build();
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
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
