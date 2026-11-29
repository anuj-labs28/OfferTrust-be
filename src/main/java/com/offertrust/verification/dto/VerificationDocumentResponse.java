package com.offertrust.verification.dto;

import com.offertrust.iam.enums.Role;
import com.offertrust.verification.enums.DocumentStatus;
import com.offertrust.verification.enums.DocumentType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;

@Data
@Builder
public class VerificationDocumentResponse {
    private Long id;
    private Long ownerUserId;
    private String ownerName;
    private Role targetRole;
    private DocumentType documentType;
    private String documentDisplayName;
    private int versionNumber;
    private boolean currentVersion;
    private String fileName;
    private String contentType;
    private long fileSizeBytes;
    private String sha256Hash;
    private String ocrExtractedText;
    private String ocrExtractedFieldsJson;
    private boolean ocrMismatchFlag;
    private boolean duplicateFlag;
    private boolean suspiciousFlag;
    private String flagReason;
    private DocumentStatus status;
    private String remarks;
    private String rejectionReason;
    private Long reviewedById;
    private Role reviewedByRole;
    private Instant reviewedAt;
    private LocalDate expiresAt;
    private Instant createdAt;
}
