package com.offertrust.offer.domain;

import com.offertrust.core.domain.BaseEntity;
import com.offertrust.iam.domain.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "offer_audit_logs", indexes = {
        @Index(name = "idx_audit_offer", columnList = "offer_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfferAuditLog extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offer_id", nullable = false)
    private Offer offer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id", nullable = false)
    private User actor;

    @Column(nullable = false, length = 80)
    private String action;

    @Column(length = 500)
    private String details;
}
