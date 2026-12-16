package com.epam.gymcrm.services;

import com.epam.gymcrm.dao.TrainerDao;
import com.epam.gymcrm.dao.TrainingDao;
import com.epam.gymcrm.dao.TrainingSearchCriteria;
import com.epam.gymcrm.dao.TrainingTypeDao;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.TrainingType;
import com.epam.gymcrm.models.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    @Mock private TrainerDao trainerDao;
    @Mock private TrainingDao trainingDao;
    @Mock private TrainingTypeDao trainingTypeDao;
    @Mock private CredentialGenerator credentialGenerator;
    @Mock private AuthenticationService authenticationService;
    @InjectMocks private TrainerService trainerService;

    private final Credentials credentials = new Credentials("Morgan.Lee", "secret12345");

    private Trainer newTrainer(String first, String last, String specialization) {
        User user = new User();
        user.setFirstName(first);
        user.setLastName(last);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        if (specialization != null) {
            trainer.setSpecialization(new TrainingType(specialization));
        }
        return trainer;
    }

    private Trainer storedTrainer() {
        Trainer trainer = newTrainer("Morgan", "Lee", "STRENGTH");
        trainer.getUser().setUserName("Morgan.Lee");
        trainer.getUser().setPassword("secret12345");
        trainer.getUser().setActive(true);
        ReflectionTestUtils.setField(trainer, "id", 3L);
        return trainer;
    }

    @Test
    void createTrainer_generatesCredentialsResolvesSpecializationAndSaves() {
        Trainer trainer = newTrainer("Morgan", "Lee", "YOGA");
        TrainingType yoga = new TrainingType("YOGA");
        when(credentialGenerator.generateUniqueUserName("Morgan", "Lee")).thenReturn("Morgan.Lee1");
        when(credentialGenerator.generateRandomPassword()).thenReturn("password12");
        when(trainingTypeDao.findByName("YOGA")).thenReturn(Optional.of(yoga));

        Trainer created = trainerService.createTrainer(trainer);

        assertEquals("Morgan.Lee1", created.getUser().getUserName());
        assertEquals("password12", created.getUser().getPassword());
        assertTrue(created.getUser().isActive());
        assertSame(yoga, created.getSpecialization());
        verify(trainerDao).create(trainer);
    }

    @Test
    void createTrainer_invalidData_throwsAndDoesNotSave() {
        assertThrows(IllegalArgumentException.class, () -> trainerService.createTrainer(null));
        assertThrows(IllegalArgumentException.class, () -> trainerService.createTrainer(new Trainer()));
        assertThrows(IllegalArgumentException.class, () -> trainerService.createTrainer(newTrainer("", "Lee", "YOGA")));
        assertThrows(IllegalArgumentException.class, () -> trainerService.createTrainer(newTrainer("Morgan", " ", "YOGA")));
        assertThrows(IllegalArgumentException.class, () -> trainerService.createTrainer(newTrainer("Morgan", "Lee", null)));
        verifyNoInteractions(trainerDao);
    }

    @Test
    void createTrainer_unknownSpecialization_throwsAndDoesNotSave() {
        when(credentialGenerator.generateUniqueUserName("Morgan", "Lee")).thenReturn("Morgan.Lee");
        when(credentialGenerator.generateRandomPassword()).thenReturn("password12");
        when(trainingTypeDao.findByName("PILATES")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> trainerService.createTrainer(newTrainer("Morgan", "Lee", "PILATES")));
        verify(trainerDao, never()).create(any());
    }

    @Test
    void authenticate_delegatesToAuthenticationService() {
        trainerService.authenticate(credentials);

        verify(authenticationService).authenticateTrainer(credentials);
    }

    @Test
    void failedAuthentication_neverTouchesTheDao() {
        doThrow(new SecurityException("bad")).when(authenticationService).authenticateTrainer(credentials);

        assertThrows(SecurityException.class, () -> trainerService.changePassword(credentials, "newPass12345"));
        assertThrows(SecurityException.class, () -> trainerService.toggleActive(credentials));
        verifyNoInteractions(trainerDao);
    }

    @Test
    void selectTrainerByUserName_foundAndNotFound() {
        Trainer stored = storedTrainer();
        when(trainerDao.findByUserName("Morgan.Lee")).thenReturn(Optional.of(stored));
        when(trainerDao.findByUserName("ghost")).thenReturn(Optional.empty());

        assertSame(stored, trainerService.selectTrainerByUserName(credentials, "Morgan.Lee"));
        assertThrows(IllegalArgumentException.class, () -> trainerService.selectTrainerByUserName(credentials, "ghost"));
    }

    @Test
    void changePassword_updatesTheOwnPassword() {
        Trainer stored = storedTrainer();
        when(trainerDao.findByUserName("Morgan.Lee")).thenReturn(Optional.of(stored));

        trainerService.changePassword(credentials, "newPass12345");

        assertEquals("newPass12345", stored.getUser().getPassword());
    }

    @Test
    void changePassword_blank_throws() {
        assertThrows(IllegalArgumentException.class, () -> trainerService.changePassword(credentials, ""));
        verifyNoInteractions(trainerDao);
    }

    @Test
    void updateTrainer_changesProfileButKeepsUsernameAndSpecialization() {
        Trainer stored = storedTrainer();
        Trainer data = newTrainer("Morgana", "Leigh", "CARDIO");
        data.getUser().setActive(false);
        when(trainerDao.findByUserName("Morgan.Lee")).thenReturn(Optional.of(stored));
        when(trainerDao.update(stored)).thenReturn(stored);

        Trainer updated = trainerService.updateTrainer(credentials, data);

        assertEquals("Morgana", updated.getUser().getFirstName());
        assertEquals("Leigh", updated.getUser().getLastName());
        assertEquals("Morgan.Lee", updated.getUser().getUserName());
        assertEquals("STRENGTH", updated.getSpecialization().getName());
        assertFalse(updated.getUser().isActive());
    }

    @Test
    void updateTrainer_invalidData_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> trainerService.updateTrainer(credentials, newTrainer("", "Lee", null)));
        assertThrows(IllegalArgumentException.class,
                () -> trainerService.updateTrainer(credentials, newTrainer("Morgan", " ", null)));
        verifyNoInteractions(trainerDao);
    }

    @Test
    void toggleActive_invertsTheStateEachCall() {
        Trainer stored = storedTrainer();
        when(trainerDao.findByUserName("Morgan.Lee")).thenReturn(Optional.of(stored));

        assertFalse(trainerService.toggleActive(credentials));
        assertTrue(trainerService.toggleActive(credentials));
    }

    @Test
    void setActive_isNotIdempotent() {
        Trainer stored = storedTrainer();
        when(trainerDao.findByUserName("Morgan.Lee")).thenReturn(Optional.of(stored));

        assertThrows(IllegalStateException.class,
                () -> trainerService.setActive(credentials, "Morgan.Lee", true));

        trainerService.setActive(credentials, "Morgan.Lee", false);
        assertFalse(stored.getUser().isActive());

        assertThrows(IllegalStateException.class,
                () -> trainerService.setActive(credentials, "Morgan.Lee", false));
    }

    @Test
    void getTrainings_delegatesToTheDaoWithTheCriteria() {
        TrainingSearchCriteria criteria = new TrainingSearchCriteria(null, null, "Juanes", null);
        List<Training> trainings = List.of(new Training());
        when(trainerDao.findByUserName("Morgan.Lee")).thenReturn(Optional.of(storedTrainer()));
        when(trainingDao.findByTrainerUserName("Morgan.Lee", criteria)).thenReturn(trainings);

        assertEquals(trainings, trainerService.getTrainings(credentials, "Morgan.Lee", criteria));
    }

    @Test
    void selectTrainerById_foundAndNotFound() {
        Trainer stored = storedTrainer();
        when(trainerDao.findById(3L)).thenReturn(Optional.of(stored));
        when(trainerDao.findById(9L)).thenReturn(Optional.empty());

        assertSame(stored, trainerService.selectTrainer(3L));
        assertThrows(IllegalArgumentException.class, () -> trainerService.selectTrainer(9L));
    }

    @Test
    void selectAllTrainers_delegatesToTheDao() {
        List<Trainer> all = List.of(storedTrainer());
        when(trainerDao.findAll()).thenReturn(all);

        assertEquals(all, trainerService.selectAllTrainers());
    }
}
