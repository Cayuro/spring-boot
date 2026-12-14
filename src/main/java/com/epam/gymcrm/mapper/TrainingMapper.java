package com.epam.gymcrm.mapper;

import com.epam.gymcrm.dto.request.AddTrainingRequest;
import com.epam.gymcrm.dto.response.TraineeTrainingResponse;
import com.epam.gymcrm.dto.response.TrainerTrainingResponse;
import com.epam.gymcrm.dto.response.TrainingTypeResponse;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.TrainingType;
import com.epam.gymcrm.models.User;
import org.springframework.stereotype.Component;
import com.epam.gymcrm.services.NewTrainingRequest;

import java.util.Optional;

@Component
public class TrainingMapper {

    public NewTrainingRequest toNewTrainingRequest(AddTrainingRequest request, String trainingTypeName) {
        return new NewTrainingRequest(
                request.traineeUsername(),
                request.trainingName(),
                trainingTypeName,
                request.trainingDate(),
                request.trainingDuration()
        );
    }

    public TraineeTrainingResponse toTraineeTrainingResponse(Training training) {
        String trainerFullName = fullName(Optional.ofNullable(training)
                .map(Training::getTrainer)
                .map(Trainer::getUser));
        String trainingType = Optional.ofNullable(training)
                .map(Training::getTrainingType)
                .map(TrainingType::getName)
                .orElse(null);
        return new TraineeTrainingResponse(
                training != null ? training.getTrainingName() : null,
                training != null ? training.getTrainingDate() : null,
                trainingType,
                training != null ? training.getTrainingDuration() : 0,
                trainerFullName
        );
    }

    public TrainerTrainingResponse toTrainerTrainingResponse(Training training) {
        String traineeFullName = fullName(Optional.ofNullable(training)
                .map(Training::getTrainee)
                .map(Trainee::getUser));
        String trainingType = Optional.ofNullable(training)
                .map(Training::getTrainingType)
                .map(TrainingType::getName)
                .orElse(null);
        return new TrainerTrainingResponse(
                training != null ? training.getTrainingName() : null,
                training != null ? training.getTrainingDate() : null,
                trainingType,
                training != null ? training.getTrainingDuration() : 0,
                traineeFullName
        );
    }

    public TrainingTypeResponse toTrainingTypeResponse(TrainingType type) {
        return new TrainingTypeResponse(
                type != null ? type.getId() : null,
                type != null ? type.getName() : null
        );
    }

    private String fullName(Optional<User> user) {
        return user.map(u -> {
            String first = u.getFirstName() != null ? u.getFirstName() : "";
            String last = u.getLastName() != null ? u.getLastName() : "";
            return (first + " " + last).trim();
        }).orElse("");
    }
}
