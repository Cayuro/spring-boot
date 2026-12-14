package com.epam.gymcrm.services;

import com.epam.gymcrm.dao.TrainerDao;
import com.epam.gymcrm.dao.TraineeDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class CredentialGenerator {
    static final int PASSWORD_LENGTH = 10;
    private static final String LOWERCASE = "abcdefghijklmnopqrstuvwxyz";
    private static final String UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String NUMBERS = "0123456789";
    private static final String ALL_CHARS = LOWERCASE + UPPERCASE + NUMBERS;

    private static final Logger LOGGER = LoggerFactory.getLogger(CredentialGenerator.class);

    private final SecureRandom random = new SecureRandom();
    private TrainerDao trainerDao;
    private TraineeDao traineeDao;

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    public String generateUniqueUserName(String firstName, String lastName) {
        String baseUserName = firstName.trim() + "." + lastName.trim();
        String userName = baseUserName;
        int serial = 1;

        while (alreadyExists(userName)) {
            userName = baseUserName + serial;
            serial++;
        }

        LOGGER.debug("Generated unique username: {}", userName, serial);
        return userName;
    }

    public boolean alreadyExists(String userName) {
        return trainerDao.existsByUserName(userName) || traineeDao.existsByUserName(userName);
    }

    public String generateRandomPassword() {
        StringBuilder password = new StringBuilder(PASSWORD_LENGTH);

        for (int i = 0; i < PASSWORD_LENGTH; i++) {
            password.append(getRandomChar(ALL_CHARS));
        }
        return password.toString();
    }
    
    public char getRandomChar(String characters) {
        int index = random.nextInt(characters.length());
        return characters.charAt(index);
    }
}