package com.epam.gymcrm.services;

import com.epam.gymcrm.dao.TraineeDao;
import com.epam.gymcrm.dao.TrainerDao;
import com.epam.gymcrm.dao.TrainingDao;
import com.epam.gymcrm.dao.TrainingSearchCriteria;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {

    @Mock private TraineeDao traineeDao;
    @Mock private TrainerDao trainerDao;
    @Mock private TrainingDao trainingDao;
    @Mock private CredentialGenerator credentialGenerator;
    @Mock private AuthenticationService authenticationService;
    @InjectMocks private TraineeService traineeService;

    private final Credentials credentials = new Credentials("Juanes.Gomez", "secret12345");

    private Trainee newTrainee(String first, String last) {
        User user = new User();
        user.setFirstName(first);
        user.setLastName(last);
        Trainee trainee = new Trainee();
        trainee.setUser(user);
        return trainee;
    }

    private Trainee storedTrainee() {
        Trainee trainee = newTrainee("Juanes", "Gomez");
        trainee.getUser().setUserName("Juanes.Gomez");
        trainee.getUser().setPassword("secret12345");
        trainee.getUser().setActive(true);
        ReflectionTestUtils.setField(trainee, "id", 5L);
        return trainee;
    }

    private Trainer storedTrainer(String userName) {
        User user = new User();
        user.setUserName(userName);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        return trainer;
    }

    @Test
    void createTrainee_generatesCredentialsAndSaves() {
        Trainee trainee = newTrainee(" John ", "Doe");
        when(credentialGenerator.generateUniqueUserName("John", "Doe")).thenReturn("John.Doe");
        when(credentialGenerator.generateRandomPassword()).thenReturn("password12");

        Trainee created = traineeService.createTrainee(trainee);

        assertEquals("John.Doe", created.getUser().getUserName());
        assertEquals("password12", created.getUser().getPassword());
        assertEquals("John", created.getUser().getFirstName());
        assertTrue(created.getUser().isActive());
        verify(traineeDao).createTrainee(trainee);
    }

    @Test
    void createTrainee_invalidData_throwsAndDoesNotSave() {
        assertThrows(IllegalArgumentException.class, () -> traineeService.createTrainee(null));
        assertThrows(IllegalArgumentException.class, () -> traineeService.createTrainee(new Trainee()));
        assertThrows(IllegalArgumentException.class, () -> traineeService.createTrainee(newTrainee(" ", "Doe")));
        assertThrows(IllegalArgumentException.class, () -> traineeService.createTrainee(newTrainee("John", null)));
        verifyNoInteractions(traineeDao);
    }

    @Test
    void authenticate_delegatesToAuthenticationService() {
        traineeService.authenticate(credentials);

        verify(authenticationService).authenticateTrainee(credentials);
    }

    @Test
    void failedAuthentication_neverTouchesTheDao() {
        doThrow(new SecurityException("bad")).when(authenticationService).authenticateTrainee(credentials);

        assertThrows(SecurityException.class, () -> traineeService.changePassword(credentials, "newPass12345"));
        assertThrows(SecurityException.class, () -> traineeService.toggleActive(credentials));
        assertThrows(SecurityException.class, () -> traineeService.deleteTrainee(credentials, "Juanes.Gomez"));
        verifyNoInteractions(traineeDao);
    }

    @Test
    void selectTraineeByUserName_found() {
        Trainee stored = storedTrainee();
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.of(stored));

        assertSame(stored, traineeService.selectTraineeByUserName(credentials, "Juanes.Gomez"));
        verify(authenticationService).authenticateTrainee(credentials);
    }

    @Test
    void selectTraineeByUserName_notFound_throws() {
        when(traineeDao.findByUserName("ghost")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> traineeService.selectTraineeByUserName(credentials, "ghost"));
    }

    @Test
    void changePassword_updatesThePassword() {
        Trainee stored = storedTrainee();
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.of(stored));

        traineeService.changePassword(credentials, "newPass12345");

        assertEquals("newPass12345", stored.getUser().getPassword());
    }

    @Test
    void changePassword_blank_throws() {
        assertThrows(IllegalArgumentException.class, () -> traineeService.changePassword(credentials, " "));
        assertThrows(IllegalArgumentException.class, () -> traineeService.changePassword(credentials, null));
        verifyNoInteractions(traineeDao);
    }

    @Test
    void updateTrainee_changesProfileButKeepsUsernameAndPassword() {
        Trainee stored = storedTrainee();
        Trainee data = newTrainee("Augusta", "King");
        data.getUser().setActive(false);
        data.setDateOfBirth(LocalDate.of(1990, 5, 1));
        data.setAddress("New street");
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.of(stored));
        when(traineeDao.updateTrainee(stored)).thenReturn(stored);

        Trainee updated = traineeService.updateTrainee(credentials, data);

        assertEquals("Augusta", updated.getUser().getFirstName());
        assertEquals("King", updated.getUser().getLastName());
        assertEquals(LocalDate.of(1990, 5, 1), updated.getDateOfBirth());
        assertEquals("New street", updated.getAddress());
        assertEquals("Juanes.Gomez", updated.getUser().getUserName());
        assertEquals("secret12345", updated.getUser().getPassword());
        assertFalse(updated.getUser().isActive());
    }

    @Test
    void updateTrainee_invalidData_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> traineeService.updateTrainee(credentials, newTrainee("", "King")));
        verifyNoInteractions(traineeDao);
    }

    @Test
    void toggleActive_invertsTheStateEachCall() {
        Trainee stored = storedTrainee();
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.of(stored));

        assertFalse(traineeService.toggleActive(credentials));
        assertTrue(traineeService.toggleActive(credentials));
    }

    @Test
    void setActive_isNotIdempotent() {
        Trainee stored = storedTrainee();
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.of(stored));

        assertThrows(IllegalStateException.class,
                () -> traineeService.setActive(credentials, "Juanes.Gomez", true));

        traineeService.setActive(credentials, "Juanes.Gomez", false);
        assertFalse(stored.getUser().isActive());

        assertThrows(IllegalStateException.class,
                () -> traineeService.setActive(credentials, "Juanes.Gomez", false));
    }

    @Test
    void deleteTrainee_deletesById() {
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.of(storedTrainee()));

        traineeService.deleteTrainee(credentials, "Juanes.Gomez");

        verify(traineeDao).deleteTrainee(5L);
    }

    @Test
    void deleteTrainee_notFound_throws() {
        when(traineeDao.findByUserName("ghost")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> traineeService.deleteTrainee(credentials, "ghost"));
        verify(traineeDao, never()).deleteTrainee(any());
    }

    @Test
    void getTrainings_delegatesToTheDaoWithTheCriteria() {
        TrainingSearchCriteria criteria = new TrainingSearchCriteria(null, null, "Morgan", "YOGA");
        List<Training> trainings = List.of(new Training());
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.of(storedTrainee()));
        when(trainingDao.findByTraineeUserName("Juanes.Gomez", criteria)).thenReturn(trainings);

        assertEquals(trainings, traineeService.getTrainings(credentials, "Juanes.Gomez", criteria));
    }

    @Test
    void getUnassignedTrainers_delegatesToTheDao() {
        List<Trainer> trainers = List.of(storedTrainer("Morgan.Lee"));
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.of(storedTrainee()));
        when(trainerDao.findNotAssignedToTrainee("Juanes.Gomez")).thenReturn(trainers);

        assertEquals(trainers, traineeService.getUnassignedTrainers(credentials, "Juanes.Gomez"));
    }

    @Test
    void updateTrainersList_replacesTheTrainers() {
        Trainee stored = storedTrainee();
        stored.getTrainers().add(storedTrainer("Old.Trainer"));
        Trainer newTrainer = storedTrainer("Morgan.Lee");
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.of(stored));
        when(trainerDao.findByUserNames(Set.of("Morgan.Lee"))).thenReturn(List.of(newTrainer));

        Set<Trainer> result = traineeService.updateTrainersList(credentials, "Juanes.Gomez", List.of("Morgan.Lee"));

        assertEquals(Set.of(newTrainer), result);
        assertEquals(Set.of(newTrainer), stored.getTrainers());
    }

    @Test
    void updateTrainersList_unknownTrainer_throwsAndKeepsTheCurrentOnes() {
        Trainee stored = storedTrainee();
        Trainer current = storedTrainer("Old.Trainer");
        stored.getTrainers().add(current);
        when(traineeDao.findByUserName("Juanes.Gomez")).thenReturn(Optional.of(stored));
        when(trainerDao.findByUserNames(Set.of("Morgan.Lee", "ghost"))).thenReturn(List.of(storedTrainer("Morgan.Lee")));

        assertThrows(IllegalArgumentException.class,
                () -> traineeService.updateTrainersList(credentials, "Juanes.Gomez", List.of("Morgan.Lee", "ghost")));
        assertEquals(Set.of(current), stored.getTrainers());
    }

    @Test
    void selectTraineeById_foundAndNotFound() {
        Trainee stored = storedTrainee();
        when(traineeDao.findById(5L)).thenReturn(Optional.of(stored));
        when(traineeDao.findById(9L)).thenReturn(Optional.empty());

        assertSame(stored, traineeService.selectTrainee(5L));
        assertThrows(IllegalArgumentException.class, () -> traineeService.selectTrainee(9L));
    }

    @Test
    void selectAllTrainees_delegatesToTheDao() {
        List<Trainee> all = List.of(storedTrainee());
        when(traineeDao.findAll()).thenReturn(all);

        assertEquals(all, traineeService.selectAllTrainees());
    }
}
