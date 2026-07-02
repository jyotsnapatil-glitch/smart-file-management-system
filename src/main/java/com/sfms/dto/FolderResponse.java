package com.sfms.dto;

import com.sfms.entity.Folder;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class FolderResponse {
    private Long id;
    private String name;
    private Long parentId;
    private LocalDateTime createdAt;

    public static FolderResponse fromEntity(Folder f) {
        return FolderResponse.builder()
                .id(f.getId())
                .name(f.getName())
                .parentId(f.getParent() != null ? f.getParent().getId() : null)
                .createdAt(f.getCreatedAt())
                .build();
    }
}
