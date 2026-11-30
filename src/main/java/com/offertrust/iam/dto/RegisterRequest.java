package com.offertrust.iam.dto;

import com.offertrust.iam.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 120)
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,100}$",
            message = "Password must include uppercase, lowercase, number, and special character"
    )
    private String password;

    @NotNull(message = "Role is required")
    private Role role;

    // Optional fields for HR / COMPANY_ADMIN registration
    private Long organizationId;
    private String designation;

    // New company onboarding fields for COMPANY_ADMIN registration (when organizationId is not provided)
    @Size(max = 160)
    private String companyName;
    @Size(max = 120)
    private String companyDomain;
    @Size(max = 80)
    private String registrationNumber;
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

    // Optional fields for PLACEMENT_COORDINATOR registration
    private String contactNumber;
    private String personalEmail;
    private String collegeName;
    private String officialCollegeEmail;
    private String employeeId;
}
