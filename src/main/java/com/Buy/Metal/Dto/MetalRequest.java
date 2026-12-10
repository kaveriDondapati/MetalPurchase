package com.Buy.Metal.Dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Payload to create a metal")
public class MetalRequest {

    @NotBlank
    @Schema(example = "Gold", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(example = "true")
    private boolean active = true;
}
