package com.offertrust.verification.service;

import com.offertrust.iam.domain.User;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;

public interface VerificationOcrService {
    OcrExtractionResult extractAndCompare(MultipartFile file, User owner);
    OfferOcrAnalysisResult analyzeOfferLetter(MultipartFile file, String organizationName, String roleTitle, BigDecimal ctcAmount);

    record OcrExtractionResult(
            String extractedText,
            String extractedFieldsJson,
            boolean mismatchFlag,
            boolean suspiciousFlag,
            String flagReason
    ) {}

    record OfferOcrAnalysisResult(
            String extractedText,
            boolean suspiciousFlag,
            int fraudRiskScore,
            String fraudRiskRemarks
    ) {}
}
