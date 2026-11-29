package com.offertrust.verification.dto;

import com.offertrust.verification.enums.DocumentStatus;
import com.offertrust.verification.enums.DocumentType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DocumentChecklistItemResponse {
    private DocumentType documentType;
    private String displayName;
    private boolean required;
    private DocumentStatus currentStatus;
    private Long currentDocumentId;
    private int currentVersion;
    private String remarks;
    private String rejectionReason;
}
