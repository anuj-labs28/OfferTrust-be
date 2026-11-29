package com.offertrust.organization.domain;

import com.offertrust.core.domain.BaseEntity;
import com.offertrust.iam.domain.User;
import com.offertrust.verification.enums.ApplicationStatus;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "hr_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HrProfile extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(length = 100)
    private String designation;

    @Column(length = 160)
    private String workEmail;

    @Column(nullable = false)
    @Builder.Default
    private boolean verifiedHr = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @Builder.Default
    private ApplicationStatus applicationStatus = ApplicationStatus.PENDING;

    @Column(nullable = false)
    @Builder.Default
    private boolean companyAuthorized = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean canSearchCandidates = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean canUploadOfferLetters = false;

    @Column(length = 500)
    private String authorizationRemarks;

    @Column(length = 500)
    private String rejectionReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "authorized_by_id")
    private User authorizedBy;
}
