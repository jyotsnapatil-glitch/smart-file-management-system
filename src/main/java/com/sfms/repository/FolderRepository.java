package com.sfms.repository;

import com.sfms.entity.Folder;
import com.sfms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FolderRepository extends JpaRepository<Folder, Long> {
    List<Folder> findByOwnerAndParentIsNull(User owner);
    List<Folder> findByParentIdAndOwner(Long parentId, User owner);
    Optional<Folder> findByIdAndOwner(Long id, User owner);
}
