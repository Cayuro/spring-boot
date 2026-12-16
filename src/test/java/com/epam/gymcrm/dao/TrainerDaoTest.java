package com.epam.gymcrm.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.TrainingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TrainerDaoTest {

    @Autowired
    private TrainerDao trainerDao;
    @Autowired
    private TraineeDao traineeDao;
    @Autowired
    private TrainingTypeDao trainingTypeDao;
    @PersistenceContext
    private EntityManager em;

    private TrainingType strength;
    private TrainingType yoga;

    @BeforeEach
    void setUp() {
        strength = trainingTypeDao.findByName("STRENGTH").orElseThrow();
        yoga = trainingTypeDao.findByName("YOGA").orElseThrow();
    }

    @Test
    void create_generatesIdAndKeepsTheSpecialization() {
        Trainer trainer = TestData.trainer("Dao", "Coach", "dao.coach", strength);

        trainerDao.create(trainer);

        assertNotNull(trainer.getId());
        assertEquals("STRENGTH", trainerDao.findById(trainer.getId()).orElseThrow().getSpecialization().getName());
    }

    @Test
    void findByUserName_foundAndNotFound() {
        trainerDao.create(TestData.trainer("Dao", "Find", "dao.coach.find", yoga));

        assertTrue(trainerDao.findByUserName("dao.coach.find").isPresent());
        assertTrue(trainerDao.findByUserName("dao.nobody").isEmpty());
        assertTrue(trainerDao.findById(-1L).isEmpty());
    }

    @Test
    void findByUserNames_returnsOnlyTheRequestedOnes_andEmptyForEmptyInput() {
        trainerDao.create(TestData.trainer("Dao", "One", "dao.coach.one", yoga));
        trainerDao.create(TestData.trainer("Dao", "Two", "dao.coach.two", yoga));
        trainerDao.create(TestData.trainer("Dao", "Three", "dao.coach.three", yoga));

        List<Trainer> found = trainerDao.findByUserNames(List.of("dao.coach.one", "dao.coach.two", "dao.nobody"));

        assertEquals(Set.of("dao.coach.one", "dao.coach.two"), names(found));
        assertTrue(trainerDao.findByUserNames(List.of()).isEmpty());
    }

    @Test
    void findNotAssignedToTrainee_excludesTheTrainersOfThatTrainee() {
        Trainer assigned = TestData.trainer("Dao", "Assigned", "dao.coach.assigned", yoga);
        Trainer free = TestData.trainer("Dao", "Free", "dao.coach.free", yoga);
        trainerDao.create(assigned);
        trainerDao.create(free);
        Trainee trainee = TestData.trainee("Dao", "Student", "dao.student");
        trainee.getTrainers().add(assigned); // Trainee is the owning side of the N:M relationship
        traineeDao.createTrainee(trainee);
        em.flush();
        em.clear();

        Set<String> notAssigned = names(trainerDao.findNotAssignedToTrainee("dao.student"));

        assertTrue(notAssigned.contains("dao.coach.free"));
        assertFalse(notAssigned.contains("dao.coach.assigned"));
    }

    @Test
    void findNotAssignedToTrainee_traineeWithoutTrainers_returnsEveryTrainer() {
        trainerDao.create(TestData.trainer("Dao", "Any", "dao.coach.any", yoga));
        traineeDao.createTrainee(TestData.trainee("Dao", "Alone", "dao.alone"));
        em.flush();
        em.clear();

        assertTrue(names(trainerDao.findNotAssignedToTrainee("dao.alone")).contains("dao.coach.any"));
    }

    @Test
    void update_persistsTheChanges() {
        Trainer trainer = TestData.trainer("Dao", "Change", "dao.coach.change", strength);
        trainerDao.create(trainer);
        em.flush();
        em.clear();

        Trainer loaded = trainerDao.findById(trainer.getId()).orElseThrow();
        loaded.setSpecialization(yoga);
        trainerDao.update(loaded);
        em.flush();
        em.clear();

        assertEquals("YOGA", trainerDao.findById(trainer.getId()).orElseThrow().getSpecialization().getName());
    }

    @Test
    void update_withoutIdOrUnknownId_throws() {
        assertThrows(org.springframework.dao.InvalidDataAccessApiUsageException.class,
                () -> trainerDao.update(TestData.trainer("Dao", "NoId", "dao.coach.noid", yoga)));

        Trainer unknown = TestData.trainer("Dao", "Unknown", "dao.coach.unknown", yoga);
        ReflectionTestUtils.setField(unknown, "id", -5L);
        assertThrows(org.springframework.dao.InvalidDataAccessApiUsageException.class,
                () -> trainerDao.update(unknown));
    }

    @Test
    void existsChecks_andFindAll() {
        Trainer trainer = TestData.trainer("Dao", "Exists", "dao.coach.exists", yoga);
        trainerDao.create(trainer);

        assertTrue(trainerDao.existsByUserName("DAO.COACH.EXISTS"));
        assertFalse(trainerDao.existsByUserName("dao.nobody"));
        assertTrue(trainerDao.existsById(trainer.getId()));
        assertFalse(trainerDao.existsById(-1L));
        assertTrue(names(trainerDao.findAll()).contains("dao.coach.exists"));
    }

    private static Set<String> names(List<Trainer> trainers) {
        return trainers.stream().map(t -> t.getUser().getUserName()).collect(Collectors.toSet());
    }
}
