package com.epam.gymcrm.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Data to register a new trainer")
public record TrainerRegistrationRequest(
        @NotBlank(message = "First name is required")
        @Schema(description = "First name", example = "Sebastian")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Schema(description = "Last name", example = "Bejarano")
        String lastName,

        @NotBlank(message = "Specialization is required")
        @Schema(description = "Name of an existing training type", example = "STRENGTH")
        String specialization
) {
}
