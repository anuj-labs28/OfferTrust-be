package com.offertrust.fraud.domain;

import com.offertrust.core.domain.BaseEntity;
import com.offertrust.fraud.enums.BlacklistTargetType;
import com.offertrust.fraud.enums.FraudReportStatus;
import com.offertrust.iam.domain.User;
import com.offertrust.offer.domain.Offer;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "fraud_reports")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FraudReport extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reported_by_id", nullable = false)
    private User reportedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "offer_id")
    private Offer offer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private BlacklistTargetType targetType;

    @Column(nullable = false)
    private Long targetEntityId;

    @Column(nullable = false, length = 160)
    private String reason;

    @Column(nullable = false, length = 2000)
    private String evidenceDetails;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @Builder.Default
    private FraudReportStatus status = FraudReportStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_id")
    private User reviewedBy;

    @Column(length = 1000)
    private String resolutionNotes;
}
