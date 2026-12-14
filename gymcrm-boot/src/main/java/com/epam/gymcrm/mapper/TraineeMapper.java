package com.epam.gymcrm.mapper;

import com.epam.gymcrm.dto.request.TraineeRegistrationRequest;
import com.epam.gymcrm.dto.request.UpdateTraineeRequest;
import com.epam.gymcrm.dto.response.RegistrationResponse;
import com.epam.gymcrm.dto.response.TraineeProfileResponse;
import com.epam.gymcrm.dto.response.TraineeSummaryResponse;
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
public class TraineeMapper {

    public Trainee toEntity(TraineeRegistrationRequest request) {
        User user = new User();
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());

        Trainee trainee = new Trainee();
        trainee.setUser(user);
        trainee.setDateOfBirth(request.dateOfBirth());
        trainee.setAddress(request.address());
        return trainee;
    }

    public Trainee toEntity(UpdateTraineeRequest request) {
        User user = new User();
        user.setUserName(request.username());
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setActive(Boolean.TRUE.equals(request.isActive()));

        Trainee trainee = new Trainee();
        trainee.setUser(user);
        trainee.setDateOfBirth(request.dateOfBirth());
        trainee.setAddress(request.address());
        return trainee;
    }

    public RegistrationResponse toRegistrationResponse(Trainee trainee) {
        Optional<User> user = Optional.ofNullable(trainee).map(Trainee::getUser);
        return new RegistrationResponse(
                user.map(User::getUserName).orElse(null),
                user.map(User::getPassword).orElse(null)
        );
    }

    public TraineeProfileResponse toProfileResponse(Trainee trainee) {
        Optional<User> user = Optional.ofNullable(trainee).map(Trainee::getUser);
        List<TrainerSummaryResponse> trainers = Optional.ofNullable(trainee)
                .map(Trainee::getTrainers)
                .orElse(Collections.emptySet())
                .stream()
                .map(this::toTrainerSummary)
                .toList();

        return new TraineeProfileResponse(
                user.map(User::getUserName).orElse(null),
                user.map(User::getFirstName).orElse(null),
                user.map(User::getLastName).orElse(null),
                trainee != null ? trainee.getDateOfBirth() : null,
                trainee != null ? trainee.getAddress() : null,
                user.map(User::isActive).orElse(false),
                trainers
        );
    }

    public TraineeSummaryResponse toSummaryResponse(Trainee trainee) {
        Optional<User> user = Optional.ofNullable(trainee).map(Trainee::getUser);
        return new TraineeSummaryResponse(
                user.map(User::getUserName).orElse(null),
                user.map(User::getFirstName).orElse(null),
                user.map(User::getLastName).orElse(null)
        );
    }

    private TrainerSummaryResponse toTrainerSummary(Trainer trainer) {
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
}
