package com.jiance.business.course.dto;

import jakarta.validation.constraints.*;

public record CategorySaveDTO(
    @NotBlank @Size(max = 60) String name,
    @Size(max = 500) String iconUrl,
    @Min(0) Integer sortOrder,
    @NotNull @Pattern(regexp = "[01]") String status,
    @Min(1) @Max(2) Integer shortcut)
{
}
