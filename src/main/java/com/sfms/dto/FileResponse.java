package com.sfms.dto;

import com.sfms.entity.FileMetadata;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Set;

@Data
@Builder
public class FileResponse {
    private Long id;
    private String fileName;
    private String fileType;
    private long fileSize;
    private String fileHash;
    private Long folderId;
    private Set<String> tags;
    private boolean duplicate;
    private LocalDateTime uploadDate;
    private LocalDateTime lastModified;

    public static FileResponse fromEntity(FileMetadata f) {
        return FileResponse.builder()
                .id(f.getId())
                .fileName(f.getFileName())
                .fileType(f.getFileType())
                .fileSize(f.getFileSize())
                .fileHash(f.getFileHash())
                .folderId(f.getFolder() != null ? f.getFolder().getId() : null)
                .tags(f.getTags())
                .duplicate(f.isDuplicate())
                .uploadDate(f.getUploadDate())
                .lastModified(f.getLastModified())
                .build();
    }
}
