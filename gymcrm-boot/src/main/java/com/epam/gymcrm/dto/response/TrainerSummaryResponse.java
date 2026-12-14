package com.epam.gymcrm.dto.response;

public record TrainerSummaryResponse(
        String username,
        String firstName,
        String lastName,
        String specialization
) {
}
