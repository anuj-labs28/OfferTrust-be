package com.offertrust.fraud.domain;

import com.offertrust.core.domain.BaseEntity;
import com.offertrust.fraud.enums.BlacklistTargetType;
import com.offertrust.iam.domain.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "blacklist_entries", indexes = {
        @Index(name = "idx_blacklist_target", columnList = "targetType, targetEntityId")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BlacklistEntry extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private BlacklistTargetType targetType;

    @Column(nullable = false)
    private Long targetEntityId;

    @Column(nullable = false, length = 160)
    private String targetLabel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fraud_report_id")
    private FraudReport fraudReport;

    @Column(nullable = false, length = 1000)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "blacklisted_by_id", nullable = false)
    private User blacklistedBy;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}
