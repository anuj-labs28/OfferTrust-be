package com.offertrust.offer.service;

import org.springframework.web.multipart.MultipartFile;

public interface DocumentStorageService {
    StoredDocument store(MultipartFile file);
    String computeSha256(byte[] content);

    record StoredDocument(String path, String sha256Hash) {}
}
