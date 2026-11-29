package com.offertrust.offer.service.impl;

import com.offertrust.core.exception.BadRequestException;
import com.offertrust.offer.service.DocumentStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;

@Service
public class DocumentStorageServiceImpl implements DocumentStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg");

    private final Path uploadRoot;

    public DocumentStorageServiceImpl(@Value("${app.storage.upload-dir}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public StoredDocument store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Offer letter document is required");
        }

        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "offer.pdf"
        );
        String extension = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension.toLowerCase())) {
            throw new BadRequestException("Unsupported file format. Allowed: PDF, PNG, JPG, JPEG");
        }

        try {
            Files.createDirectories(uploadRoot);
            byte[] bytes = file.getBytes();
            String sha256 = computeSha256(bytes);

            String storedFileName = UUID.randomUUID() + "." + extension;
            Path targetPath = uploadRoot.resolve(storedFileName).normalize();
            if (!targetPath.startsWith(uploadRoot)) {
                throw new BadRequestException("Invalid file path");
            }

            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            return new StoredDocument(targetPath.toString(), sha256);
        } catch (IOException ex) {
            throw new BadRequestException("Failed to store offer letter document: " + ex.getMessage());
        }
    }

    @Override
    public String computeSha256(byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1);
    }
}
