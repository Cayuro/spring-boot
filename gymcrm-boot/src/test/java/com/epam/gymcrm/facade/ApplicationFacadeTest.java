package com.epam.gymcrm.facade;

import com.epam.gymcrm.actuator.GymMetrics;
import com.epam.gymcrm.dao.TrainingSearchCriteria;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.epam.gymcrm.services.Credentials;
import com.epam.gymcrm.services.NewTrainingRequest;
import com.epam.gymcrm.services.TraineeService;
import com.epam.gymcrm.services.TrainerService;
import com.epam.gymcrm.services.TrainingService;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationFacadeTest {

    @Mock private TraineeService traineeService;
    @Mock private TrainerService trainerService;
    @Mock private TrainingService trainingService;
    @Mock private GymMetrics metrics;
    @InjectMocks private ApplicationFacade facade;

    private final Credentials credentials = new Credentials("user", "pass");
    private final TrainingSearchCriteria criteria = new TrainingSearchCriteria(null, null, null, null);

    @Test
    void traineeOperations_delegateToTheService() {
        Trainee trainee = new Trainee();
        when(traineeService.createTrainee(trainee)).thenReturn(trainee);
        when(traineeService.selectTraineeByUserName(credentials, "user")).thenReturn(trainee);
        when(traineeService.updateTrainee(credentials, trainee)).thenReturn(trainee);
        when(traineeService.toggleActive(credentials)).thenReturn(false);
        List<Training> trainings = List.of(new Training());
        when(traineeService.getTrainings(credentials, "user", criteria)).thenReturn(trainings);
        List<Trainer> unassigned = List.of(new Trainer());
        when(traineeService.getUnassignedTrainers(credentials, "user")).thenReturn(unassigned);
        Set<Trainer> assigned = Set.of(new Trainer());
        when(traineeService.updateTrainersList(credentials, "user", List.of("a.b"))).thenReturn(assigned);

        assertSame(trainee, facade.createTrainee(trainee));
        verify(metrics).traineeRegistered();
        facade.authenticateTrainee(credentials);
        assertSame(trainee, facade.selectTrainee(credentials, "user"));
        facade.changeTraineePassword(credentials, "newPass");
        assertSame(trainee, facade.updateTrainee(credentials, trainee));
        assertFalse(facade.toggleTraineeActive(credentials));
        facade.deleteTrainee(credentials, "user");
        assertSame(trainings, facade.getTraineeTrainings(credentials, "user", criteria));
        assertSame(unassigned, facade.getUnassignedTrainers(credentials, "user"));
        assertSame(assigned, facade.updateTraineeTrainers(credentials, "user", List.of("a.b")));

        verify(traineeService).authenticate(credentials);
        verify(traineeService).changePassword(credentials, "newPass");
        verify(traineeService).deleteTrainee(credentials, "user");
    }

    @Test
    void trainerOperations_delegateToTheService() {
        Trainer trainer = new Trainer();
        when(trainerService.createTrainer(trainer)).thenReturn(trainer);
        when(trainerService.selectTrainerByUserName(credentials, "user")).thenReturn(trainer);
        when(trainerService.updateTrainer(credentials, trainer)).thenReturn(trainer);
        when(trainerService.toggleActive(credentials)).thenReturn(true);
        List<Training> trainings = List.of(new Training());
        when(trainerService.getTrainings(credentials, "user", criteria)).thenReturn(trainings);

        assertSame(trainer, facade.createTrainer(trainer));
        verify(metrics).trainerRegistered();
        facade.authenticateTrainer(credentials);
        assertSame(trainer, facade.selectTrainer(credentials, "user"));
        facade.changeTrainerPassword(credentials, "newPass");
        assertSame(trainer, facade.updateTrainer(credentials, trainer));
        assertTrue(facade.toggleTrainerActive(credentials));
        assertSame(trainings, facade.getTrainerTrainings(credentials, "user", criteria));

        verify(trainerService).authenticate(credentials);
        verify(trainerService).changePassword(credentials, "newPass");
    }

    @Test
    void addTraining_delegatesToTheTrainingService() {
        NewTrainingRequest request = new NewTrainingRequest("a.b", "Basics", "YOGA", LocalDate.now(), 30);
        Training training = new Training();
        when(trainingService.createTraining(credentials, request)).thenReturn(training);

        assertSame(training, facade.addTraining(credentials, request));
        verify(metrics).trainingCreated();
    }
}
