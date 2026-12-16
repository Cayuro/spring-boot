package com.epam.gymcrm.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credentials needed to change a password")
public record ChangePasswordRequest(
        @NotBlank(message = "Username is required")
        @Schema(description = "Username of the account", example = "Juanes.Gomez")
        String username,

        @NotBlank(message = "Old password is required")
        @Schema(description = "Current password", example = "oldSecret123")
        String oldPassword,

        @NotBlank(message = "New password is required")
        @Schema(description = "New password", example = "newSecret456")
        String newPassword
) {
}
