package com.epam.gymcrm.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.epam.gymcrm.dao.TraineeDao;
import com.epam.gymcrm.dao.TrainerDao;
import com.epam.gymcrm.dao.TrainingDao;
import com.epam.gymcrm.dao.TrainingSearchCriteria;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.User;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class TraineeService {
    private static final Logger LOGGER = LoggerFactory.getLogger(TraineeService.class);
    private TraineeDao traineeDao;
    private TrainerDao trainerDao;
    private TrainingDao trainingDao;
    private CredentialGenerator credentialGenerator;
    private AuthenticationService authenticationService;

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Autowired
    public void setCredentialGenerator(CredentialGenerator credentialGenerator) {
        this.credentialGenerator = credentialGenerator;
    }

    @Autowired
    public void setAuthenticationService(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    // 2. Create Trainee profile (no authentication required)
    @Transactional
    public Trainee createTrainee(Trainee trainee) {
        validateTrainee(trainee);
        User user = trainee.getUser();
        user.setFirstName(user.getFirstName().trim());
        user.setLastName(user.getLastName().trim());
        user.setActive(true);
        user.setUserName(credentialGenerator.generateUniqueUserName(user.getFirstName(), user.getLastName()));
        user.setPassword(credentialGenerator.generateRandomPassword());
        traineeDao.createTrainee(trainee);
        LOGGER.info("Trainee created: id={}, username={}", trainee.getId(), user.getUserName());
        return trainee;
    }

    // 3. Trainee username and password matching
    @Transactional(readOnly = true)
    public void authenticate(Credentials credentials) {
        authenticationService.authenticateTrainee(credentials);
    }

    // 6. Select Trainee profile by username
    @Transactional(readOnly = true)
    public Trainee selectTraineeByUserName(Credentials credentials, String userName) {
        authenticationService.authenticateTrainee(credentials);
        Trainee trainee = findByUserName(userName);
        LOGGER.debug("Trainee selected: username={}", userName);
        return trainee;
    }

    // 7. Trainee password change
    @Transactional
    public void changePassword(Credentials credentials, String newPassword) {
        authenticationService.authenticateTrainee(credentials);
        if (newPassword == null || newPassword.isBlank()) {
            LOGGER.warn("Password change rejected for trainee {}: empty password", credentials.userName());
            throw new IllegalArgumentException("New password is required");
        }
        findByUserName(credentials.userName()).getUser().setPassword(newPassword);
        LOGGER.info("Password changed for trainee {}", credentials.userName());
    }

    // 10. Update trainee profile
    @Transactional
    public Trainee updateTrainee(Credentials credentials, Trainee data) {
        authenticationService.authenticateTrainee(credentials);
        validateTrainee(data);
        // With Hibernate, modifying the managed entity triggers the UPDATE on commit
        Trainee existing = findByUserName(credentials.userName());
        existing.getUser().setFirstName(data.getUser().getFirstName().trim());
        existing.getUser().setLastName(data.getUser().getLastName().trim());
        existing.getUser().setActive(data.getUser().isActive());
        existing.setDateOfBirth(data.getDateOfBirth());
        existing.setAddress(data.getAddress());
        LOGGER.debug("Updating trainee {}", credentials.userName());
        return traineeDao.updateTrainee(existing);
    }

    // 11. Activate/De-activate trainee (non-idempotent: each call toggles the state)
    @Transactional
    public boolean toggleActive(Credentials credentials) {
        authenticationService.authenticateTrainee(credentials);
        User user = findByUserName(credentials.userName()).getUser();
        user.setActive(!user.isActive());
        LOGGER.info("Trainee {} active={}", user.getUserName(), user.isActive());
        return user.isActive();
    }

    // Activate/De-activate with explicit state (for REST PATCH, non-idempotent)
    @Transactional
    public void setActive(Credentials credentials, String userName, boolean active) {
        authenticationService.authenticateTrainee(credentials);
        User user = findByUserName(userName).getUser();
        if (user.isActive() == active) {
            String state = active ? "active" : "inactive";
            LOGGER.warn("Trainee {} is already {}", user.getUserName(), state);
            throw new IllegalStateException("Trainee " + user.getUserName() + " is already " + state);
        }
        user.setActive(active);
        LOGGER.info("Trainee {} active={}", user.getUserName(), user.isActive());
    }

    // 13. Delete trainee profile by username (hard delete + cascading trainings)
    @Transactional
    public void deleteTrainee(Credentials credentials, String userName) {
        authenticationService.authenticateTrainee(credentials);
        Trainee trainee = findByUserName(userName);
        traineeDao.deleteTrainee(trainee.getId());
        LOGGER.info("Trainee deleted: username={}", userName);
    }

    // 14. Get Trainee Trainings List by username and criteria
    @Transactional(readOnly = true)
    public List<Training> getTrainings(Credentials credentials, String userName, TrainingSearchCriteria criteria) {
        authenticationService.authenticateTrainee(credentials);
        findByUserName(userName);
        LOGGER.debug("Selecting trainings of trainee {}", userName);
        return trainingDao.findByTraineeUserName(userName, criteria);
    }

    // 17. Get trainers list that are not assigned to the trainee
    @Transactional(readOnly = true)
    public List<Trainer> getUnassignedTrainers(Credentials credentials, String userName) {
        authenticationService.authenticateTrainee(credentials);
        findByUserName(userName);
        return trainerDao.findNotAssignedToTrainee(userName);
    }

    // 18. Update trainee's trainers list
    @Transactional
    public Set<Trainer> updateTrainersList(Credentials credentials, String userName,
                                           Collection<String> trainerUserNames) {
        authenticationService.authenticateTrainee(credentials);
        Trainee trainee = findByUserName(userName);
        Set<String> requested = new HashSet<>(trainerUserNames);
        List<Trainer> found = trainerDao.findByUserNames(requested);
        if (found.size() != requested.size()) {
            LOGGER.warn("Trainers list update rejected for {}: unknown trainers", userName);
            throw new IllegalArgumentException("One or more trainers do not exist");
        }
        trainee.getTrainers().clear();
        trainee.getTrainers().addAll(found);
        LOGGER.info("Trainee {} now has {} trainers", userName, found.size());
        return new HashSet<>(found);
    }

    // Legacy methods kept for backwards compatibility (only the id type changed)
    @Transactional(readOnly = true)
    public Trainee selectTrainee(Long traineeId) {
        Trainee trainee = traineeDao.findById(traineeId).orElseThrow(() -> {
            LOGGER.warn("Trainee with ID: {} not found.", traineeId);
            return new NotFoundException("Trainee with ID: " + traineeId + " not found.");
        });
        LOGGER.debug("Trainee selected: id={}", traineeId);
        return trainee;
    }

    @Transactional(readOnly = true)
    public List<Trainee> selectAllTrainees() {
        LOGGER.debug("Selecting all the trainees.");
        return traineeDao.findAll();
    }

    private Trainee findByUserName(String userName) {
        return traineeDao.findByUserName(userName).orElseThrow(() -> {
            LOGGER.warn("Trainee with username {} not found", userName);
            return new NotFoundException("Trainee with username " + userName + " not found");
        });
    }

    private void validateTrainee(Trainee trainee) {
        if (trainee == null || trainee.getUser() == null
                || isBlank(trainee.getUser().getFirstName()) || isBlank(trainee.getUser().getLastName())) {
            LOGGER.warn("First name and last name are required to save a trainee");
            throw new IllegalArgumentException("First name and last name are required");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
