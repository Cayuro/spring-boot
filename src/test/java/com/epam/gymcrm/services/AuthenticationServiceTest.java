package com.epam.gymcrm.services;

import com.epam.gymcrm.dao.TraineeDao;
import com.epam.gymcrm.dao.TrainerDao;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock private TraineeDao traineeDao;
    @Mock private TrainerDao trainerDao;
    @InjectMocks private AuthenticationService service;

    private User user() {
        User user = new User();
        user.setUserName("Ada.Lovelace");
        user.setPassword("secret12345");
        return user;
    }

    private Trainee traineeWithUser() {
        Trainee trainee = new Trainee();
        trainee.setUser(user());
        return trainee;
    }

    private Trainer trainerWithUser() {
        Trainer trainer = new Trainer();
        trainer.setUser(user());
        return trainer;
    }

    @Test
    void authenticateTrainee_correctCredentials_passes() {
        when(traineeDao.findByUserName("Ada.Lovelace")).thenReturn(Optional.of(traineeWithUser()));

        assertDoesNotThrow(() -> service.authenticateTrainee(new Credentials("Ada.Lovelace", "secret12345")));
    }

    @Test
    void authenticateTrainee_wrongPassword_throws() {
        when(traineeDao.findByUserName("Ada.Lovelace")).thenReturn(Optional.of(traineeWithUser()));

        assertThrows(SecurityException.class,
                () -> service.authenticateTrainee(new Credentials("Ada.Lovelace", "wrong")));
    }

    @Test
    void authenticateTrainee_unknownUser_throws() {
        when(traineeDao.findByUserName("ghost")).thenReturn(Optional.empty());

        assertThrows(SecurityException.class, () -> service.authenticateTrainee(new Credentials("ghost", "x")));
    }

    @Test
    void authenticateTrainee_nullPasswordOrNullCredentials_throws() {
        when(traineeDao.findByUserName("Ada.Lovelace")).thenReturn(Optional.of(traineeWithUser()));

        assertThrows(SecurityException.class,
                () -> service.authenticateTrainee(new Credentials("Ada.Lovelace", null)));
        assertThrows(SecurityException.class, () -> service.authenticateTrainee(null));
    }

    @Test
    void authenticateTrainer_correctCredentials_passes() {
        when(trainerDao.findByUserName("Ada.Lovelace")).thenReturn(Optional.of(trainerWithUser()));

        assertDoesNotThrow(() -> service.authenticateTrainer(new Credentials("Ada.Lovelace", "secret12345")));
    }

    @Test
    void authenticateTrainer_userIsNotATrainer_throws() {
        when(trainerDao.findByUserName("Ada.Lovelace")).thenReturn(Optional.empty());

        assertThrows(SecurityException.class,
                () -> service.authenticateTrainer(new Credentials("Ada.Lovelace", "secret12345")));
    }

    @Test
    void authenticateTrainer_nullCredentials_throwsWithoutQueryingTheDatabase() {
        assertThrows(SecurityException.class, () -> service.authenticateTrainer(null));
        verifyNoInteractions(trainerDao);
    }
}
