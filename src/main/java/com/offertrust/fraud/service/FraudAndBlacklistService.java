package com.offertrust.fraud.service;

import com.offertrust.fraud.dto.*;

import java.util.List;

public interface FraudAndBlacklistService {
    FraudReportResponse submitFraudReport(Long reporterId, FraudReportRequest request);
    FraudReportResponse reviewFraudReport(Long reportId, Long adminId, ReviewFraudReportRequest request);
    List<FraudReportResponse> getAllFraudReports();
    List<BlacklistEntryResponse> getActiveBlacklist();
    AppealResponse submitAppeal(Long userId, AppealRequest request);
    AppealResponse reviewAppeal(Long appealId, Long adminId, ReviewAppealRequest request);
}
