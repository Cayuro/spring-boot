package com.epam.gymcrm.services;

import com.epam.gymcrm.dao.TraineeDao;
import com.epam.gymcrm.dao.TrainerDao;
import com.epam.gymcrm.dao.TrainingDao;
import com.epam.gymcrm.dao.TrainingTypeDao;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.TrainingType;
import com.epam.gymcrm.models.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {

    @Mock private TrainingDao trainingDao;
    @Mock private TraineeDao traineeDao;
    @Mock private TrainerDao trainerDao;
    @Mock private TrainingTypeDao trainingTypeDao;
    @Mock private AuthenticationService authenticationService;
    @InjectMocks private TrainingService trainingService;

    private final Credentials trainerCredentials = new Credentials("Morgan.Lee", "secret12345");

    private NewTrainingRequest validRequest() {
        return new NewTrainingRequest("Juanes.Gomez", "  Strength Basics ", "STRENGTH", LocalDate.of(2026, 1, 15), 60);
    }

    private Trainer trainer() {
        Trainer trainer = new Trainer();
        trainer.setUser(new User());
        return trainer;
    }

    @Test
    void createTraining_buildsTheTrainingFromTheRequestAndSavesIt() {
        Trainer trainer = trainer();
        Trainee trainee = new Trainee();
        TrainingType type = new TrainingType("STRENGTH");
        when(trainerDao.findByUserName("Morgan.Lee")).thenReturn(Optional.of(trainer));
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.of(trainee));
        when(trainingTypeDao.findByName("STRENGTH")).thenReturn(Optional.of(type));

        Training training = trainingService.createTraining(trainerCredentials, validRequest());

        assertSame(trainer, training.getTrainer());
        assertSame(trainee, training.getTrainee());
        assertSame(type, training.getTrainingType());
        assertEquals("Strength Basics", training.getTrainingName());
        assertEquals(LocalDate.of(2026, 1, 15), training.getTrainingDate());
        assertEquals(60, training.getTrainingDuration());
        verify(authenticationService).authenticateTrainer(trainerCredentials);
        verify(trainingDao).create(training);
    }

    @Test
    void createTraining_failedAuthentication_savesNothing() {
        doThrow(new SecurityException("bad")).when(authenticationService).authenticateTrainer(trainerCredentials);

        assertThrows(SecurityException.class, () -> trainingService.createTraining(trainerCredentials, validRequest()));
        verifyNoInteractions(trainingDao, traineeDao, trainerDao, trainingTypeDao);
    }

    @Test
    void createTraining_invalidRequest_throwsAndDoesNotSave() {
        List<NewTrainingRequest> invalid = List.of(
                new NewTrainingRequest("Juanes.Gomez", " ", "STRENGTH", LocalDate.now(), 60),
                new NewTrainingRequest(" ", "Basics", "STRENGTH", LocalDate.now(), 60),
                new NewTrainingRequest("Juanes.Gomez", "Basics", null, LocalDate.now(), 60),
                new NewTrainingRequest("Juanes.Gomez", "Basics", "STRENGTH", null, 60),
                new NewTrainingRequest("Juanes.Gomez", "Basics", "STRENGTH", LocalDate.now(), 0),
                new NewTrainingRequest("Juanes.Gomez", "Basics", "STRENGTH", LocalDate.now(), -5));

        for (NewTrainingRequest request : invalid) {
            assertThrows(IllegalArgumentException.class,
                    () -> trainingService.createTraining(trainerCredentials, request));
        }
        assertThrows(IllegalArgumentException.class, () -> trainingService.createTraining(trainerCredentials, null));
        verifyNoInteractions(trainingDao);
    }

    @Test
    void createTraining_unknownTrainee_throws() {
        when(trainerDao.findByUserName("Morgan.Lee")).thenReturn(Optional.of(trainer()));
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> trainingService.createTraining(trainerCredentials, validRequest()));
        verify(trainingDao, never()).create(any());
    }

    @Test
    void createTraining_unknownTrainer_throws() {
        when(trainerDao.findByUserName("Morgan.Lee")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> trainingService.createTraining(trainerCredentials, validRequest()));
        verify(trainingDao, never()).create(any());
    }

    @Test
    void createTraining_unknownTrainingType_throws() {
        when(trainerDao.findByUserName("Morgan.Lee")).thenReturn(Optional.of(trainer()));
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.of(new Trainee()));
        when(trainingTypeDao.findByName("STRENGTH")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> trainingService.createTraining(trainerCredentials, validRequest()));
        verify(trainingDao, never()).create(any());
    }

    @Test
    void selectTraining_foundAndNotFound() {
        Training training = new Training();
        when(trainingDao.findById(1L)).thenReturn(Optional.of(training));
        when(trainingDao.findById(2L)).thenReturn(Optional.empty());

        assertSame(training, trainingService.selectTraining(1L));
        assertThrows(IllegalArgumentException.class, () -> trainingService.selectTraining(2L));
    }

    @Test
    void selectAllTrainings_delegatesToTheDao() {
        List<Training> all = List.of(new Training());
        when(trainingDao.findAll()).thenReturn(all);

        assertEquals(all, trainingService.selectAllTrainings());
    }
}
