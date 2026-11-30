package com.offertrust.offer.domain;

import com.offertrust.core.domain.BaseEntity;
import com.offertrust.iam.domain.User;
import com.offertrust.offer.enums.OfferStatus;
import com.offertrust.offer.enums.VerificationStatus;
import com.offertrust.organization.domain.Organization;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "offers", indexes = {
        @Index(name = "idx_offer_code", columnList = "offerCode", unique = true),
        @Index(name = "idx_offer_doc_hash", columnList = "documentHash"),
        @Index(name = "idx_offer_candidate", columnList = "candidate_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Offer extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String offerCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private User candidate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "issued_by_hr_id")
    private User issuedByHr;

    @Column(nullable = false, length = 140)
    private String roleTitle;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal ctcAmount;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal fixedComponent;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal variableComponent;

    @Column(length = 10, nullable = false)
    @Builder.Default
    private String currency = "INR";

    @Column(length = 120)
    private String workLocation;

    private LocalDate joiningDate;
    private LocalDate expiryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @Builder.Default
    private OfferStatus offerStatus = OfferStatus.OFFERED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @Builder.Default
    private VerificationStatus verificationStatus = VerificationStatus.PENDING_VERIFICATION;

    @Column(length = 512)
    private String documentPath;

    @Column(length = 128)
    private String documentHash;

    @Column(nullable = false)
    @Builder.Default
    private boolean candidateSubmitted = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean duplicateFlagged = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean suspiciousFlagged = false;

    @Column(nullable = false)
    @Builder.Default
    private int fraudRiskScore = 0;

    @Column(length = 1000)
    private String fraudRiskRemarks;

    @Column(length = 160)
    private String externalCompanyName;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String ocrExtractedText;

    @Column(length = 500)
    private String verificationRemarks;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by_id")
    private User verifiedBy;
}
