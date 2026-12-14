package com.epam.gymcrm.mapper;

import com.epam.gymcrm.dto.request.TrainerRegistrationRequest;
import com.epam.gymcrm.dto.request.UpdateTrainerRequest;
import com.epam.gymcrm.dto.response.RegistrationResponse;
import com.epam.gymcrm.dto.response.TraineeSummaryResponse;
import com.epam.gymcrm.dto.response.TrainerProfileResponse;
import com.epam.gymcrm.dto.response.TrainerSummaryResponse;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.TrainingType;
import com.epam.gymcrm.models.User;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class TrainerMapper {

    public Trainer toEntity(TrainerRegistrationRequest request) {
        User user = new User();
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());

        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(new TrainingType(request.specialization()));
        return trainer;
    }

    public Trainer toEntity(UpdateTrainerRequest request) {
        User user = new User();
        user.setUserName(request.username());
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setActive(Boolean.TRUE.equals(request.isActive()));

        Trainer trainer = new Trainer();
        trainer.setUser(user);
        if (request.specialization() != null) {
            trainer.setSpecialization(new TrainingType(request.specialization()));
        }
        return trainer;
    }

    public RegistrationResponse toRegistrationResponse(Trainer trainer) {
        Optional<User> user = Optional.ofNullable(trainer).map(Trainer::getUser);
        return new RegistrationResponse(
                user.map(User::getUserName).orElse(null),
                user.map(User::getPassword).orElse(null)
        );
    }

    public TrainerProfileResponse toProfileResponse(Trainer trainer) {
        Optional<User> user = Optional.ofNullable(trainer).map(Trainer::getUser);
        String specialization = Optional.ofNullable(trainer)
                .map(Trainer::getSpecialization)
                .map(TrainingType::getName)
                .orElse(null);
        List<TraineeSummaryResponse> trainees = Optional.ofNullable(trainer)
                .map(Trainer::getTrainees)
                .orElse(Collections.emptySet())
                .stream()
                .map(this::toTraineeSummary)
                .toList();

        return new TrainerProfileResponse(
                user.map(User::getUserName).orElse(null),
                user.map(User::getFirstName).orElse(null),
                user.map(User::getLastName).orElse(null),
                specialization,
                user.map(User::isActive).orElse(false),
                trainees
        );
    }

    public TrainerSummaryResponse toSummaryResponse(Trainer trainer) {
        Optional<User> user = Optional.ofNullable(trainer).map(Trainer::getUser);
        String specialization = Optional.ofNullable(trainer)
                .map(Trainer::getSpecialization)
                .map(TrainingType::getName)
                .orElse(null);
        return new TrainerSummaryResponse(
                user.map(User::getUserName).orElse(null),
                user.map(User::getFirstName).orElse(null),
                user.map(User::getLastName).orElse(null),
                specialization
        );
    }

    private TraineeSummaryResponse toTraineeSummary(Trainee trainee) {
        Optional<User> user = Optional.ofNullable(trainee).map(Trainee::getUser);
        return new TraineeSummaryResponse(
                user.map(User::getUserName).orElse(null),
                user.map(User::getFirstName).orElse(null),
                user.map(User::getLastName).orElse(null)
        );
    }
}
