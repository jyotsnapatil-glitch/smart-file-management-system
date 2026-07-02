package com.sfms.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "file_metadata", indexes = {
        @Index(name = "idx_file_hash", columnList = "fileHash"),
        @Index(name = "idx_file_owner", columnList = "owner_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String fileName;

    @Column(nullable = false, length = 100)
    private String fileType;

    @Column(nullable = false)
    private long fileSize;

    /**
     * SHA-256 hash of the file content, used for duplicate detection.
     */
    @Column(nullable = false, length = 64)
    private String fileHash;

    /**
     * Physical path on disk where the (single, deduplicated) file content is stored.
     */
    @Column(nullable = false, length = 500)
    private String storagePath;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "folder_id")
    private Folder folder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "file_tags", joinColumns = @JoinColumn(name = "file_id"))
    @Column(name = "tag")
    @Builder.Default
    private Set<String> tags = new HashSet<>();

    /**
     * True when this upload was detected as a duplicate of an existing file
     * (same content hash) and therefore no new physical copy was stored.
     */
    @Builder.Default
    private boolean duplicate = false;

    /**
     * If this record points to content already stored under a different
     * FileMetadata record, this references that original record's id.
     */
    private Long originalFileId;

    @Column(updatable = false)
    private LocalDateTime uploadDate;

    private LocalDateTime lastModified;

    @PrePersist
    protected void onCreate() {
        this.uploadDate = LocalDateTime.now();
        this.lastModified = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.lastModified = LocalDateTime.now();
    }
}
