package com.epam.gymcrm.dao;

import java.time.LocalDate;

public record TrainingSearchCriteria(LocalDate from, LocalDate to, String partnerName, String trainingTypeName) { }
