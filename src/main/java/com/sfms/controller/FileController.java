package com.sfms.controller;

import com.sfms.dto.FileResponse;
import com.sfms.dto.TagRequest;
import com.sfms.service.FileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<FileResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folderId", required = false) Long folderId,
            @RequestParam(value = "tags", required = false) Set<String> tags) {
        FileResponse response = fileService.uploadFile(file, folderId, tags == null ? Set.of() : tags);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<FileResponse>> getAllFiles() {
        return ResponseEntity.ok(fileService.getAllFiles());
    }

    @GetMapping("/folder/{folderId}")
    public ResponseEntity<List<FileResponse>> getFilesInFolder(@PathVariable Long folderId) {
        return ResponseEntity.ok(fileService.getFilesInFolder(folderId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FileResponse> getFile(@PathVariable Long id) {
        return ResponseEntity.ok(fileService.getFile(id));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        FileResponse meta = fileService.getFile(id);
        Resource resource = fileService.loadFileAsResource(id);
        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.parseMediaType(meta.getFileType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + meta.getFileName() + "\"")
                .body(resource);
    }

    @GetMapping("/search")
    public ResponseEntity<List<FileResponse>> search(@RequestParam String query) {
        return ResponseEntity.ok(fileService.search(query));
    }

    @GetMapping("/search/tag")
    public ResponseEntity<List<FileResponse>> searchByTag(@RequestParam String tag) {
        return ResponseEntity.ok(fileService.searchByTag(tag));
    }

    @GetMapping("/duplicates")
    public ResponseEntity<List<FileResponse>> getDuplicates() {
        return ResponseEntity.ok(fileService.getDuplicates());
    }

    @PatchMapping("/{id}/tags")
    public ResponseEntity<FileResponse> addTags(@PathVariable Long id, @Valid @RequestBody TagRequest request) {
        return ResponseEntity.ok(fileService.addTags(id, request.getTags()));
    }

    @PatchMapping("/{id}/rename")
    public ResponseEntity<FileResponse> rename(@PathVariable Long id, @RequestParam String newName) {
        return ResponseEntity.ok(fileService.renameFile(id, newName));
    }

    @PatchMapping("/{id}/move")
    public ResponseEntity<FileResponse> move(@PathVariable Long id, @RequestParam(required = false) Long folderId) {
        return ResponseEntity.ok(fileService.moveFile(id, folderId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        fileService.deleteFile(id);
        return ResponseEntity.noContent().build();
    }
}
