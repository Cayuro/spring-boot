package com.epam.gymcrm.dao;

import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.TrainingType;
import com.epam.gymcrm.models.User;

import java.time.LocalDate;

/**
 * Fabrica de entidades para los tests de DAO. Los DAOs NO generan username ni password
 * (eso lo hace el servicio), asi que aqui se los damos a mano.
 */
final class TestData {

    private TestData() {
    }

    static User user(String firstName, String lastName, String userName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setUserName(userName);
        user.setPassword("password12");
        user.setActive(true);
        return user;
    }

    static Trainee trainee(String firstName, String lastName, String userName) {
        Trainee trainee = new Trainee();
        trainee.setUser(user(firstName, lastName, userName));
        return trainee;
    }

    static Trainer trainer(String firstName, String lastName, String userName, TrainingType specialization) {
        Trainer trainer = new Trainer();
        trainer.setUser(user(firstName, lastName, userName));
        trainer.setSpecialization(specialization);
        return trainer;
    }

    static Training training(Trainee trainee, Trainer trainer, TrainingType type,
                             String name, LocalDate date, int duration) {
        Training training = new Training();
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingType(type);
        training.setTrainingName(name);
        training.setTrainingDate(date);
        training.setTrainingDuration(duration);
        return training;
    }
}
