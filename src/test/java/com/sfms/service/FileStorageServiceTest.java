package com.sfms.service;

import com.sfms.config.FileStorageProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Verifies the hashing behaviour that underpins duplicate detection:
 * identical content must always hash to the same value, and different
 * content must (for all practical purposes) hash to different values.
 */
class FileStorageServiceTest {

    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        FileStorageProperties properties = new FileStorageProperties();
        properties.setLocation("./test-storage-unit");
        fileStorageService = new FileStorageService(properties);
        fileStorageService.init();
    }

    @Test
    void identicalContentProducesIdenticalHash() throws Exception {
        MockMultipartFile file1 = new MockMultipartFile("file", "a.txt", "text/plain", "Hello Smart File System".getBytes());
        MockMultipartFile file2 = new MockMultipartFile("file", "b.txt", "text/plain", "Hello Smart File System".getBytes());

        String hash1 = fileStorageService.computeHash(file1);
        String hash2 = fileStorageService.computeHash(file2);

        assertEquals(hash1, hash2, "Identical content must produce identical SHA-256 hashes for duplicate detection to work");
    }

    @Test
    void differentContentProducesDifferentHash() throws Exception {
        MockMultipartFile file1 = new MockMultipartFile("file", "a.txt", "text/plain", "Content A".getBytes());
        MockMultipartFile file2 = new MockMultipartFile("file", "b.txt", "text/plain", "Content B".getBytes());

        String hash1 = fileStorageService.computeHash(file1);
        String hash2 = fileStorageService.computeHash(file2);

        assertNotEquals(hash1, hash2);
    }
}
