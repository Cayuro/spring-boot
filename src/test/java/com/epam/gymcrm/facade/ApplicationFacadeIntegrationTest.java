package com.epam.gymcrm.facade;

import com.epam.gymcrm.dao.TrainingSearchCriteria;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.TrainingType;
import com.epam.gymcrm.models.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import com.epam.gymcrm.services.Credentials;
import com.epam.gymcrm.services.NewTrainingRequest;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end integration test against H2 (src/test/resources/application-test.yml): Flyway migrations,
 * Hibernate mappings, queries, and transactions. Each test rolls back on completion.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ApplicationFacadeIntegrationTest {

    private static final TrainingSearchCriteria NO_FILTER = new TrainingSearchCriteria(null, null, null, null);

    @Autowired
    private ApplicationFacade facade;

    private Trainee createTrainee(String first, String last) {
        User user = new User();
        user.setFirstName(first);
        user.setLastName(last);
        Trainee trainee = new Trainee();
        trainee.setUser(user);
        return facade.createTrainee(trainee);
    }

    private Trainer createTrainer(String first, String last, String specialization) {
        User user = new User();
        user.setFirstName(first);
        user.setLastName(last);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(new TrainingType(specialization));
        return facade.createTrainer(trainer);
    }

    private Credentials credentials(Trainee trainee) {
        return new Credentials(trainee.getUser().getUserName(), trainee.getUser().getPassword());
    }

    private Credentials credentials(Trainer trainer) {
        return new Credentials(trainer.getUser().getUserName(), trainer.getUser().getPassword());
    }

    @Test
    void usernamesAreUniqueAcrossTraineesAndTrainers() {
        Trainer trainer = createTrainer("Zoe", "Quintero", "YOGA");
        Trainee trainee = createTrainee("Zoe", "Quintero");
        Trainee another = createTrainee("Zoe", "Quintero");

        assertEquals("Zoe.Quintero", trainer.getUser().getUserName());
        assertEquals("Zoe.Quintero1", trainee.getUser().getUserName());
        assertEquals("Zoe.Quintero2", another.getUser().getUserName());
        assertTrue(trainee.getUser().getPassword().matches("[A-Za-z0-9]{10}"));
        assertTrue(trainee.getUser().isActive());
        assertNotNull(trainee.getId());
    }

    @Test
    void authenticationChecksPasswordAndRole() {
        Trainee trainee = createTrainee("Juanes", "Gomez");
        Trainer trainer = createTrainer("Sebastian", "Bejarano", "STRENGTH");

        assertDoesNotThrow(() -> facade.authenticateTrainee(credentials(trainee)));
        assertDoesNotThrow(() -> facade.authenticateTrainer(credentials(trainer)));
        assertThrows(SecurityException.class, () -> facade.authenticateTrainee(
                new Credentials(trainee.getUser().getUserName(), "wrong")));
        // A trainer is not a trainee, even if the password is valid
        assertThrows(SecurityException.class, () -> facade.authenticateTrainee(credentials(trainer)));
        assertThrows(SecurityException.class, () -> facade.authenticateTrainer(credentials(trainee)));
    }

    @Test
    void selectByUserName_requiresAuthentication() {
        Trainee trainee = createTrainee("Juanes", "Gomez");
        Trainer trainer = createTrainer("Sebastian", "Bejarano", "STRENGTH");

        assertEquals(trainee.getUser().getUserName(),
                facade.selectTrainee(credentials(trainee), trainee.getUser().getUserName()).getUser().getUserName());
        assertEquals(trainer.getUser().getUserName(),
                facade.selectTrainer(credentials(trainer), trainer.getUser().getUserName()).getUser().getUserName());
        assertThrows(SecurityException.class, () -> facade.selectTrainee(
                new Credentials(trainee.getUser().getUserName(), "bad"), trainee.getUser().getUserName()));
        assertThrows(IllegalArgumentException.class,
                () -> facade.selectTrainee(credentials(trainee), "No.Existe"));
    }

    @Test
    void changePassword_invalidatesTheOldOne() {
        Trainee trainee = createTrainee("Juanes", "Gomez");
        Trainer trainer = createTrainer("Sebastian", "Bejarano", "STRENGTH");
        Credentials oldTrainee = credentials(trainee);
        Credentials oldTrainer = credentials(trainer);

        facade.changeTraineePassword(oldTrainee, "NewPassTrainee1");
        facade.changeTrainerPassword(oldTrainer, "NewPassTrainer1");

        assertThrows(SecurityException.class, () -> facade.authenticateTrainee(oldTrainee));
        assertThrows(SecurityException.class, () -> facade.authenticateTrainer(oldTrainer));
        assertDoesNotThrow(() -> facade.authenticateTrainee(
                new Credentials(oldTrainee.userName(), "NewPassTrainee1")));
        assertDoesNotThrow(() -> facade.authenticateTrainer(
                new Credentials(oldTrainer.userName(), "NewPassTrainer1")));
    }

    @Test
    void updateProfiles_keepTheUsername() {
        Trainee trainee = createTrainee("Juanes", "Gomez");
        Trainer trainer = createTrainer("Sebastian", "Bejarano", "STRENGTH");
        String traineeUserName = trainee.getUser().getUserName();
        String trainerUserName = trainer.getUser().getUserName();

        Trainee dataTrainee = new Trainee();
        User traineeUser = new User();
        traineeUser.setFirstName("Augusta");
        traineeUser.setLastName("King");
        dataTrainee.setUser(traineeUser);
        dataTrainee.setDateOfBirth(LocalDate.of(1990, 1, 1));
        dataTrainee.setAddress("Calle 1");
        Trainee updatedTrainee = facade.updateTrainee(credentials(trainee), dataTrainee);

        Trainer dataTrainer = new Trainer();
        User trainerUser = new User();
        trainerUser.setFirstName("Gracie");
        trainerUser.setLastName("Hop");
        dataTrainer.setUser(trainerUser);
        dataTrainer.setSpecialization(new TrainingType("ZUMBA"));
        Trainer updatedTrainer = facade.updateTrainer(credentials(trainer), dataTrainer);

        assertEquals("Augusta", updatedTrainee.getUser().getFirstName());
        assertEquals(LocalDate.of(1990, 1, 1), updatedTrainee.getDateOfBirth());
        assertEquals("Calle 1", updatedTrainee.getAddress());
        assertEquals(traineeUserName, updatedTrainee.getUser().getUserName());
        assertEquals("Gracie", updatedTrainer.getUser().getFirstName());
        assertEquals("STRENGTH", updatedTrainer.getSpecialization().getName());
        assertEquals(trainerUserName, updatedTrainer.getUser().getUserName());
    }

    @Test
    void toggleActive_isNotIdempotent() {
        Trainee trainee = createTrainee("Juanes", "Gomez");
        Trainer trainer = createTrainer("Sebastian", "Bejarano", "STRENGTH");

        assertFalse(facade.toggleTraineeActive(credentials(trainee)));
        assertTrue(facade.toggleTraineeActive(credentials(trainee)));
        assertFalse(facade.toggleTrainerActive(credentials(trainer)));
        assertTrue(facade.toggleTrainerActive(credentials(trainer)));
    }

    @Test
    void trainingsAreFilteredByCriteriaForTraineeAndTrainer() {
        Trainee trainee = createTrainee("Juanes", "Gomez");
        Trainer trainer = createTrainer("Sebastian", "Bejarano", "STRENGTH");
        Credentials traineeCredentials = credentials(trainee);
        Credentials trainerCredentials = credentials(trainer);
        String traineeUserName = trainee.getUser().getUserName();
        String trainerUserName = trainer.getUser().getUserName();
        facade.addTraining(trainerCredentials, new NewTrainingRequest(
                traineeUserName, "Basics", "STRENGTH", LocalDate.of(2026, 1, 10), 60));
        facade.addTraining(trainerCredentials, new NewTrainingRequest(
                traineeUserName, "Flow", "YOGA", LocalDate.of(2026, 3, 10), 45));

        assertEquals(2, facade.getTraineeTrainings(traineeCredentials, traineeUserName, NO_FILTER).size());
        assertEquals(1, facade.getTraineeTrainings(traineeCredentials, traineeUserName,
                new TrainingSearchCriteria(LocalDate.of(2026, 2, 1), null, null, null)).size());
        assertEquals(1, facade.getTraineeTrainings(traineeCredentials, traineeUserName,
                new TrainingSearchCriteria(null, LocalDate.of(2026, 2, 1), null, null)).size());
        List<Training> yoga = facade.getTraineeTrainings(traineeCredentials, traineeUserName,
                new TrainingSearchCriteria(null, null, "sebastian", "YOGA"));
        assertEquals(1, yoga.size());
        assertEquals("Flow", yoga.get(0).getTrainingName());
        assertTrue(facade.getTraineeTrainings(traineeCredentials, traineeUserName,
                new TrainingSearchCriteria(null, null, "Nadie", null)).isEmpty());

        assertEquals(2, facade.getTrainerTrainings(trainerCredentials, trainerUserName, NO_FILTER).size());
        assertEquals(2, facade.getTrainerTrainings(trainerCredentials, trainerUserName,
                new TrainingSearchCriteria(null, null, "Gomez", null)).size());
        assertTrue(facade.getTrainerTrainings(trainerCredentials, trainerUserName,
                new TrainingSearchCriteria(null, null, "Nadie", null)).isEmpty());
    }

    @Test
    void unassignedTrainers_andTrainersListUpdate() {
        Trainee trainee = createTrainee("Juanes", "Gomez");
        Trainer assigned = createTrainer("Alan", "Turing", "YOGA");
        Trainer free = createTrainer("Edsger", "Dijkstra", "CARDIO");
        Credentials credentials = credentials(trainee);
        String traineeUserName = trainee.getUser().getUserName();

        facade.updateTraineeTrainers(credentials, traineeUserName, List.of(assigned.getUser().getUserName()));

        Set<String> unassigned = facade.getUnassignedTrainers(credentials, traineeUserName).stream()
                .map(t -> t.getUser().getUserName()).collect(Collectors.toSet());
        assertTrue(unassigned.contains(free.getUser().getUserName()));
        assertFalse(unassigned.contains(assigned.getUser().getUserName()));

        // Replacing the list makes the previous trainer unassigned again
        facade.updateTraineeTrainers(credentials, traineeUserName, List.of(free.getUser().getUserName()));
        unassigned = facade.getUnassignedTrainers(credentials, traineeUserName).stream()
                .map(t -> t.getUser().getUserName()).collect(Collectors.toSet());
        assertTrue(unassigned.contains(assigned.getUser().getUserName()));
        assertFalse(unassigned.contains(free.getUser().getUserName()));

        assertThrows(IllegalArgumentException.class,
                () -> facade.updateTraineeTrainers(credentials, traineeUserName, List.of("No.Existe")));
    }

    @Test
    void deleteTrainee_removesTheUserAndTheTrainingsButNotTheTrainer() {
        Trainee trainee = createTrainee("Juanes", "Gomez");
        Trainer trainer = createTrainer("Sebastian", "Bejarano", "STRENGTH");
        Credentials traineeCredentials = credentials(trainee);
        Credentials trainerCredentials = credentials(trainer);
        facade.addTraining(trainerCredentials, new NewTrainingRequest(
                trainee.getUser().getUserName(), "Basics", "STRENGTH", LocalDate.of(2026, 1, 10), 60));

        facade.deleteTrainee(traineeCredentials, trainee.getUser().getUserName());

        assertThrows(SecurityException.class, () -> facade.authenticateTrainee(traineeCredentials));
        assertTrue(facade.getTrainerTrainings(trainerCredentials, trainer.getUser().getUserName(), NO_FILTER).isEmpty());
        assertDoesNotThrow(() -> facade.authenticateTrainer(trainerCredentials));
    }

    @Test
    void invalidInput_isRejected() {
        Trainee trainee = createTrainee("Juanes", "Gomez");
        Trainer trainer = createTrainer("Sebastian", "Bejarano", "STRENGTH");
        Credentials trainerCredentials = credentials(trainer);
        String traineeUserName = trainee.getUser().getUserName();

        assertThrows(IllegalArgumentException.class, () -> createTrainee(" ", "Gomez"));
        assertThrows(IllegalArgumentException.class, () -> createTrainer("Sebastian", "Bejarano", "PILATES"));
        assertThrows(IllegalArgumentException.class, () -> facade.addTraining(trainerCredentials,
                new NewTrainingRequest(traineeUserName, "Basics", "STRENGTH", LocalDate.now(), 0)));
        assertThrows(IllegalArgumentException.class, () -> facade.addTraining(trainerCredentials,
                new NewTrainingRequest("No.Existe", "Basics", "STRENGTH", LocalDate.now(), 30)));
        assertThrows(SecurityException.class, () -> facade.addTraining(credentials(trainee),
                new NewTrainingRequest(traineeUserName, "Basics", "STRENGTH", LocalDate.now(), 30)));
    }
}
