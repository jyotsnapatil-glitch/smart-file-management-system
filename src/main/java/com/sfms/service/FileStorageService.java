package com.sfms.service;

import com.sfms.config.FileStorageProperties;
import com.sfms.exception.FileStorageException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Responsible for the physical storage of file content on disk and for
 * computing the SHA-256 hash used by the duplicate-detection logic.
 *
 * Files are stored on disk keyed by their content hash (content-addressable
 * storage), so if two users -- or the same user twice -- upload identical
 * content, only one physical copy is ever written.
 */
@Service
@RequiredArgsConstructor
public class FileStorageService {

    private final FileStorageProperties properties;

    private Path rootLocation;

    @PostConstruct
    public void init() {
        this.rootLocation = Paths.get(properties.getLocation()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(rootLocation);
        } catch (IOException e) {
            throw new FileStorageException("Could not initialize storage location", e);
        }
    }

    /**
     * Computes the SHA-256 hash of the given file's content without
     * persisting it. This is the value compared against existing records to
     * decide whether an upload is a duplicate.
     */
    public String computeHash(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = is.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            byte[] hashBytes = digest.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new FileStorageException("Failed to compute file hash", e);
        }
    }

    /**
     * Stores the file content on disk under a name derived from its content
     * hash, if it is not already present, and returns the storage path.
     * Because storage is content-addressed, calling this multiple times with
     * identical content is idempotent and does not create duplicate blobs.
     */
    public String store(MultipartFile file, String hash) {
        try {
            String extension = getExtension(file.getOriginalFilename());
            String storedFileName = hash + (extension.isEmpty() ? "" : "." + extension);
            Path destination = rootLocation.resolve(storedFileName).normalize();

            if (!destination.getParent().equals(rootLocation)) {
                throw new FileStorageException("Cannot store file outside the storage directory");
            }

            if (!Files.exists(destination)) {
                Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            }

            return destination.toString();
        } catch (IOException e) {
            throw new FileStorageException("Failed to store file", e);
        }
    }

    public Path load(String storagePath) {
        return Paths.get(storagePath);
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1);
    }
}
