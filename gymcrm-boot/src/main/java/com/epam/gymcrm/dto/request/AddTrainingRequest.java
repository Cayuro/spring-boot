package com.epam.gymcrm.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

/**
 * springdoc lee DOS fuentes en este record: las anotaciones de Bean Validation (@NotBlank/@NotNull/
 * @Positive -> "required" y "minimum" en el schema) y @Schema (descripción y ejemplo).
 */
@Schema(description = "Data needed to add a training session")
public record AddTrainingRequest(
        @NotBlank(message = "Trainee username is required")
        @Schema(description = "Username of the trainee", example = "Ada.Lovelace")
        String traineeUsername,

        @NotBlank(message = "Trainer username is required")
        @Schema(description = "Username of the trainer (must be the authenticated user)", example = "Grace.Hopper")
        String trainerUsername,

        @NotBlank(message = "Training name is required")
        @Schema(description = "Name of the training session", example = "Morning cardio")
        String trainingName,

        @NotNull(message = "Training date is required")
        @Schema(description = "Date of the training (ISO-8601)", example = "2025-06-30")
        LocalDate trainingDate,

        @NotNull(message = "Training duration is required")
        @Positive(message = "Training duration must be positive")
        @Schema(description = "Duration in minutes", example = "60")
        Integer trainingDuration
) {
}
