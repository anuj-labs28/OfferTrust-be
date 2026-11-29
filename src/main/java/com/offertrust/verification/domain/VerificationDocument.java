package com.offertrust.verification.domain;

import com.offertrust.core.domain.BaseEntity;
import com.offertrust.iam.domain.User;
import com.offertrust.iam.enums.Role;
import com.offertrust.verification.enums.DocumentStatus;
import com.offertrust.verification.enums.DocumentType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "verification_documents", indexes = {
        @Index(name = "idx_ver_doc_owner", columnList = "owner_user_id, document_type"),
        @Index(name = "idx_ver_doc_hash", columnList = "sha256_hash")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VerificationDocument extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_user_id", nullable = false)
    private User ownerUser;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Role targetRole;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 64)
    private DocumentType documentType;

    @Column(nullable = false)
    @Builder.Default
    private int versionNumber = 1;

    @Column(nullable = false)
    @Builder.Default
    private boolean currentVersion = true;

    @Column(nullable = false, length = 255)
    private String fileName;

    @Column(nullable = false, length = 512)
    private String filePath;

    @Column(length = 100)
    private String contentType;

    private long fileSizeBytes;

    @Column(name = "sha256_hash", nullable = false, length = 128)
    private String sha256Hash;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String ocrExtractedText;

    @Column(length = 2000)
    private String ocrExtractedFieldsJson;

    @Column(nullable = false)
    @Builder.Default
    private boolean ocrMismatchFlag = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean duplicateFlag = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean suspiciousFlag = false;

    @Column(length = 500)
    private String flagReason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @Builder.Default
    private DocumentStatus status = DocumentStatus.UPLOADED;

    @Column(length = 500)
    private String remarks;

    @Column(length = 500)
    private String rejectionReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_id")
    private User reviewedBy;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private Role reviewedByRole;

    private Instant reviewedAt;

    private LocalDate expiresAt;
}
