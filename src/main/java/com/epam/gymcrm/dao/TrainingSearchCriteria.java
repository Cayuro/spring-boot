package com.epam.gymcrm.dao;

import java.time.LocalDate;

public record TrainingSearchCriteria(LocalDate from, LocalDate to, String partnerName, String trainingTypeName) {
    public TrainingSearchCriteria {
        if (from != null && to != null && to.isBefore(from)) {
            throw new IllegalArgumentException("periodTo cannot be before periodFrom");
        }
    }
}
