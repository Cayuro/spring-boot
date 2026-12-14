package com.epam.gymcrm.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Activation state to apply to the profile")
public record ToggleActiveRequest(
        @NotNull(message = "isActive is required")
        @Schema(description = "true to activate, false to deactivate", example = "true")
        Boolean isActive
) {
}
