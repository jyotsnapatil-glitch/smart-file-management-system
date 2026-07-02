package com.sfms.service;

import com.sfms.dto.FileResponse;
import com.sfms.entity.FileMetadata;
import com.sfms.entity.Folder;
import com.sfms.entity.User;
import com.sfms.exception.AccessDeniedCustomException;
import com.sfms.exception.ResourceNotFoundException;
import com.sfms.repository.FileMetadataRepository;
import com.sfms.repository.FolderRepository;
import com.sfms.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Core business logic for the Smart File Management System.
 *
 * Responsible for: file upload orchestration, duplicate detection via
 * content hashing, folder association, tagging, search, and enforcing
 * that users can only manage files they own.
 */
@Service
@RequiredArgsConstructor
public class FileService {

    private final FileMetadataRepository fileMetadataRepository;
    private final FolderRepository folderRepository;
    private final FileStorageService fileStorageService;
    private final SecurityUtils securityUtils;

    /**
     * Handles a file upload.
     *
     * Duplicate detection flow:
     *  1. Compute the SHA-256 hash of the uploaded content.
     *  2. Look for an existing (non-duplicate) file owned by the same user
     *     with an identical hash.
     *  3. If found -> record a lightweight metadata entry that is flagged
     *     as a duplicate and points at the original's storage path. No new
     *     physical copy of the bytes is written to disk.
     *  4. If not found -> store the content on disk (content-addressed, so
     *     identical bytes from *any* user still collapse to a single file
     *     on disk) and save a fresh, non-duplicate metadata record.
     */
    @Transactional
    public FileResponse uploadFile(MultipartFile file, Long folderId, Set<String> tags) {
        User currentUser = securityUtils.getCurrentUser();

        Folder folder = null;
        if (folderId != null) {
            folder = folderRepository.findByIdAndOwner(folderId, currentUser)
                    .orElseThrow(() -> new ResourceNotFoundException("Folder not found: " + folderId));
        }

        String hash = fileStorageService.computeHash(file);

        // Step 1: has this exact content already been uploaded by this user?
        var existingForUser = fileMetadataRepository.findFirstByFileHashAndOwnerAndDuplicateFalse(hash, currentUser);

        boolean isDuplicate = existingForUser.isPresent();

        // Step 2: resolve (or create) the physical storage path.
        // store() is idempotent/content-addressed, so this is safe even if
        // the hash already exists globally under a different user.
        String storagePath = fileStorageService.store(file, hash);

        FileMetadata metadata = FileMetadata.builder()
                .fileName(file.getOriginalFilename())
                .fileType(file.getContentType() != null ? file.getContentType() : "application/octet-stream")
                .fileSize(file.getSize())
                .fileHash(hash)
                .storagePath(storagePath)
                .folder(folder)
                .owner(currentUser)
                .tags(tags)
                .duplicate(isDuplicate)
                .originalFileId(existingForUser.map(FileMetadata::getId).orElse(null))
                .build();

        FileMetadata saved = fileMetadataRepository.save(metadata);
        return FileResponse.fromEntity(saved);
    }

    public List<FileResponse> getAllFiles() {
        User currentUser = securityUtils.getCurrentUser();
        return fileMetadataRepository.findByOwner(currentUser).stream()
                .map(FileResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<FileResponse> getFilesInFolder(Long folderId) {
        User currentUser = securityUtils.getCurrentUser();
        return fileMetadataRepository.findByOwnerAndFolderId(currentUser, folderId).stream()
                .map(FileResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public FileResponse getFile(Long fileId) {
        FileMetadata file = getOwnedFileOrThrow(fileId);
        return FileResponse.fromEntity(file);
    }

    public List<FileResponse> search(String query) {
        User currentUser = securityUtils.getCurrentUser();
        return fileMetadataRepository.searchByNameOrType(currentUser, query).stream()
                .map(FileResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<FileResponse> searchByTag(String tag) {
        User currentUser = securityUtils.getCurrentUser();
        return fileMetadataRepository.findByOwnerAndTag(currentUser, tag).stream()
                .map(FileResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<FileResponse> getDuplicates() {
        User currentUser = securityUtils.getCurrentUser();
        return fileMetadataRepository.findByOwnerAndDuplicateTrue(currentUser).stream()
                .map(FileResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public FileResponse addTags(Long fileId, Set<String> tags) {
        FileMetadata file = getOwnedFileOrThrow(fileId);
        file.getTags().addAll(tags);
        return FileResponse.fromEntity(fileMetadataRepository.save(file));
    }

    @Transactional
    public FileResponse renameFile(Long fileId, String newName) {
        FileMetadata file = getOwnedFileOrThrow(fileId);
        file.setFileName(newName);
        return FileResponse.fromEntity(fileMetadataRepository.save(file));
    }

    @Transactional
    public FileResponse moveFile(Long fileId, Long newFolderId) {
        User currentUser = securityUtils.getCurrentUser();
        FileMetadata file = getOwnedFileOrThrow(fileId);

        Folder folder = null;
        if (newFolderId != null) {
            folder = folderRepository.findByIdAndOwner(newFolderId, currentUser)
                    .orElseThrow(() -> new ResourceNotFoundException("Folder not found: " + newFolderId));
        }
        file.setFolder(folder);
        return FileResponse.fromEntity(fileMetadataRepository.save(file));
    }

    @Transactional
    public void deleteFile(Long fileId) {
        FileMetadata file = getOwnedFileOrThrow(fileId);
        // Note: the physical blob on disk is content-addressed and may be
        // referenced by other metadata records (duplicates), so we only
        // ever remove the metadata row here, never the underlying bytes,
        // unless no other record references that hash.
        boolean otherReferencesExist = fileMetadataRepository.findFirstByFileHash(file.getFileHash())
                .filter(f -> !f.getId().equals(file.getId()))
                .isPresent();

        fileMetadataRepository.delete(file);

        if (!otherReferencesExist) {
            fileStorageService.load(file.getStoragePath()).toFile().delete();
        }
    }

    public Resource loadFileAsResource(Long fileId) {
        FileMetadata file = getOwnedFileOrThrow(fileId);
        try {
            Path path = fileStorageService.load(file.getStoragePath());
            Resource resource = new UrlResource(path.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new ResourceNotFoundException("File content not found on disk for: " + file.getFileName());
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("File content not found on disk for: " + file.getFileName());
        }
    }

    private FileMetadata getOwnedFileOrThrow(Long fileId) {
        User currentUser = securityUtils.getCurrentUser();
        FileMetadata file = fileMetadataRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found: " + fileId));

        if (!file.getOwner().getId().equals(currentUser.getId())) {
            throw new AccessDeniedCustomException("You do not have permission to access this file");
        }
        return file;
    }
}
