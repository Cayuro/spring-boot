package com.epam.gymcrm.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.TrainingType;
import com.epam.gymcrm.models.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * DAO tests against real H2. @Transactional on the class ensures each test runs in a
 * transaction that rolls back on completion so tests do not interfere with each other.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TraineeDaoTest {

    @Autowired
    private TraineeDao traineeDao;
    @Autowired
    private TrainerDao trainerDao;
    @Autowired
    private TrainingDao trainingDao;
    @Autowired
    private TrainingTypeDao trainingTypeDao;
    @PersistenceContext
    private EntityManager em;

    private TrainingType strength;

    @BeforeEach
    void setUp() {
        strength = trainingTypeDao.findByName("STRENGTH").orElseThrow();
    }

    @Test
    void createTrainee_generatesTheIdAndPersistsTheUserByCascade() {
        Trainee trainee = TestData.trainee("Dao", "Create", "dao.create");

        traineeDao.createTrainee(trainee);

        assertNotNull(trainee.getId());
        assertNotNull(trainee.getUser().getUserId());
    }

    @Test
    void findByUserName_andFindById_foundAndNotFound() {
        Trainee trainee = TestData.trainee("Dao", "Find", "dao.find");
        traineeDao.createTrainee(trainee);

        assertEquals(trainee.getId(), traineeDao.findByUserName("dao.find").orElseThrow().getId());
        assertEquals("dao.find", traineeDao.findById(trainee.getId()).orElseThrow().getUser().getUserName());
        assertTrue(traineeDao.findByUserName("dao.nobody").isEmpty());
        assertTrue(traineeDao.findById(-1L).isEmpty());
    }

    @Test
    void existsChecks_workByUserNameIgnoringCaseAndById() {
        Trainee trainee = TestData.trainee("Dao", "Exists", "dao.exists");
        traineeDao.createTrainee(trainee);

        assertTrue(traineeDao.existsByUserName("DAO.EXISTS"));
        assertFalse(traineeDao.existsByUserName("dao.nobody"));
        assertTrue(traineeDao.existsById(trainee.getId()));
        assertFalse(traineeDao.existsById(-1L));
    }

    @Test
    void findAll_includesTheCreatedTrainee() {
        traineeDao.createTrainee(TestData.trainee("Dao", "All", "dao.all"));

        assertTrue(traineeDao.findAll().stream()
                .anyMatch(t -> "dao.all".equals(t.getUser().getUserName())));
    }

    @Test
    void updateTrainee_persistsTheChanges() {
        Trainee trainee = TestData.trainee("Dao", "Update", "dao.update");
        traineeDao.createTrainee(trainee);
        em.flush();
        em.clear(); // detach entity from persistence context so the next read hits the DB

        Trainee loaded = traineeDao.findById(trainee.getId()).orElseThrow();
        loaded.setAddress("Calle 10");
        traineeDao.updateTrainee(loaded);
        em.flush();
        em.clear();

        assertEquals("Calle 10", traineeDao.findById(trainee.getId()).orElseThrow().getAddress());
    }

    @Test
    void updateTrainee_withoutIdOrUnknownId_throws() {
        assertThrows(org.springframework.dao.InvalidDataAccessApiUsageException.class,
                () -> traineeDao.updateTrainee(TestData.trainee("Dao", "NoId", "dao.noid")));

        Trainee unknown = TestData.trainee("Dao", "Unknown", "dao.unknown");
        ReflectionTestUtils.setField(unknown, "id", -5L);
        assertThrows(org.springframework.dao.InvalidDataAccessApiUsageException.class,
                () -> traineeDao.updateTrainee(unknown));
    }

    @Test
    void deleteTrainee_removesUserAndTrainingsButKeepsTheTrainer() {
        Trainee trainee = TestData.trainee("Dao", "Delete", "dao.delete");
        Trainer trainer = TestData.trainer("Dao", "Coach", "dao.delete.coach", strength);
        traineeDao.createTrainee(trainee);
        trainerDao.create(trainer);
        Training training = TestData.training(trainee, trainer, strength, "Basics", LocalDate.of(2026, 1, 10), 60);
        trainingDao.create(training);
        // flush + clear so Trainee.trainings is loaded from the DB and cascade sees it
        em.flush();
        em.clear();
        Long traineeId = trainee.getId();
        Long userId = trainee.getUser().getUserId();
        Long trainingId = training.getId();

        assertTrue(traineeDao.deleteTrainee(traineeId));
        em.flush();
        em.clear();

        assertTrue(traineeDao.findById(traineeId).isEmpty());
        assertTrue(trainingDao.findById(trainingId).isEmpty());
        assertNull(em.find(User.class, userId));
        assertTrue(trainerDao.findById(trainer.getId()).isPresent());
    }

    @Test
    void deleteTrainee_unknownId_returnsFalse() {
        assertFalse(traineeDao.deleteTrainee(-1L));
    }
}
