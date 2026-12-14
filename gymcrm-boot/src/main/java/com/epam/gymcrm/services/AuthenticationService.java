package com.epam.gymcrm.services;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.epam.gymcrm.dao.TraineeDao;
import com.epam.gymcrm.dao.TrainerDao;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.User;

@Service
public class AuthenticationService {
    private static final Logger LOGGER = LoggerFactory.getLogger(AuthenticationService.class);
    private TraineeDao traineeDao;
    private TrainerDao trainerDao;

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Transactional(readOnly = true)
    public void authenticateTrainee(Credentials credentials) {
        LOGGER.debug("Authenticating trainee {}", credentials);
        Optional<User> user = Optional.ofNullable(credentials)
                .map(Credentials::userName)
                .flatMap(traineeDao::findByUserName)
                .map(Trainee::getUser);
        check("trainee", credentials, user);
    }

    @Transactional(readOnly = true)
    public void authenticateTrainer(Credentials credentials) {
        LOGGER.debug("Authenticating trainer {}", credentials);
        Optional<User> user = Optional.ofNullable(credentials)
                .map(Credentials::userName)
                .flatMap(trainerDao::findByUserName)
                .map(Trainer::getUser);
        check("trainer", credentials, user);
    }

    @Transactional(readOnly = true)
    public void authenticateAny(Credentials credentials) {
        LOGGER.debug("Authenticating user {}", credentials);
        Optional<User> user = findAnyUser(credentials);
        check("user", credentials, user);
    }

    @Transactional
    public void changePassword(Credentials credentials, String newPassword) {
        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("New password cannot be blank");
        }
        Optional<User> user = findAnyUser(credentials);
        check("user", credentials, user);
        user.get().setPassword(newPassword);
        LOGGER.info("Password changed for user {}", credentials.userName());
    }

    private Optional<User> findAnyUser(Credentials credentials) {
        return Optional.ofNullable(credentials)
                .map(Credentials::userName)
                .flatMap(userName -> traineeDao.findByUserName(userName).map(Trainee::getUser)
                        .or(() -> trainerDao.findByUserName(userName).map(Trainer::getUser)));
    }

    private void check(String role, Credentials credentials, Optional<User> user) {
        boolean valid = credentials != null && credentials.password() != null
                && user.map(u -> credentials.password().equals(u.getPassword())).orElse(false);
        if (!valid) {
            // Generic message avoids revealing whether the username or password failed
            LOGGER.warn("Authentication failed for {} {}", role, credentials);
            throw new SecurityException("Invalid username or password");
        }
        LOGGER.debug("Authenticated {} {}", role, credentials);
    }
}
