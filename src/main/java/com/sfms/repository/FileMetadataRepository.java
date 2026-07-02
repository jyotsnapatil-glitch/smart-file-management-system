package com.sfms.repository;

import com.sfms.entity.FileMetadata;
import com.sfms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FileMetadataRepository extends JpaRepository<FileMetadata, Long> {

    List<FileMetadata> findByOwner(User owner);

    List<FileMetadata> findByOwnerAndFolderId(User owner, Long folderId);

    Optional<FileMetadata> findByIdAndOwner(Long id, User owner);

    // Duplicate-detection lookup: find any existing file with this content hash
    // that already holds the physical copy (i.e. is not itself a duplicate record).
    Optional<FileMetadata> findFirstByFileHashAndOwnerAndDuplicateFalse(String fileHash, User owner);

    Optional<FileMetadata> findFirstByFileHash(String fileHash);

    @Query("SELECT f FROM FileMetadata f WHERE f.owner = :owner AND " +
           "(LOWER(f.fileName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           " LOWER(f.fileType) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<FileMetadata> searchByNameOrType(@Param("owner") User owner, @Param("query") String query);

    @Query("SELECT DISTINCT f FROM FileMetadata f JOIN f.tags t WHERE f.owner = :owner AND LOWER(t) = LOWER(:tag)")
    List<FileMetadata> findByOwnerAndTag(@Param("owner") User owner, @Param("tag") String tag);

    List<FileMetadata> findByOwnerAndDuplicateTrue(User owner);
}
