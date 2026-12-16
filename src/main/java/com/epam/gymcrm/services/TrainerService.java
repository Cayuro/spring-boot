package com.epam.gymcrm.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.epam.gymcrm.dao.TrainerDao;
import com.epam.gymcrm.dao.TrainingDao;
import com.epam.gymcrm.dao.TrainingSearchCriteria;
import com.epam.gymcrm.dao.TrainingTypeDao;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.TrainingType;
import com.epam.gymcrm.models.User;

import java.util.List;

@Service
public class TrainerService {
    private static final Logger LOGGER = LoggerFactory.getLogger(TrainerService.class);
    private TrainerDao trainerDao;
    private TrainingDao trainingDao;
    private TrainingTypeDao trainingTypeDao;
    private CredentialGenerator credentialGenerator;
    private AuthenticationService authenticationService;

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Autowired
    public void setTrainingTypeDao(TrainingTypeDao trainingTypeDao) {
        this.trainingTypeDao = trainingTypeDao;
    }

    @Autowired
    public void setCredentialGenerator(CredentialGenerator credentialGenerator) {
        this.credentialGenerator = credentialGenerator;
    }

    @Autowired
    public void setAuthenticationService(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    // 1. Create Trainer profile (no authentication required)
    @Transactional
    public Trainer createTrainer(Trainer trainer) {
        validateTrainer(trainer);
        User user = trainer.getUser();
        user.setFirstName(user.getFirstName().trim());
        user.setLastName(user.getLastName().trim());
        user.setActive(true);
        user.setUserName(credentialGenerator.generateUniqueUserName(user.getFirstName(), user.getLastName()));
        user.setPassword(credentialGenerator.generateRandomPassword());
        // Specialization must be an existing catalog row, not a transient object
        trainer.setSpecialization(findTrainingType(trainer.getSpecialization().getName()));
        trainerDao.create(trainer);
        LOGGER.info("Trainer created: id={}, username={}", trainer.getId(), user.getUserName());
        return trainer;
    }

    // 4. Trainer username and password matching
    @Transactional(readOnly = true)
    public void authenticate(Credentials credentials) {
        authenticationService.authenticateTrainer(credentials);
    }

    // 5. Select Trainer profile by username
    @Transactional(readOnly = true)
    public Trainer selectTrainerByUserName(Credentials credentials, String userName) {
        authenticationService.authenticateTrainer(credentials);
        Trainer trainer = findByUserName(userName);
        LOGGER.debug("Trainer selected: username={}", userName);
        return trainer;
    }

    // 8. Trainer password change
    @Transactional
    public void changePassword(Credentials credentials, String newPassword) {
        authenticationService.authenticateTrainer(credentials);
        if (newPassword == null || newPassword.isBlank()) {
            LOGGER.warn("Password change rejected for trainer {}: empty password", credentials.userName());
            throw new IllegalArgumentException("New password is required");
        }
        findByUserName(credentials.userName()).getUser().setPassword(newPassword);
        LOGGER.info("Password changed for trainer {}", credentials.userName());
    }

    // 9. Update trainer profile (specialization and username are read-only)
    @Transactional
    public Trainer updateTrainer(Credentials credentials, Trainer data) {
        authenticationService.authenticateTrainer(credentials);
        validateTrainerForUpdate(data);
        Trainer existing = findByUserName(credentials.userName());
        existing.getUser().setFirstName(data.getUser().getFirstName().trim());
        existing.getUser().setLastName(data.getUser().getLastName().trim());
        existing.getUser().setActive(data.getUser().isActive());
        LOGGER.debug("Updating trainer {}", credentials.userName());
        return trainerDao.update(existing);
    }

    // 12. Activate/De-activate trainer (non-idempotent: each call toggles the state)
    @Transactional
    public boolean toggleActive(Credentials credentials) {
        authenticationService.authenticateTrainer(credentials);
        User user = findByUserName(credentials.userName()).getUser();
        user.setActive(!user.isActive());
        LOGGER.info("Trainer {} active={}", user.getUserName(), user.isActive());
        return user.isActive();
    }

    // Activate/De-activate with explicit state (for REST PATCH, non-idempotent)
    @Transactional
    public void setActive(Credentials credentials, String userName, boolean active) {
        authenticationService.authenticateTrainer(credentials);
        User user = findByUserName(userName).getUser();
        if (user.isActive() == active) {
            String state = active ? "active" : "inactive";
            LOGGER.warn("Trainer {} is already {}", user.getUserName(), state);
            throw new IllegalStateException("Trainer " + user.getUserName() + " is already " + state);
        }
        user.setActive(active);
        LOGGER.info("Trainer {} active={}", user.getUserName(), user.isActive());
    }

    // 15. Get Trainer Trainings List by username and criteria
    @Transactional(readOnly = true)
    public List<Training> getTrainings(Credentials credentials, String userName, TrainingSearchCriteria criteria) {
        authenticationService.authenticateTrainer(credentials);
        findByUserName(userName);
        LOGGER.debug("Selecting trainings of trainer {}", userName);
        return trainingDao.findByTrainerUserName(userName, criteria);
    }

    // Legacy methods kept for backwards compatibility (only the id type changed)
    @Transactional(readOnly = true)
    public Trainer selectTrainer(Long trainerId) {
        Trainer trainer = trainerDao.findById(trainerId).orElseThrow(() -> {
            LOGGER.warn("Trainer {} not found", trainerId);
            return new IllegalArgumentException("Trainer with ID: " + trainerId + " not found.");
        });
        LOGGER.debug("Trainer selected: id={}", trainerId);
        return trainer;
    }

    @Transactional(readOnly = true)
    public List<Trainer> selectAllTrainers() {
        LOGGER.debug("Selecting all the trainers.");
        return trainerDao.findAll();
    }

    private Trainer findByUserName(String userName) {
        return trainerDao.findByUserName(userName).orElseThrow(() -> {
            LOGGER.warn("Trainer with username {} not found", userName);
            return new NotFoundException("Trainer with username " + userName + " not found");
        });
    }

    private TrainingType findTrainingType(String name) {
        return trainingTypeDao.findByName(name).orElseThrow(() -> {
            LOGGER.warn("Unknown training type: {}", name);
            return new IllegalArgumentException("Training type " + name + " does not exist");
        });
    }

    private void validateTrainer(Trainer trainer) {
        validateTrainerForUpdate(trainer);
        if (trainer.getSpecialization() == null || isBlank(trainer.getSpecialization().getName())) {
            LOGGER.warn("Specialization is required to save a trainer");
            throw new IllegalArgumentException("Specialization is required");
        }
    }

    private void validateTrainerForUpdate(Trainer trainer) {
        if (trainer == null || trainer.getUser() == null) {
            LOGGER.warn("Trainer cannot be null");
            throw new IllegalArgumentException("Trainer cannot be null");
        }
        User user = trainer.getUser();
        if (isBlank(user.getFirstName()) || isBlank(user.getLastName())) {
            LOGGER.warn("First name and last name are required to save a trainer");
            throw new IllegalArgumentException("Last name and first name are required");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
