package com.sfms.service;

import com.sfms.dto.FolderRequest;
import com.sfms.dto.FolderResponse;
import com.sfms.entity.Folder;
import com.sfms.entity.User;
import com.sfms.exception.ResourceNotFoundException;
import com.sfms.repository.FolderRepository;
import com.sfms.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FolderService {

    private final FolderRepository folderRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public FolderResponse createFolder(FolderRequest request) {
        User currentUser = securityUtils.getCurrentUser();

        Folder parent = null;
        if (request.getParentId() != null) {
            parent = folderRepository.findByIdAndOwner(request.getParentId(), currentUser)
                    .orElseThrow(() -> new ResourceNotFoundException("Parent folder not found: " + request.getParentId()));
        }

        Folder folder = Folder.builder()
                .name(request.getName())
                .parent(parent)
                .owner(currentUser)
                .build();

        return FolderResponse.fromEntity(folderRepository.save(folder));
    }

    public List<FolderResponse> getRootFolders() {
        User currentUser = securityUtils.getCurrentUser();
        return folderRepository.findByOwnerAndParentIsNull(currentUser).stream()
                .map(FolderResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<FolderResponse> getSubFolders(Long parentId) {
        User currentUser = securityUtils.getCurrentUser();
        return folderRepository.findByParentIdAndOwner(parentId, currentUser).stream()
                .map(FolderResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public void deleteFolder(Long folderId) {
        User currentUser = securityUtils.getCurrentUser();
        Folder folder = folderRepository.findByIdAndOwner(folderId, currentUser)
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found: " + folderId));
        folderRepository.delete(folder);
    }
}
