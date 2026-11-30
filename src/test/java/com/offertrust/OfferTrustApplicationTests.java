package com.offertrust;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.offertrust.candidate.dto.ConsentRequest;
import com.offertrust.fraud.dto.AppealRequest;
import com.offertrust.fraud.dto.FraudReportRequest;
import com.offertrust.fraud.dto.ReviewAppealRequest;
import com.offertrust.fraud.dto.ReviewFraudReportRequest;
import com.offertrust.fraud.enums.AppealStatus;
import com.offertrust.fraud.enums.BlacklistTargetType;
import com.offertrust.fraud.enums.FraudReportStatus;
import com.offertrust.iam.domain.User;
import com.offertrust.iam.dto.LoginRequest;
import com.offertrust.iam.dto.RegisterRequest;
import com.offertrust.iam.enums.Role;
import com.offertrust.iam.repository.UserRepository;
import com.offertrust.offer.dto.IssueOfferRequest;
import com.offertrust.offer.dto.UploadOfferRequest;
import com.offertrust.organization.domain.HrProfile;
import com.offertrust.organization.domain.Organization;
import com.offertrust.organization.enums.OrganizationStatus;
import com.offertrust.organization.repository.HrProfileRepository;
import com.offertrust.organization.repository.OrganizationRepository;
import com.offertrust.verification.dto.ApplicationReviewRequest;
import com.offertrust.verification.dto.DocumentReviewRequest;
import com.offertrust.verification.dto.HrAuthorizationRequest;
import com.offertrust.verification.enums.ApplicationStatus;
import com.offertrust.verification.enums.DocumentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OfferTrustApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private HrProfileRepository hrProfileRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void contextLoadsAndSwaggerDocsAreAccessible() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("OfferTrust API"));
    }

    @Test
    void candidateRegistrationLoginAndRbacEnforcement() throws Exception {
        RegisterRequest register = new RegisterRequest();
        register.setFullName("Test Candidate");
        register.setEmail("test.candidate@example.com");
        register.setPassword("Password@123");
        register.setRole(Role.CANDIDATE);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("X-RateLimit-Remaining"))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

        String token = loginAndGetToken("test.candidate@example.com", "Password@123");

        mockMvc.perform(get("/api/v1/candidates/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("test.candidate@example.com"));

        mockMvc.perform(get("/api/v1/dashboard/admin")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void fullMultiTierDocumentVerificationWorkflowAndStrictRbac() throws Exception {
        // Seed a Super Admin for test profile
        if (userRepository.findByEmailIgnoreCase("superadmin@test.io").isEmpty()) {
            userRepository.save(User.builder()
                    .fullName("Super Admin")
                    .email("superadmin@test.io")
                    .passwordHash(passwordEncoder.encode("Admin@123"))
                    .role(Role.PLATFORM_ADMIN)
                    .build());
        }
        String superAdminToken = loginAndGetToken("superadmin@test.io", "Admin@123");

        // Create Organization for Company Admin & HR
        Organization org = organizationRepository.save(Organization.builder()
                .name("TestCorp India")
                .domain("testcorp.in")
                .registrationNumber("CIN-TEST-999")
                .status(OrganizationStatus.PENDING)
                .build());

        // 1. Register Placement Coordinator (starts PENDING)
        RegisterRequest pcReg = new RegisterRequest();
        pcReg.setFullName("Dr. Meera Nair");
        pcReg.setEmail("pc@college.edu");
        pcReg.setPassword("Coord@123");
        pcReg.setRole(Role.PLACEMENT_COORDINATOR);
        pcReg.setCollegeName("Test Institute of Technology");
        pcReg.setEmployeeId("TPO-101");
        String pcToken = registerAndGetToken(pcReg);
        Long pcUserId = userRepository.findByEmailIgnoreCase("pc@college.edu").orElseThrow().getId();

        // Pending Placement Coordinator CANNOT access coordinator verification APIs
        mockMvc.perform(get("/api/v1/verification/coordinator/company-hr")
                        .header("Authorization", "Bearer " + pcToken))
                .andExpect(status().isForbidden());

        // Placement Coordinator uploads Government ID document
        MockMultipartFile samplePng = new MockMultipartFile(
                "file", "gov-id.png", "image/png", new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A});
        MvcResult pcDocRes = mockMvc.perform(multipart("/api/v1/verification/documents")
                        .file(samplePng)
                        .param("documentType", "PC_GOVERNMENT_ID")
                        .header("Authorization", "Bearer " + pcToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING_REVIEW"))
                .andReturn();
        Long pcDocId = objectMapper.readTree(pcDocRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Self-approval MUST fail
        ApplicationReviewRequest approveReq = new ApplicationReviewRequest();
        approveReq.setStatus(ApplicationStatus.APPROVED);
        approveReq.setRemarks("Approved after check");

        mockMvc.perform(patch("/api/v1/verification/admin/coordinators/" + pcUserId + "/review")
                        .header("Authorization", "Bearer " + pcToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveReq)))
                .andExpect(status().isForbidden());

        // Super Admin verifies PC document and approves Placement Coordinator
        DocumentReviewRequest verifyDocReq = new DocumentReviewRequest();
        verifyDocReq.setStatus(DocumentStatus.VERIFIED);
        verifyDocReq.setRemarks("ID verified");
        mockMvc.perform(patch("/api/v1/verification/admin/coordinators/documents/" + pcDocId + "/review")
                        .header("Authorization", "Bearer " + superAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyDocReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VERIFIED"));

        mockMvc.perform(patch("/api/v1/verification/admin/coordinators/" + pcUserId + "/review")
                        .header("Authorization", "Bearer " + superAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applicationStatus").value("APPROVED"));

        // 2. Register Company Admin & HR, then approved Placement Coordinator verifies both
        RegisterRequest caReg = new RegisterRequest();
        caReg.setFullName("Rohan Mehta");
        caReg.setEmail("ca@testcorp.in");
        caReg.setPassword("CompAdmin@123");
        caReg.setRole(Role.COMPANY_ADMIN);
        caReg.setOrganizationId(org.getId());
        String caToken = registerAndGetToken(caReg);
        Long caUserId = userRepository.findByEmailIgnoreCase("ca@testcorp.in").orElseThrow().getId();

        RegisterRequest hrReg = new RegisterRequest();
        hrReg.setFullName("Sneha Verma");
        hrReg.setEmail("hr@testcorp.in");
        hrReg.setPassword("HrPass@123");
        hrReg.setRole(Role.HR);
        hrReg.setOrganizationId(org.getId());
        String hrToken = registerAndGetToken(hrReg);
        Long hrUserId = userRepository.findByEmailIgnoreCase("hr@testcorp.in").orElseThrow().getId();

        // Approved PC approves Company Admin first
        mockMvc.perform(patch("/api/v1/verification/coordinator/users/" + caUserId + "/review")
                        .header("Authorization", "Bearer " + pcToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.organizationStatus").value("VERIFIED"));

        // PC cannot approve HR before Company Admin authorizes them
        mockMvc.perform(patch("/api/v1/verification/coordinator/users/" + hrUserId + "/review")
                        .header("Authorization", "Bearer " + pcToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveReq)))
                .andExpect(status().isForbidden());

        // 3. Step 1: Company Admin authorizes HR first
        HrAuthorizationRequest authReq = new HrAuthorizationRequest();
        authReq.setCompanyAuthorized(true);
        authReq.setCanSearchCandidates(true);
        authReq.setCanUploadOfferLetters(true);
        authReq.setRemarks("Verified employee ID and joining letter");

        mockMvc.perform(patch("/api/v1/verification/company-admin/hrs/" + hrUserId + "/authorize")
                        .header("Authorization", "Bearer " + caToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(authReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.companyAuthorized").value(true));

        // HR still cannot access candidate verification before Placement Coordinator secondary approval
        mockMvc.perform(get("/api/v1/verification/hr/candidates")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isForbidden());

        // Step 2: Approved PC grants secondary approval to HR
        mockMvc.perform(patch("/api/v1/verification/coordinator/users/" + hrUserId + "/review")
                        .header("Authorization", "Bearer " + pcToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applicationStatus").value("APPROVED"));

        // 4. Register Fresher Candidate, check checklist has NO experience doc, upload & HR verifies
        RegisterRequest candReg = new RegisterRequest();
        candReg.setFullName("Kabir Singh");
        candReg.setEmail("kabir@student.edu");
        candReg.setPassword("Cand@123");
        candReg.setRole(Role.CANDIDATE);
        String candToken = registerAndGetToken(candReg);
        Long candUserId = userRepository.findByEmailIgnoreCase("kabir@student.edu").orElseThrow().getId();

        mockMvc.perform(get("/api/v1/verification/checklist")
                        .header("Authorization", "Bearer " + candToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.documentType=='CAND_EXPERIENCE_LETTER')]").isEmpty());

        mockMvc.perform(multipart("/api/v1/verification/documents")
                        .file(samplePng)
                        .param("documentType", "CAND_GOVERNMENT_ID")
                        .header("Authorization", "Bearer " + candToken))
                .andExpect(status().isCreated());

        // Authorized HR reviews & approves Candidate
        mockMvc.perform(patch("/api/v1/verification/hr/candidates/" + candUserId + "/review")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applicationStatus").value("APPROVED"));

        // Audit history recorded
        mockMvc.perform(get("/api/v1/verification/users/" + candUserId + "/audit-history")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isNotEmpty());
    }

    @Test
    void offerIssuanceDuplicateDetectionConsentAndFraudBlacklistAppealFlow() throws Exception {
        User admin = userRepository.findByEmailIgnoreCase("offeradmin@test.io").orElseGet(() ->
                userRepository.save(User.builder()
                        .fullName("Offer Super Admin")
                        .email("offeradmin@test.io")
                        .passwordHash(passwordEncoder.encode("Admin@123"))
                        .role(Role.PLATFORM_ADMIN)
                        .build()));
        String adminToken = loginAndGetToken(admin.getEmail(), "Admin@123");

        Organization orgA = organizationRepository.save(Organization.builder()
                .name("Alpha Systems")
                .domain("alphasystems.io")
                .registrationNumber("CIN-ALPHA-101")
                .status(OrganizationStatus.VERIFIED)
                .verifiedBy(admin)
                .build());

        Organization orgB = organizationRepository.save(Organization.builder()
                .name("Beta Corp")
                .domain("betacorp.io")
                .registrationNumber("CIN-BETA-202")
                .status(OrganizationStatus.VERIFIED)
                .verifiedBy(admin)
                .build());

        User hrA = userRepository.save(User.builder()
                .fullName("HR Alpha")
                .email("hr@alphasystems.io")
                .passwordHash(passwordEncoder.encode("HrPass@123"))
                .role(Role.HR)
                .build());
        hrProfileRepository.save(HrProfile.builder()
                .user(hrA)
                .organization(orgA)
                .verifiedHr(true)
                .applicationStatus(ApplicationStatus.APPROVED)
                .companyAuthorized(true)
                .canSearchCandidates(true)
                .canUploadOfferLetters(true)
                .build());
        String hrAToken = loginAndGetToken("hr@alphasystems.io", "HrPass@123");

        User companyAdminB = userRepository.save(User.builder()
                .fullName("Admin Beta")
                .email("ca@betacorp.io")
                .passwordHash(passwordEncoder.encode("CompAdmin@123"))
                .role(Role.COMPANY_ADMIN)
                .build());
        hrProfileRepository.save(HrProfile.builder()
                .user(companyAdminB)
                .organization(orgB)
                .verifiedHr(true)
                .applicationStatus(ApplicationStatus.APPROVED)
                .companyAuthorized(true)
                .canSearchCandidates(true)
                .canUploadOfferLetters(true)
                .build());
        String caBToken = loginAndGetToken("ca@betacorp.io", "CompAdmin@123");

        // Cross-company IDOR check: Company Admin B cannot verify HR Alpha
        mockMvc.perform(patch("/api/v1/organizations/hr/" + hrA.getId() + "/verify")
                        .header("Authorization", "Bearer " + caBToken))
                .andExpect(status().isForbidden());

        // Register Candidate
        RegisterRequest candReg = new RegisterRequest();
        candReg.setFullName("Ananya Rao");
        candReg.setEmail("ananya@student.io");
        candReg.setPassword("Cand@123");
        candReg.setRole(Role.CANDIDATE);
        String candToken = registerAndGetToken(candReg);
        Long candId = userRepository.findByEmailIgnoreCase("ananya@student.io").orElseThrow().getId();

        // HR Alpha issues official offer
        IssueOfferRequest issueReq = new IssueOfferRequest();
        issueReq.setCandidateEmail("ananya@student.io");
        issueReq.setRoleTitle("Backend Engineer");
        issueReq.setCtcAmount(new BigDecimal("1500000"));
        issueReq.setFixedComponent(new BigDecimal("1300000"));
        issueReq.setVariableComponent(new BigDecimal("200000"));

        MockMultipartFile offerPart = new MockMultipartFile(
                "offer", "", "application/json",
                objectMapper.writeValueAsString(issueReq).getBytes(StandardCharsets.UTF_8));

        MvcResult issueRes = mockMvc.perform(multipart("/api/v1/offers/issue")
                        .file(offerPart)
                        .header("Authorization", "Bearer " + hrAToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.verificationStatus").value("VERIFIED"))
                .andReturn();
        JsonNode issuedNode = objectMapper.readTree(issueRes.getResponse().getContentAsString()).path("data");
        String offerCode = issuedNode.path("offerCode").asText();
        Long offerId = issuedNode.path("id").asLong();

        // Public verification by code
        mockMvc.perform(get("/api/v1/offers/verify-code/" + offerCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleTitle").value("Backend Engineer"));

        // Candidate uploads duplicate offer for same org/role -> flagged duplicate
        UploadOfferRequest dupUpload = new UploadOfferRequest();
        dupUpload.setOrganizationId(orgA.getId());
        dupUpload.setRoleTitle("Backend Engineer");
        dupUpload.setCtcAmount(new BigDecimal("1500000"));
        dupUpload.setFixedComponent(new BigDecimal("1300000"));
        dupUpload.setVariableComponent(new BigDecimal("200000"));

        MockMultipartFile dupOfferPart = new MockMultipartFile(
                "offer", "", "application/json",
                objectMapper.writeValueAsString(dupUpload).getBytes(StandardCharsets.UTF_8));
        MockMultipartFile dupDoc = new MockMultipartFile(
                "document", "fake-offer.png", "image/png", new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47});

        mockMvc.perform(multipart("/api/v1/offers/upload")
                        .file(dupOfferPart)
                        .file(dupDoc)
                        .header("Authorization", "Bearer " + candToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.duplicateFlagged").value(true))
                .andExpect(jsonPath("$.data.suspiciousFlagged").value(true));

        // Consent-based HR check: without compensation consent, authorizedOffers is empty
        mockMvc.perform(get("/api/v1/offers/hr/check-candidate")
                        .param("candidateEmail", "ananya@student.io")
                        .header("Authorization", "Bearer " + caBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.holdsVerifiedOffer").value(true))
                .andExpect(jsonPath("$.data.compensationShared").value(false))
                .andExpect(jsonPath("$.data.authorizedOffers").isEmpty());

        // Candidate grants compensation consent to Org B
        ConsentRequest consentReq = new ConsentRequest();
        consentReq.setOrganizationId(orgB.getId());
        consentReq.setCanViewOfferCount(true);
        consentReq.setCanViewCompensation(true);
        mockMvc.perform(post("/api/v1/candidates/me/consents")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk());

        // Now Org B sees verified compensation
        mockMvc.perform(get("/api/v1/offers/hr/check-candidate")
                        .param("candidateEmail", "ananya@student.io")
                        .header("Authorization", "Bearer " + caBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.compensationShared").value(true))
                .andExpect(jsonPath("$.data.authorizedOffers[0].ctcAmount").value(1500000));

        // Fraud report -> substantiate & blacklist -> token blocked -> appeal approved -> reactivated
        FraudReportRequest fraudReq = new FraudReportRequest();
        fraudReq.setOfferId(offerId);
        fraudReq.setTargetType(BlacklistTargetType.CANDIDATE);
        fraudReq.setTargetEntityId(candId);
        fraudReq.setReason("Submitted forged duplicate offer");
        fraudReq.setEvidenceDetails("SHA-256 hash & role mismatch evidence");

        MvcResult fraudRes = mockMvc.perform(post("/api/v1/fraud/reports")
                        .header("Authorization", "Bearer " + hrAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fraudReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long reportId = objectMapper.readTree(fraudRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        ReviewFraudReportRequest reviewFraud = new ReviewFraudReportRequest();
        reviewFraud.setStatus(FraudReportStatus.SUBSTANTIATED);
        reviewFraud.setBlacklistTarget(true);
        reviewFraud.setResolutionNotes("Confirmed forged submission");

        mockMvc.perform(patch("/api/v1/fraud/reports/" + reportId + "/review")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reviewFraud)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUBSTANTIATED"));

        // Blacklisted candidate's API access is blocked
        mockMvc.perform(get("/api/v1/offers/my-offers")
                        .header("Authorization", "Bearer " + candToken))
                .andExpect(status().isUnauthorized());

        // Public transparency dashboard remains accessible
        mockMvc.perform(get("/api/v1/dashboard/transparency/public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalVerifiedOffers").isNumber());

        // Fetch active blacklist entry ID, submit appeal as HR/Admin or check appeal approval
        MvcResult blRes = mockMvc.perform(get("/api/v1/fraud/blacklist")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        Long blacklistId = objectMapper.readTree(blRes.getResponse().getContentAsString())
                .path("data").get(0).path("id").asLong();

        AppealRequest appealReq = new AppealRequest();
        appealReq.setBlacklistEntryId(blacklistId);
        appealReq.setExplanation("Clarification provided with original document");
        MvcResult appealRes = mockMvc.perform(post("/api/v1/fraud/appeals")
                        .header("Authorization", "Bearer " + hrAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(appealReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long appealId = objectMapper.readTree(appealRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        ReviewAppealRequest reviewAppeal = new ReviewAppealRequest();
        reviewAppeal.setStatus(AppealStatus.APPROVED);
        reviewAppeal.setDecisionNotes("Cleared after review");
        mockMvc.perform(patch("/api/v1/fraud/appeals/" + appealId + "/review")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reviewAppeal)))
                .andExpect(status().isOk());

        // Candidate is reactivated and can access APIs again
        mockMvc.perform(get("/api/v1/offers/my-offers")
                        .header("Authorization", "Bearer " + candToken))
                .andExpect(status().isOk());
    }

    @Test
    void hrCanOnlyAccessOwnOffersAndDocumentsNotOtherHrs() throws Exception {
        Organization org = organizationRepository.save(Organization.builder()
                .name("IsoCorp")
                .domain("isocorp.com")
                .registrationNumber("ISO-REG-1")
                .industry("Tech")
                .status(OrganizationStatus.VERIFIED)
                .build());

        User hr1 = userRepository.save(User.builder()
                .fullName("HR One")
                .email("hr1@isocorp.com")
                .passwordHash(passwordEncoder.encode("HrPass@123"))
                .role(Role.HR)
                .build());
        hrProfileRepository.save(HrProfile.builder()
                .user(hr1).organization(org).workEmail(hr1.getEmail())
                .verifiedHr(true).applicationStatus(ApplicationStatus.APPROVED)
                .companyAuthorized(true).canSearchCandidates(true).canUploadOfferLetters(true)
                .build());

        User hr2 = userRepository.save(User.builder()
                .fullName("HR Two")
                .email("hr2@isocorp.com")
                .passwordHash(passwordEncoder.encode("HrPass@123"))
                .role(Role.HR)
                .build());
        hrProfileRepository.save(HrProfile.builder()
                .user(hr2).organization(org).workEmail(hr2.getEmail())
                .verifiedHr(true).applicationStatus(ApplicationStatus.APPROVED)
                .companyAuthorized(true).canSearchCandidates(true).canUploadOfferLetters(true)
                .build());

        User cand = userRepository.save(User.builder()
                .fullName("Iso Candidate")
                .email("isocand@student.edu")
                .passwordHash(passwordEncoder.encode("Cand@123"))
                .role(Role.CANDIDATE)
                .build());
        candidateProfileRepository.save(CandidateProfile.builder().user(cand).build());

        String hr1Token = loginAndGetToken("hr1@isocorp.com", "HrPass@123");
        String hr2Token = loginAndGetToken("hr2@isocorp.com", "HrPass@123");

        IssueOfferRequest offerReq = new IssueOfferRequest();
        offerReq.setCandidateEmail("isocand@student.edu");
        offerReq.setRoleTitle("Backend Engineer");
        offerReq.setCtcAmount(new BigDecimal("1800000"));

        MockMultipartFile reqPart = new MockMultipartFile(
                "request", "", MediaType.APPLICATION_JSON_VALUE, objectMapper.writeValueAsBytes(offerReq));
        MvcResult issued = mockMvc.perform(multipart("/api/v1/offers/issue")
                        .file(reqPart)
                        .header("Authorization", "Bearer " + hr1Token))
                .andExpect(status().isCreated())
                .andReturn();
        Long hr1OfferId = objectMapper.readTree(issued.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // HR1 sees own offer; HR2 does NOT see HR1's offer
        mockMvc.perform(get("/api/v1/offers/organization")
                        .header("Authorization", "Bearer " + hr1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/api/v1/offers/organization")
                        .header("Authorization", "Bearer " + hr2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // HR2 cannot update HR1's offer status or view HR1's offer audit trail
        UpdateOfferStatusRequest statusReq = new UpdateOfferStatusRequest();
        statusReq.setOfferStatus(OfferStatus.WITHDRAWN);
        mockMvc.perform(patch("/api/v1/offers/" + hr1OfferId + "/status")
                        .header("Authorization", "Bearer " + hr2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusReq)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/offers/" + hr1OfferId + "/audit-trail")
                        .header("Authorization", "Bearer " + hr2Token))
                .andExpect(status().isForbidden());

        // HR2 cannot view HR1's verification audit history
        mockMvc.perform(get("/api/v1/verification/users/" + hr1.getId() + "/audit-history")
                        .header("Authorization", "Bearer " + hr2Token))
                .andExpect(status().isForbidden());
    }

    private String registerAndGetToken(RegisterRequest req) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        LoginRequest login = new LoginRequest();
        login.setEmail(email);
        login.setPassword(password);
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.path("data").path("accessToken").asText();
    }
}
