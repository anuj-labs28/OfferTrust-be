package com.offertrust.candidate.domain;

import com.offertrust.core.domain.BaseEntity;
import com.offertrust.iam.domain.User;
import com.offertrust.verification.enums.ApplicationStatus;
import com.offertrust.verification.enums.CandidateType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "candidate_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CandidateProfile extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(length = 20)
    private String phone;

    @Column(length = 160)
    private String university;

    @Column(length = 120)
    private String degree;

    private Integer graduationYear;

    @Column(length = 64)
    private String nationalIdHash;

    @Column(nullable = false)
    @Builder.Default
    private boolean allowHrOfferCountCheck = true;

    @Column(nullable = false)
    @Builder.Default
    private boolean allowCompensationSharingDefault = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    @Builder.Default
    private CandidateType candidateType = CandidateType.FRESHER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @Builder.Default
    private ApplicationStatus applicationStatus = ApplicationStatus.PENDING;

    @Column(length = 500)
    private String verificationRemarks;

    @Column(length = 500)
    private String rejectionReason;
}
