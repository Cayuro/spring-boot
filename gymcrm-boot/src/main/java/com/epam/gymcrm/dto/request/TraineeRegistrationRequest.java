package com.epam.gymcrm.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

@Schema(description = "Data to register a new trainee")
public record TraineeRegistrationRequest(
        @NotBlank(message = "First name is required")
        @Schema(description = "First name", example = "Ada")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Schema(description = "Last name", example = "Lovelace")
        String lastName,

        @Schema(description = "Date of birth (ISO-8601)", example = "1995-12-10")
        LocalDate dateOfBirth,

        @Schema(description = "Postal address", example = "12 Main Street")
        String address
) {
}
