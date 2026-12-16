package com.epam.gymcrm.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Schema(description = "Full replacement of the trainers assigned to a trainee")
public record UpdateTraineeTrainersRequest(
        @NotNull(message = "Trainers list is required")
        @Schema(description = "Usernames of the trainers", example = "[\"Sebastian.Bejarano\", \"Alan.Turing\"]")
        List<@NotBlank(message = "Trainer username cannot be blank") String> trainerUsernames
) {
}
