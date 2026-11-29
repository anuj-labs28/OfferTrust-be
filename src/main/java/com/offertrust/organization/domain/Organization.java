package com.offertrust.organization.domain;

import com.offertrust.core.domain.BaseEntity;
import com.offertrust.iam.domain.User;
import com.offertrust.organization.enums.OrganizationStatus;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "organizations", indexes = {
        @Index(name = "idx_org_domain", columnList = "domain", unique = true),
        @Index(name = "idx_org_reg", columnList = "registrationNumber", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Organization extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, unique = true, length = 120)
    private String domain;

    @Column(nullable = false, unique = true, length = 80)
    private String registrationNumber;

    @Column(length = 120)
    private String industry;

    @Column(length = 255)
    private String website;

    @Column(length = 32)
    private String companyPan;

    @Column(length = 32)
    private String gstNumber;

    @Column(length = 500)
    private String registeredAddress;

    @Column(length = 500)
    private String verificationRemarks;

    @Column(length = 500)
    private String rejectionReason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @Builder.Default
    private OrganizationStatus status = OrganizationStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by_id")
    private User verifiedBy;
}
