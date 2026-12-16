package com.epam.gymcrm.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

@Schema(description = "New values for a trainee profile")
public record UpdateTraineeRequest(
        @NotBlank(message = "Username is required")
        @Schema(description = "Must match the username in the path", example = "Juanes.Gomez")
        String username,

        @NotBlank(message = "First name is required")
        @Schema(description = "First name", example = "Juanes")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Schema(description = "Last name", example = "Gomez")
        String lastName,

        @Schema(description = "Date of birth (ISO-8601)", example = "2000-08-18")
        LocalDate dateOfBirth,

        @Schema(description = "Postal address", example = "12 Main Street")
        String address,

        @NotNull(message = "isActive is required")
        @Schema(description = "Whether the profile is active", example = "true")
        Boolean isActive
) {
}
