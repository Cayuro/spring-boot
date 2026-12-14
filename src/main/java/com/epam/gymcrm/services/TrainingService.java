package com.epam.gymcrm.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.epam.gymcrm.dao.TraineeDao;
import com.epam.gymcrm.dao.TrainerDao;
import com.epam.gymcrm.dao.TrainingDao;
import com.epam.gymcrm.dao.TrainingTypeDao;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.TrainingType;

import java.util.List;

@Service
public class TrainingService {
    private static final Logger LOGGER = LoggerFactory.getLogger(TrainingService.class);
    private TrainingDao trainingDao;
    private TraineeDao traineeDao;
    private TrainerDao trainerDao;
    private TrainingTypeDao trainingTypeDao;
    private AuthenticationService authenticationService;

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTrainingTypeDao(TrainingTypeDao trainingTypeDao) {
        this.trainingTypeDao = trainingTypeDao;
    }

    @Autowired
    public void setAuthenticationService(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    // 16. Add training: lo registra el trainer autenticado con uno de sus trainees
    @Transactional
    public Training createTraining(Credentials trainerCredentials, NewTrainingRequest request) {
        authenticationService.authenticateTrainer(trainerCredentials);
        validateRequest(request);
        Trainer trainer = trainerDao.findByUserName(trainerCredentials.userName())
                .orElseThrow(() -> {
                    LOGGER.warn("Trainer {} not found", trainerCredentials.userName());
                    return new NotFoundException("Trainer not found");
                });
        Trainee trainee = traineeDao.findByUserName(request.traineeUserName())
                .orElseThrow(() -> {
                    LOGGER.warn("Trainee {} not found", request.traineeUserName());
                    return new NotFoundException(
                            "Trainee with username " + request.traineeUserName() + " not found");
                });
        TrainingType type = trainingTypeDao.findByName(request.trainingTypeName())
                .orElseThrow(() -> {
                    LOGGER.warn("Unknown training type: {}", request.trainingTypeName());
                    return new IllegalArgumentException(
                            "Training type " + request.trainingTypeName() + " does not exist");
                });

        Training training = new Training();
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingName(request.trainingName().trim());
        training.setTrainingType(type);
        training.setTrainingDate(request.trainingDate());
        training.setTrainingDuration(request.trainingDuration());
        trainee.getTrainings().add(training);
        trainingDao.create(training);
        LOGGER.debug("Training created: id={}", training.getId());
        return training;
    }

    // Métodos de la base anterior, sin cambios de firma salvo el tipo del id
    @Transactional(readOnly = true)
    public Training selectTraining(Long trainingId) {
        Training selected = trainingDao.findById(trainingId).orElseThrow(() -> {
            LOGGER.warn("Training {} not found", trainingId);
            return new IllegalArgumentException("Training with ID: " + trainingId + " not found.");
        });
        LOGGER.debug("Training selected: id={}", trainingId);
        return selected;
    }

    @Transactional(readOnly = true)
    public List<Training> selectAllTrainings() {
        LOGGER.debug("Selecting all the trainings.");
        return trainingDao.findAll();
    }

    @Transactional(readOnly = true)
    public List<TrainingType> getAllTrainingTypes() {
        LOGGER.debug("Selecting all training types.");
        return trainingTypeDao.findAll();
    }

    private void validateRequest(NewTrainingRequest request) {
        if (request == null) {
            LOGGER.warn("Training request is null");
            throw new IllegalArgumentException("Training musn't be null.");
        }
        if (request.trainingName() == null || request.trainingName().isBlank()) {
            LOGGER.warn("Training name is null or blank");
            throw new IllegalArgumentException("Training name cannot be null or blank.");
        }
        if (request.traineeUserName() == null || request.traineeUserName().isBlank()) {
            LOGGER.warn("Trainee username is null or blank");
            throw new IllegalArgumentException("Trainee username is required.");
        }
        if (request.trainingTypeName() == null || request.trainingTypeName().isBlank()) {
            LOGGER.warn("Training type is null or blank");
            throw new IllegalArgumentException("Training type is required");
        }
        if (request.trainingDate() == null) {
            LOGGER.warn("Training date is null");
            throw new IllegalArgumentException("Training date is required.");
        }
        if (request.trainingDuration() <= 0) {
            LOGGER.warn("Invalid training duration: {}", request.trainingDuration());
            throw new IllegalArgumentException("Training duration must be a greater than zero.");
        }
    }
}
