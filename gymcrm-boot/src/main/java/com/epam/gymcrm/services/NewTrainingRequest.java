package com.epam.gymcrm.services;

import java.time.LocalDate;

public record NewTrainingRequest(String traineeUserName, String trainingName, String trainingTypeName,
                                 LocalDate trainingDate, int trainingDuration) { }