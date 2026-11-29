package com.offertrust.dashboard.service.impl;

import com.offertrust.dashboard.dto.CompanyCompensationSummary;
import com.offertrust.dashboard.dto.PlacementDashboardResponse;
import com.offertrust.dashboard.dto.TransparencyStatsResponse;
import com.offertrust.dashboard.service.TransparencyDashboardService;
import com.offertrust.fraud.enums.FraudReportStatus;
import com.offertrust.fraud.repository.BlacklistEntryRepository;
import com.offertrust.fraud.repository.FraudReportRepository;
import com.offertrust.offer.domain.Offer;
import com.offertrust.offer.enums.OfferStatus;
import com.offertrust.offer.enums.VerificationStatus;
import com.offertrust.offer.repository.OfferRepository;
import com.offertrust.organization.enums.OrganizationStatus;
import com.offertrust.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransparencyDashboardServiceImpl implements TransparencyDashboardService {

    private final OfferRepository offerRepository;
    private final OrganizationRepository organizationRepository;
    private final FraudReportRepository fraudReportRepository;
    private final BlacklistEntryRepository blacklistEntryRepository;

    @Override
    @Transactional(readOnly = true)
    public TransparencyStatsResponse getPublicTransparencyStats() {
        List<Offer> verifiedOffers = offerRepository
                .findByVerificationStatusOrderByCreatedAtDesc(VerificationStatus.VERIFIED);

        Map<String, List<Offer>> grouped = verifiedOffers.stream()
                .collect(Collectors.groupingBy(
                        o -> o.getOrganization().getId() + "::" + o.getRoleTitle().toLowerCase() + "::" + o.getCurrency(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        List<CompanyCompensationSummary> benchmarks = grouped.values().stream()
                .map(group -> {
                    Offer sample = group.get(0);
                    BigDecimal min = group.stream().map(Offer::getCtcAmount).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                    BigDecimal max = group.stream().map(Offer::getCtcAmount).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                    BigDecimal sum = group.stream().map(Offer::getCtcAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal avg = sum.divide(BigDecimal.valueOf(group.size()), 2, RoundingMode.HALF_UP);

                    return CompanyCompensationSummary.builder()
                            .organizationId(sample.getOrganization().getId())
                            .organizationName(sample.getOrganization().getName())
                            .roleTitle(sample.getRoleTitle())
                            .verifiedOfferCount(group.size())
                            .minCtc(min)
                            .maxCtc(max)
                            .avgCtc(avg)
                            .currency(sample.getCurrency())
                            .build();
                })
                .toList();

        return TransparencyStatsResponse.builder()
                .totalVerifiedOffers(verifiedOffers.size())
                .totalVerifiedOrganizations(organizationRepository.findByStatus(OrganizationStatus.VERIFIED).size())
                .companyRoleBenchmarks(benchmarks)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PlacementDashboardResponse getPlacementAndAdminDashboard() {
        List<Offer> allOffers = offerRepository.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (OfferStatus status : OfferStatus.values()) {
            byStatus.put(status.name(), offerRepository.countByOfferStatus(status));
        }

        return PlacementDashboardResponse.builder()
                .totalOffers(allOffers.size())
                .verifiedOffers(offerRepository.countByVerificationStatus(VerificationStatus.VERIFIED))
                .pendingVerificationOffers(offerRepository.countByVerificationStatus(VerificationStatus.PENDING_VERIFICATION))
                .rejectedOffers(offerRepository.countByVerificationStatus(VerificationStatus.REJECTED))
                .duplicateFlaggedOffers(allOffers.stream().filter(Offer::isDuplicateFlagged).count())
                .totalOpenFraudReports(fraudReportRepository.findByStatusOrderByCreatedAtDesc(FraudReportStatus.OPEN).size())
                .activeBlacklistCount(blacklistEntryRepository.findByActiveTrueOrderByCreatedAtDesc().size())
                .offersByStatus(byStatus)
                .build();
    }
}
