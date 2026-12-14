package com.epam.gymcrm.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Generated credentials of the new profile")
public record RegistrationResponse(
        @Schema(description = "Generated username (First.Last, with a numeric suffix if repeated)",
                example = "Ada.Lovelace")
        String username,
        @Schema(description = "Generated random password", example = "x7Hq2LmPz9")
        String password
) {
}
