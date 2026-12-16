package com.epam.gymcrm.facade;

import com.epam.gymcrm.actuator.GymMetrics;
import com.epam.gymcrm.dao.TrainingSearchCriteria;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.TrainingType;
import org.springframework.beans.factory.annotation.Autowired;
import com.epam.gymcrm.services.AuthenticationService;
import com.epam.gymcrm.services.Credentials;
import com.epam.gymcrm.services.NewTrainingRequest;
import com.epam.gymcrm.services.TraineeService;
import com.epam.gymcrm.services.TrainerService;
import com.epam.gymcrm.services.TrainingService;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Unified facade for Gym CRM operations. Except for profile creation, all operations require
 * caller Credentials and delegate authentication to the service layer.
 */
@Component
public class ApplicationFacade {
    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final GymMetrics metrics;
    private AuthenticationService authenticationService;

    public ApplicationFacade(TraineeService traineeService,
                             TrainerService trainerService,
                             TrainingService trainingService,
                             GymMetrics metrics) {
        this.metrics = metrics;
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
    }

    @Autowired
    public void setAuthenticationService(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    // 1, 2: create profiles (no authentication required)
    public Trainer createTrainer(Trainer trainer) {
        Trainer created = trainerService.createTrainer(trainer);
        metrics.trainerRegistered();
        return created;
    }

    public Trainee createTrainee(Trainee trainee) {
        Trainee created = traineeService.createTrainee(trainee);
        metrics.traineeRegistered();
        return created;
    }

    // 3, 4: username and password matching
    public void authenticateTrainee(Credentials credentials) {
        traineeService.authenticate(credentials);
    }

    public void authenticateTrainer(Credentials credentials) {
        trainerService.authenticate(credentials);
    }

    // 5, 6: select by username
    public Trainer selectTrainer(Credentials credentials, String userName) {
        return trainerService.selectTrainerByUserName(credentials, userName);
    }

    public Trainee selectTrainee(Credentials credentials, String userName) {
        return traineeService.selectTraineeByUserName(credentials, userName);
    }

    // 7, 8: change password
    public void changeTraineePassword(Credentials credentials, String newPassword) {
        traineeService.changePassword(credentials, newPassword);
    }

    public void changeTrainerPassword(Credentials credentials, String newPassword) {
        trainerService.changePassword(credentials, newPassword);
    }

    // 9, 10: update profile
    public Trainer updateTrainer(Credentials credentials, Trainer trainer) {
        return trainerService.updateTrainer(credentials, trainer);
    }

    public Trainee updateTrainee(Credentials credentials, Trainee trainee) {
        return traineeService.updateTrainee(credentials, trainee);
    }

    // 11, 12: activate / deactivate (toggles state)
    public boolean toggleTraineeActive(Credentials credentials) {
        return traineeService.toggleActive(credentials);
    }

    public boolean toggleTrainerActive(Credentials credentials) {
        return trainerService.toggleActive(credentials);
    }

    // 13: delete trainee by username
    public void deleteTrainee(Credentials credentials, String userName) {
        traineeService.deleteTrainee(credentials, userName);
    }

    // 14, 15: trainings by criteria
    public List<Training> getTraineeTrainings(Credentials credentials, String userName,
                                              TrainingSearchCriteria criteria) {
        return traineeService.getTrainings(credentials, userName, criteria);
    }

    public List<Training> getTrainerTrainings(Credentials credentials, String userName,
                                              TrainingSearchCriteria criteria) {
        return trainerService.getTrainings(credentials, userName, criteria);
    }

    // 16: add training
    public Training addTraining(Credentials trainerCredentials, NewTrainingRequest request) {
        Training created = trainingService.createTraining(trainerCredentials, request);
        metrics.trainingCreated();
        return created;
    }

    // 17, 18: trainee's trainers
    public List<Trainer> getUnassignedTrainers(Credentials credentials, String traineeUserName) {
        return traineeService.getUnassignedTrainers(credentials, traineeUserName);
    }

    public Set<Trainer> updateTraineeTrainers(Credentials credentials, String traineeUserName,
                                              Collection<String> trainerUserNames) {
        return traineeService.updateTrainersList(credentials, traineeUserName, trainerUserNames);
    }

    // Additional REST operations (role-agnostic login/password, explicit active state, and training types)
    public void login(Credentials credentials) {
        authenticationService.authenticateAny(credentials);
    }

    public void changePassword(Credentials credentials, String newPassword) {
        authenticationService.changePassword(credentials, newPassword);
    }

    public void setTraineeActive(Credentials credentials, String userName, boolean active) {
        traineeService.setActive(credentials, userName, active);
    }

    public void setTrainerActive(Credentials credentials, String userName, boolean active) {
        trainerService.setActive(credentials, userName, active);
    }

    public List<TrainingType> getTrainingTypes() {
        return trainingService.getAllTrainingTypes();
    }
}
