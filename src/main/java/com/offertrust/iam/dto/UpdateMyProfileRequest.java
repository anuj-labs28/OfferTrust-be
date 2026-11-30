package com.offertrust.iam.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateMyProfileRequest {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
    private String fullName;

    // HR / Company Admin fields
    @Size(max = 100)
    private String designation;

    @Email(message = "Invalid work email format")
    @Size(max = 160)
    private String workEmail;

    // Company Admin editable organization fields
    @Size(max = 120)
    private String industry;

    @Size(max = 255)
    private String website;

    @Size(max = 32)
    private String companyPan;

    @Size(max = 32)
    private String gstNumber;

    @Size(max = 500)
    private String registeredAddress;

    // Placement Coordinator fields
    @Size(max = 20)
    private String contactNumber;

    @Email(message = "Invalid personal email format")
    @Size(max = 160)
    private String personalEmail;

    @Size(max = 160)
    private String collegeName;

    @Email(message = "Invalid official college email format")
    @Size(max = 160)
    private String officialCollegeEmail;

    @Size(max = 80)
    private String employeeId;
}
