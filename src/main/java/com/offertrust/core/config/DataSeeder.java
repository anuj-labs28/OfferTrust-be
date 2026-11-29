package com.offertrust.core.config;

import com.offertrust.candidate.domain.CandidateProfile;
import com.offertrust.candidate.repository.CandidateProfileRepository;
import com.offertrust.iam.domain.User;
import com.offertrust.iam.enums.Role;
import com.offertrust.iam.repository.UserRepository;
import com.offertrust.offer.domain.Offer;
import com.offertrust.offer.enums.OfferStatus;
import com.offertrust.offer.enums.VerificationStatus;
import com.offertrust.offer.repository.OfferRepository;
import com.offertrust.organization.domain.HrProfile;
import com.offertrust.organization.domain.Organization;
import com.offertrust.organization.enums.OrganizationStatus;
import com.offertrust.organization.repository.HrProfileRepository;
import com.offertrust.organization.repository.OrganizationRepository;
import com.offertrust.verification.domain.PlacementCoordinatorProfile;
import com.offertrust.verification.enums.ApplicationStatus;
import com.offertrust.verification.enums.CandidateType;
import com.offertrust.verification.repository.PlacementCoordinatorProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final HrProfileRepository hrProfileRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final PlacementCoordinatorProfileRepository coordinatorProfileRepository;
    private final OfferRepository offerRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            ensureDemoProfiles();
            return;
        }

        User admin = userRepository.save(User.builder()
                .fullName("Platform Admin")
                .email("admin@offertrust.io")
                .passwordHash(passwordEncoder.encode("Admin@123"))
                .role(Role.PLATFORM_ADMIN)
                .build());

        User coordinator = userRepository.save(User.builder()
                .fullName("Campus Placement Coordinator")
                .email("coordinator@offertrust.io")
                .passwordHash(passwordEncoder.encode("Coord@123"))
                .role(Role.PLACEMENT_COORDINATOR)
                .build());

        coordinatorProfileRepository.save(PlacementCoordinatorProfile.builder()
                .user(coordinator)
                .collegeName("NIT Surat")
                .officialCollegeEmail("coordinator@offertrust.io")
                .employeeId("TPO-2026-01")
                .applicationStatus(ApplicationStatus.APPROVED)
                .reviewedBy(admin)
                .verificationRemarks("Seeded approved Placement Coordinator")
                .build());

        Organization acme = organizationRepository.save(Organization.builder()
                .name("Acme Tech Solutions")
                .domain("acmetech.com")
                .registrationNumber("CIN-ACME-2026")
                .companyPan("AAACA1234A")
                .gstNumber("29AAACA1234A1Z5")
                .registeredAddress("Bengaluru, Karnataka")
                .industry("Software & Cloud")
                .website("https://acmetech.com")
                .status(OrganizationStatus.VERIFIED)
                .verifiedBy(admin)
                .build());

        User hrUser = userRepository.save(User.builder()
                .fullName("Priya Sharma (HR)")
                .email("hr@acmetech.com")
                .passwordHash(passwordEncoder.encode("HrPass@123"))
                .role(Role.HR)
                .build());

        hrProfileRepository.save(HrProfile.builder()
                .user(hrUser)
                .organization(acme)
                .designation("Senior Talent Acquisition Lead")
                .workEmail("hr@acmetech.com")
                .verifiedHr(true)
                .applicationStatus(ApplicationStatus.APPROVED)
                .companyAuthorized(true)
                .canSearchCandidates(true)
                .canUploadOfferLetters(true)
                .build());

        User candidate = userRepository.save(User.builder()
                .fullName("Aarav Patel")
                .email("candidate@offertrust.io")
                .passwordHash(passwordEncoder.encode("Cand@123"))
                .role(Role.CANDIDATE)
                .build());

        candidateProfileRepository.save(CandidateProfile.builder()
                .user(candidate)
                .university("NIT Surat")
                .degree("B.Tech Computer Science")
                .graduationYear(2026)
                .candidateType(CandidateType.FRESHER)
                .applicationStatus(ApplicationStatus.APPROVED)
                .allowHrOfferCountCheck(true)
                .allowCompensationSharingDefault(false)
                .build());

        offerRepository.save(Offer.builder()
                .offerCode("OT-2026-DEMO0001")
                .candidate(candidate)
                .organization(acme)
                .issuedByHr(hrUser)
                .roleTitle("Software Development Engineer I")
                .ctcAmount(new BigDecimal("1800000.00"))
                .fixedComponent(new BigDecimal("1500000.00"))
                .variableComponent(new BigDecimal("300000.00"))
                .currency("INR")
                .workLocation("Bengaluru")
                .joiningDate(LocalDate.of(2026, 7, 1))
                .expiryDate(LocalDate.of(2026, 12, 31))
                .offerStatus(OfferStatus.OFFERED)
                .verificationStatus(VerificationStatus.VERIFIED)
                .verifiedBy(hrUser)
                .verificationRemarks("Seeded verified official offer")
                .build());
    }

    private void ensureDemoProfiles() {
        User admin = userRepository.findByEmailIgnoreCase("admin@offertrust.io").orElse(null);
        userRepository.findByEmailIgnoreCase("coordinator@offertrust.io").ifPresent(coord -> {
            if (coordinatorProfileRepository.findByUserId(coord.getId()).isEmpty()) {
                coordinatorProfileRepository.save(PlacementCoordinatorProfile.builder()
                        .user(coord)
                        .collegeName("NIT Surat")
                        .officialCollegeEmail("coordinator@offertrust.io")
                        .employeeId("TPO-2026-01")
                        .applicationStatus(ApplicationStatus.APPROVED)
                        .reviewedBy(admin)
                        .verificationRemarks("Seeded approved Placement Coordinator")
                        .build());
            }
        });

        userRepository.findByEmailIgnoreCase("hr@acmetech.com").ifPresent(hr -> {
            hrProfileRepository.findByUserId(hr.getId()).ifPresent(profile -> {
                if (!profile.isCompanyAuthorized() || profile.getApplicationStatus() != ApplicationStatus.APPROVED) {
                    profile.setVerifiedHr(true);
                    profile.setApplicationStatus(ApplicationStatus.APPROVED);
                    profile.setCompanyAuthorized(true);
                    profile.setCanSearchCandidates(true);
                    profile.setCanUploadOfferLetters(true);
                    hrProfileRepository.save(profile);
                }
            });
        });
    }
}
