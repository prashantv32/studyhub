package com.example.studyhub.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

/** Saves uploaded files to disk under random names and hands them back safely. */
@Service
public class StorageService {

    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final Map<String, String> TYPES = Map.of(
            "pdf", "application/pdf",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png");

    private final Path root;

    public StorageService(@Value("${app.upload-dir}") String dir) {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create upload folder " + root, e);
        }
    }

    public static String extensionOf(String filename) {
        if (filename == null) return "";
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase();
    }

    public static String contentTypeFor(String ext) {
        return TYPES.get(ext);
    }

    /** Validates and stores an upload; returns the random stored file name. */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Choose a file to upload");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("File is larger than 10 MB");
        }
        String ext = extensionOf(file.getOriginalFilename());
        if (!TYPES.containsKey(ext)) {
            throw new IllegalArgumentException("Only PDF, DOCX, PPTX, JPG and PNG files are allowed");
        }
        String stored = UUID.randomUUID() + "." + ext;
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, root.resolve(stored));
        } catch (IOException e) {
            throw new IllegalStateException("Could not save the file", e);
        }
        return stored;
    }

    /** Used by the demo-data seeder. */
    public String storeBytes(String ext, byte[] data) {
        String stored = UUID.randomUUID() + "." + ext;
        try {
            Files.write(root.resolve(stored), data);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save the file", e);
        }
        return stored;
    }

    public Resource load(String storedName) {
        Path p = root.resolve(storedName).normalize();
        if (!p.startsWith(root) || !Files.exists(p)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File is missing on the server");
        }
        return new FileSystemResource(p);
    }
}
