package com.offertrust.verification.domain;

import com.offertrust.core.domain.BaseEntity;
import com.offertrust.iam.domain.User;
import com.offertrust.iam.enums.Role;
import com.offertrust.verification.enums.VerificationAction;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "verification_audit_logs", indexes = {
        @Index(name = "idx_ver_audit_target", columnList = "target_user_id"),
        @Index(name = "idx_ver_audit_doc", columnList = "document_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VerificationAuditLog extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "target_user_id", nullable = false)
    private User targetUser;

    @Column(name = "document_id")
    private Long documentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id", nullable = false)
    private User actor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Role actorRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 48)
    private VerificationAction action;

    @Column(length = 64)
    private String previousStatus;

    @Column(length = 64)
    private String newStatus;

    @Column(length = 500)
    private String remarks;

    @Column(length = 500)
    private String rejectionReason;
}
