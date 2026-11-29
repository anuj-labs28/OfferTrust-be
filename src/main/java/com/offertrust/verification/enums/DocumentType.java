package com.offertrust.verification.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DocumentType {
    // Placement Coordinator documents
    PC_GOVERNMENT_ID("Government ID Proof (Aadhaar / PAN)", true),
    PC_COLLEGE_ID_CARD("College / Institution ID Card", true),
    PC_APPOINTMENT_LETTER("Appointment Letter", true),
    PC_AUTHORIZATION_LETTER("Authorization Letter from College", true),
    PC_OFFICIAL_EMAIL_PROOF("Official College Email Verification Proof", true),
    PC_INSTITUTION_REGISTRATION_PROOF("Institution Registration / Recognition Proof", false),
    PC_PROFILE_PHOTO("Profile Photograph", false),

    // Company Admin documents
    CA_CERTIFICATE_OF_INCORPORATION("Certificate of Incorporation / Business Registration", true),
    CA_COMPANY_PAN("Company PAN", true),
    CA_GST_CERTIFICATE("GST Certificate", false),
    CA_GOVERNMENT_ID("Company Admin Government ID Proof (Aadhaar)", true),
    CA_COMPANY_AUTHORIZATION_LETTER("Company Authorization Letter", true),
    CA_OFFICIAL_EMAIL_PROOF("Official Company Email Verification Proof", true),
    CA_REGISTERED_OFFICE_ADDRESS_PROOF("Registered Office Address Proof", true),

    // HR documents
    HR_GOVERNMENT_ID("Government ID Proof", true),
    HR_EMPLOYEE_ID_CARD("Company Employee ID Card", true),
    HR_APPOINTMENT_JOINING_LETTER("Appointment / Joining Letter", true),
    HR_OFFICIAL_EMAIL_PROOF("Official Company Email Verification Proof", true),
    HR_PHOTOGRAPH("HR Photograph", true),
    HR_EMPLOYMENT_AUTHORIZATION_PROOF("Employment Confirmation / Authorization Proof", true),

    // Candidate shared & Fresher documents
    CAND_GOVERNMENT_ID("Government ID Proof", true),
    CAND_TENTH_MARKSHEET("10th Marksheet / Certificate", false),
    CAND_TWELFTH_MARKSHEET("12th Marksheet / Certificate", false),
    CAND_GRADUATION_MARKSHEET("Graduation Marksheet", true),
    CAND_GRADUATION_DEGREE("Graduation Degree Certificate", false),
    CAND_POST_GRADUATION_CERT("Post-Graduation Certificate", false),
    CAND_EDUCATIONAL_CERTIFICATES("Educational Certificates", true),
    CAND_RESUME_CV("Resume / CV", true),
    CAND_PHOTOGRAPH("Photograph", false),

    // Candidate Experienced-only documents
    CAND_EXPERIENCE_LETTER("Previous Company Experience Letter", true),
    CAND_RELIEVING_LETTER("Relieving Letter", false),
    CAND_PREVIOUS_OFFER_LETTER("Previous Company Offer Letter", false),
    CAND_PREVIOUS_EMPLOYMENT_DETAILS("Previous Employment Details", true),
    CAND_UAN_EPFO_HISTORY("UAN / EPFO Employment History (With Consent)", false);

    private final String displayName;
    private final boolean required;
}
