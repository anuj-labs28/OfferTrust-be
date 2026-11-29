package com.offertrust.verification.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.offertrust.iam.domain.User;
import com.offertrust.iam.enums.Role;
import com.offertrust.verification.service.VerificationOcrService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class VerificationOcrServiceTest {

    private final VerificationOcrServiceImpl ocrService = new VerificationOcrServiceImpl(new ObjectMapper());

    @Test
    void analyzeOfferLetterPassesWhenCompanyAndCtcMatch() throws Exception {
        byte[] pdfBytes = createSimplePdf("Official Offer Letter from Acme Tech Solutions for CTC 1800000 INR");
        MockMultipartFile file = new MockMultipartFile("document", "offer.pdf", "application/pdf", pdfBytes);

        VerificationOcrService.OfferOcrAnalysisResult result = ocrService.analyzeOfferLetter(
                file, "Acme Tech Solutions", "SDE I", new BigDecimal("1800000"));

        assertFalse(result.suspiciousFlag());
        assertEquals(0, result.fraudRiskScore());
        assertTrue(result.extractedText().contains("Acme Tech Solutions"));
    }

    @Test
    void analyzeOfferLetterFlagsMismatchAndTemplateKeywords() throws Exception {
        byte[] pdfBytes = createSimplePdf("Sample Template Offer Letter from OtherCorp for CTC 500000 INR");
        MockMultipartFile file = new MockMultipartFile("document", "fake-offer.pdf", "application/pdf", pdfBytes);

        VerificationOcrService.OfferOcrAnalysisResult result = ocrService.analyzeOfferLetter(
                file, "Acme Tech Solutions", "SDE I", new BigDecimal("2500000"));

        assertTrue(result.suspiciousFlag());
        assertEquals(100, result.fraudRiskScore());
        assertNotNull(result.fraudRiskRemarks());
    }

    @Test
    void analyzeOfferLetterFlagsCorruptPdf() {
        MockMultipartFile corrupt = new MockMultipartFile(
                "document", "corrupt.pdf", "application/pdf", "not-a-valid-pdf".getBytes());

        VerificationOcrService.OfferOcrAnalysisResult result = ocrService.analyzeOfferLetter(
                corrupt, "Acme Tech Solutions", "SDE I", new BigDecimal("1800000"));

        assertTrue(result.suspiciousFlag());
        assertEquals(70, result.fraudRiskScore());
    }

    @Test
    void extractAndCompareFlagsKycEmailAndNameMismatch() throws Exception {
        byte[] pdfBytes = createSimplePdf("ID Card belonging to Someone Else email wrong@other.com PAN ABCDE1234F");
        MockMultipartFile file = new MockMultipartFile("file", "id.pdf", "application/pdf", pdfBytes);

        User owner = User.builder()
                .id(1L)
                .fullName("Aarav Patel")
                .email("aarav@offertrust.io")
                .role(Role.CANDIDATE)
                .build();

        VerificationOcrService.OcrExtractionResult result = ocrService.extractAndCompare(file, owner);

        assertTrue(result.mismatchFlag());
        assertTrue(result.extractedFieldsJson().contains("ABCDE1234F"));
        assertNotNull(result.flagReason());
    }

    private byte[] createSimplePdf(String text) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(doc, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(50, 700);
                content.showText(text);
                content.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
