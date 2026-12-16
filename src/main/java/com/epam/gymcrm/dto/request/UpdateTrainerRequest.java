package com.epam.gymcrm.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "New values for a trainer profile")
public record UpdateTrainerRequest(
        @NotBlank(message = "Username is required")
        @Schema(description = "Must match the username in the path", example = "Sebastian.Bejarano")
        String username,

        @NotBlank(message = "First name is required")
        @Schema(description = "First name", example = "Sebastian")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Schema(description = "Last name", example = "Bejarano")
        String lastName,

        @Schema(description = "Specialization (read-only: ignored on update)", example = "STRENGTH")
        String specialization,

        @NotNull(message = "isActive is required")
        @Schema(description = "Whether the profile is active", example = "true")
        Boolean isActive
) {
}
