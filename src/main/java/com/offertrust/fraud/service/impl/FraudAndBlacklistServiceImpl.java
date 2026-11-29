package com.offertrust.fraud.service.impl;

import com.offertrust.core.exception.BadRequestException;
import com.offertrust.core.exception.ResourceNotFoundException;
import com.offertrust.fraud.domain.Appeal;
import com.offertrust.fraud.domain.BlacklistEntry;
import com.offertrust.fraud.domain.FraudReport;
import com.offertrust.fraud.dto.*;
import com.offertrust.fraud.enums.AppealStatus;
import com.offertrust.fraud.enums.BlacklistTargetType;
import com.offertrust.fraud.enums.FraudReportStatus;
import com.offertrust.fraud.repository.AppealRepository;
import com.offertrust.fraud.repository.BlacklistEntryRepository;
import com.offertrust.fraud.repository.FraudReportRepository;
import com.offertrust.fraud.service.FraudAndBlacklistService;
import com.offertrust.iam.domain.User;
import com.offertrust.iam.repository.UserRepository;
import com.offertrust.notification.enums.NotificationType;
import com.offertrust.notification.service.NotificationService;
import com.offertrust.offer.domain.Offer;
import com.offertrust.offer.repository.OfferRepository;
import com.offertrust.organization.domain.Organization;
import com.offertrust.organization.enums.OrganizationStatus;
import com.offertrust.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FraudAndBlacklistServiceImpl implements FraudAndBlacklistService {

    private final FraudReportRepository fraudReportRepository;
    private final BlacklistEntryRepository blacklistEntryRepository;
    private final AppealRepository appealRepository;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final OfferRepository offerRepository;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public FraudReportResponse submitFraudReport(Long reporterId, FraudReportRequest request) {
        User reporter = userRepository.findById(reporterId)
                .orElseThrow(() -> new ResourceNotFoundException("Reporter user not found"));
        Offer offer = request.getOfferId() != null
                ? offerRepository.findById(request.getOfferId())
                        .orElseThrow(() -> new ResourceNotFoundException("Referenced offer not found"))
                : null;

        FraudReport report = FraudReport.builder()
                .reportedBy(reporter)
                .offer(offer)
                .targetType(request.getTargetType())
                .targetEntityId(request.getTargetEntityId())
                .reason(request.getReason().trim())
                .evidenceDetails(request.getEvidenceDetails().trim())
                .status(FraudReportStatus.OPEN)
                .build();

        return toReportResponse(fraudReportRepository.save(report));
    }

    @Override
    @Transactional
    public FraudReportResponse reviewFraudReport(Long reportId, Long adminId, ReviewFraudReportRequest request) {
        FraudReport report = fraudReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Fraud report not found"));
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));

        report.setStatus(request.getStatus());
        report.setReviewedBy(admin);
        report.setResolutionNotes(request.getResolutionNotes());
        report = fraudReportRepository.save(report);

        if (request.isBlacklistTarget() && request.getStatus() == FraudReportStatus.SUBSTANTIATED) {
            applyBlacklist(report, admin, request.getResolutionNotes() != null ? request.getResolutionNotes() : report.getReason());
        }

        notificationService.send(
                report.getReportedBy(),
                NotificationType.FRAUD_REPORT_UPDATE,
                "Fraud Report #" + report.getId() + " Updated",
                "Your fraud report status is now: " + report.getStatus()
        );

        return toReportResponse(report);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FraudReportResponse> getAllFraudReports() {
        return fraudReportRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toReportResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BlacklistEntryResponse> getActiveBlacklist() {
        return blacklistEntryRepository.findByActiveTrueOrderByCreatedAtDesc()
                .stream()
                .map(this::toBlacklistResponse)
                .toList();
    }

    @Override
    @Transactional
    public AppealResponse submitAppeal(Long userId, AppealRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        BlacklistEntry entry = blacklistEntryRepository.findById(request.getBlacklistEntryId())
                .orElseThrow(() -> new ResourceNotFoundException("Blacklist entry not found"));

        if (!entry.isActive()) {
            throw new BadRequestException("This blacklist entry is already inactive");
        }

        Appeal appeal = Appeal.builder()
                .blacklistEntry(entry)
                .submittedBy(user)
                .explanation(request.getExplanation().trim())
                .status(AppealStatus.PENDING)
                .build();
        return toAppealResponse(appealRepository.save(appeal));
    }

    @Override
    @Transactional
    public AppealResponse reviewAppeal(Long appealId, Long adminId, ReviewAppealRequest request) {
        Appeal appeal = appealRepository.findById(appealId)
                .orElseThrow(() -> new ResourceNotFoundException("Appeal not found"));
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found"));

        appeal.setStatus(request.getStatus());
        appeal.setReviewedBy(admin);
        appeal.setDecisionNotes(request.getDecisionNotes());
        appeal = appealRepository.save(appeal);

        if (request.getStatus() == AppealStatus.APPROVED) {
            BlacklistEntry entry = appeal.getBlacklistEntry();
            entry.setActive(false);
            blacklistEntryRepository.save(entry);
            setTargetBlacklistFlag(entry.getTargetType(), entry.getTargetEntityId(), false);
        }

        notificationService.send(
                appeal.getSubmittedBy(),
                NotificationType.BLACKLIST_ACTION,
                "Appeal #" + appeal.getId() + " Decision",
                "Your blacklist appeal was " + request.getStatus()
        );

        return toAppealResponse(appeal);
    }

    private void applyBlacklist(FraudReport report, User admin, String reason) {
        if (blacklistEntryRepository.existsByTargetTypeAndTargetEntityIdAndActiveTrue(
                report.getTargetType(), report.getTargetEntityId())) {
            return;
        }
        String label = resolveTargetLabel(report.getTargetType(), report.getTargetEntityId());
        BlacklistEntry entry = BlacklistEntry.builder()
                .targetType(report.getTargetType())
                .targetEntityId(report.getTargetEntityId())
                .targetLabel(label)
                .fraudReport(report)
                .reason(reason)
                .blacklistedBy(admin)
                .active(true)
                .build();
        blacklistEntryRepository.save(entry);
        setTargetBlacklistFlag(report.getTargetType(), report.getTargetEntityId(), true);
    }

    private String resolveTargetLabel(BlacklistTargetType type, Long entityId) {
        if (type == BlacklistTargetType.COMPANY) {
            return organizationRepository.findById(entityId)
                    .map(Organization::getName)
                    .orElse("Organization #" + entityId);
        }
        return userRepository.findById(entityId)
                .map(u -> u.getFullName() + " (" + u.getEmail() + ")")
                .orElse("User #" + entityId);
    }

    private void setTargetBlacklistFlag(BlacklistTargetType type, Long entityId, boolean blacklisted) {
        if (type == BlacklistTargetType.COMPANY) {
            organizationRepository.findById(entityId).ifPresent(org -> {
                org.setStatus(blacklisted ? OrganizationStatus.BLACKLISTED : OrganizationStatus.VERIFIED);
                organizationRepository.save(org);
            });
        } else {
            userRepository.findById(entityId).ifPresent(user -> {
                user.setBlacklisted(blacklisted);
                userRepository.save(user);
            });
        }
    }

    private FraudReportResponse toReportResponse(FraudReport r) {
        return FraudReportResponse.builder()
                .id(r.getId())
                .reportedById(r.getReportedBy().getId())
                .reportedByName(r.getReportedBy().getFullName())
                .offerId(r.getOffer() != null ? r.getOffer().getId() : null)
                .targetType(r.getTargetType())
                .targetEntityId(r.getTargetEntityId())
                .reason(r.getReason())
                .evidenceDetails(r.getEvidenceDetails())
                .status(r.getStatus())
                .resolutionNotes(r.getResolutionNotes())
                .createdAt(r.getCreatedAt())
                .build();
    }

    private BlacklistEntryResponse toBlacklistResponse(BlacklistEntry b) {
        return BlacklistEntryResponse.builder()
                .id(b.getId())
                .targetType(b.getTargetType())
                .targetEntityId(b.getTargetEntityId())
                .targetLabel(b.getTargetLabel())
                .fraudReportId(b.getFraudReport() != null ? b.getFraudReport().getId() : null)
                .reason(b.getReason())
                .active(b.isActive())
                .createdAt(b.getCreatedAt())
                .build();
    }

    private AppealResponse toAppealResponse(Appeal a) {
        return AppealResponse.builder()
                .id(a.getId())
                .blacklistEntryId(a.getBlacklistEntry().getId())
                .submittedById(a.getSubmittedBy().getId())
                .submittedByName(a.getSubmittedBy().getFullName())
                .explanation(a.getExplanation())
                .status(a.getStatus())
                .decisionNotes(a.getDecisionNotes())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
