package com.sfms.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class FolderRequest {

    @NotBlank
    private String name;

    private Long parentId;
}
