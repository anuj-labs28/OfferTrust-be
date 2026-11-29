package com.offertrust.verification.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.offertrust.iam.domain.User;
import com.offertrust.verification.service.VerificationOcrService;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class VerificationOcrServiceImpl implements VerificationOcrService {

    private static final Pattern PAN_PATTERN = Pattern.compile("\\b[A-Z]{5}[0-9]{4}[A-Z]\\b");
    private static final Pattern GST_PATTERN = Pattern.compile("\\b[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]\\b");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");

    private final ObjectMapper objectMapper;

    @Override
    public OcrExtractionResult extractAndCompare(MultipartFile file, User owner) {
        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
        String extractedText = "";
        boolean suspicious = false;
        boolean mismatch = false;
        StringBuilder flagReasons = new StringBuilder();
        Map<String, Object> fields = new LinkedHashMap<>();

        try {
            if (filename.endsWith(".pdf")) {
                try (PDDocument doc = Loader.loadPDF(file.getBytes())) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    extractedText = stripper.getText(doc);
                    fields.put("pageCount", doc.getNumberOfPages());
                }
            } else {
                fields.put("sourceType", "IMAGE_DOCUMENT");
                fields.put("manualVisualReviewRequired", true);
            }
        } catch (Exception ex) {
            suspicious = true;
            flagReasons.append("Unable to parse document structure (").append(ex.getMessage()).append("). ");
        }

        if (!extractedText.isBlank()) {
            String normalized = extractedText.replaceAll("\\s+", " ").trim();
            String preview = normalized.length() > 3500 ? normalized.substring(0, 3500) : normalized;
            extractedText = preview;

            Matcher panMatcher = PAN_PATTERN.matcher(normalized);
            if (panMatcher.find()) {
                fields.put("detectedPan", panMatcher.group());
            }
            Matcher gstMatcher = GST_PATTERN.matcher(normalized);
            if (gstMatcher.find()) {
                fields.put("detectedGst", gstMatcher.group());
            }
            Matcher emailMatcher = EMAIL_PATTERN.matcher(normalized);
            if (emailMatcher.find()) {
                String detectedEmail = emailMatcher.group();
                fields.put("detectedEmail", detectedEmail);
                if (!detectedEmail.equalsIgnoreCase(owner.getEmail())) {
                    mismatch = true;
                    flagReasons.append("Detected email (").append(detectedEmail)
                            .append(") differs from profile email (").append(owner.getEmail()).append("). ");
                }
            }

            String firstToken = owner.getFullName().split("\\s+")[0].toLowerCase();
            if (!normalized.toLowerCase().contains(firstToken)) {
                mismatch = true;
                flagReasons.append("Profile name not found in extracted PDF text. ");
            }
        } else if (filename.endsWith(".pdf")) {
            fields.put("scannedPdfNotice", "No selectable text extracted; manual visual review required.");
        }

        String fieldsJson;
        try {
            fieldsJson = objectMapper.writeValueAsString(fields);
        } catch (Exception e) {
            fieldsJson = "{}";
        }

        return new OcrExtractionResult(
                extractedText,
                fieldsJson,
                mismatch,
                suspicious,
                flagReasons.isEmpty() ? null : flagReasons.toString().trim()
        );
    }

    @Override
    public OfferOcrAnalysisResult analyzeOfferLetter(
            MultipartFile file, String organizationName, String roleTitle, BigDecimal ctcAmount) {
        if (file == null || file.isEmpty()) {
            return new OfferOcrAnalysisResult(null, false, 0, null);
        }
        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
        if (!filename.endsWith(".pdf")) {
            return new OfferOcrAnalysisResult(
                    null, false, 15, "Image offer letter uploaded; manual visual verification required.");
        }

        String extractedText = "";
        int riskScore = 0;
        boolean suspicious = false;
        StringBuilder remarks = new StringBuilder();

        try (PDDocument doc = Loader.loadPDF(file.getBytes())) {
            extractedText = new PDFTextStripper().getText(doc);
        } catch (Exception ex) {
            return new OfferOcrAnalysisResult(
                    null, true, 70, "Corrupt or unreadable PDF offer letter: " + ex.getMessage());
        }

        if (extractedText == null || extractedText.isBlank()) {
            return new OfferOcrAnalysisResult(
                    "", false, 20, "Scanned PDF without selectable text; manual visual review required.");
        }

        String normalized = extractedText.replaceAll("\\s+", " ").trim();
        String preview = normalized.length() > 3500 ? normalized.substring(0, 3500) : normalized;
        String lower = preview.toLowerCase();

        String orgFirstWord = organizationName.trim().split("\\s+")[0].toLowerCase();
        if (!lower.contains(orgFirstWord)) {
            riskScore += 35;
            suspicious = true;
            remarks.append("Company name '").append(organizationName).append("' not detected in PDF text. ");
        }

        String ctcDigits = ctcAmount.toBigInteger().toString();
        String compactText = preview.replace(",", "").replace(" ", "");
        if (!compactText.contains(ctcDigits)) {
            riskScore += 35;
            suspicious = true;
            remarks.append("Submitted CTC (").append(ctcDigits).append(") not found in PDF text. ");
        }

        if (lower.contains("sample") || lower.contains("template") || lower.contains("lorem ipsum")) {
            riskScore += 30;
            suspicious = true;
            remarks.append("Template/sample keywords detected in offer letter. ");
        }

        return new OfferOcrAnalysisResult(
                preview,
                suspicious,
                Math.min(100, riskScore),
                remarks.isEmpty() ? "OCR checks passed; manual HR verification still required." : remarks.toString().trim()
        );
    }
}
