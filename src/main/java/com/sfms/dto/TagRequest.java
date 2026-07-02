package com.sfms.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class TagRequest {

    @NotEmpty
    private Set<String> tags;
}
