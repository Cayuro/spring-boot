package com.epam.gymcrm.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.TrainingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TrainingDaoTest {

    private static final TrainingSearchCriteria NO_FILTER = new TrainingSearchCriteria(null, null, null, null);

    @Autowired
    private TrainingDao trainingDao;
    @Autowired
    private TraineeDao traineeDao;
    @Autowired
    private TrainerDao trainerDao;
    @Autowired
    private TrainingTypeDao trainingTypeDao;
    @PersistenceContext
    private EntityManager em;

    private Training basics; // enero, STRENGTH, con Marta
    private Training flow;   // marzo, YOGA, con Lena

    @BeforeEach
    void setUp() {
        TrainingType strength = trainingTypeDao.findByName("STRENGTH").orElseThrow();
        TrainingType yoga = trainingTypeDao.findByName("YOGA").orElseThrow();
        Trainee trainee = TestData.trainee("Tina", "Student", "dao.tr.student");
        Trainer marta = TestData.trainer("Marta", "Rios", "dao.tr.marta", strength);
        Trainer lena = TestData.trainer("Lena", "Mora", "dao.tr.lena", yoga);
        traineeDao.createTrainee(trainee);
        trainerDao.create(marta);
        trainerDao.create(lena);
        // se crean en orden inverso a proposito: el resultado debe salir ordenado por fecha
        flow = TestData.training(trainee, lena, yoga, "Flow", LocalDate.of(2026, 3, 10), 45);
        basics = TestData.training(trainee, marta, strength, "Basics", LocalDate.of(2026, 1, 10), 60);
        trainingDao.create(flow);
        trainingDao.create(basics);
        em.flush();
    }

    @Test
    void create_andFind() {
        assertNotNull(basics.getId());
        assertEquals("Basics", trainingDao.findById(basics.getId()).orElseThrow().getTrainingName());
        assertTrue(trainingDao.findById(-1L).isEmpty());
        assertTrue(trainingDao.findAll().size() >= 2);
    }

    @Test
    void findByTrainee_withoutFilters_returnsEverythingOrderedByDate() {
        assertEquals(List.of("Basics", "Flow"), names(trainingDao.findByTraineeUserName("dao.tr.student", NO_FILTER)));
    }

    @Test
    void findByTrainee_filtersByDateRange() {
        assertEquals(List.of("Flow"), names(trainingDao.findByTraineeUserName("dao.tr.student",
                new TrainingSearchCriteria(LocalDate.of(2026, 2, 1), null, null, null))));
        assertEquals(List.of("Basics"), names(trainingDao.findByTraineeUserName("dao.tr.student",
                new TrainingSearchCriteria(null, LocalDate.of(2026, 2, 1), null, null))));
        // los limites son inclusivos
        assertEquals(List.of("Basics"), names(trainingDao.findByTraineeUserName("dao.tr.student",
                new TrainingSearchCriteria(LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 10), null, null))));
    }

    @Test
    void findByTrainee_filtersByTrainerNameIgnoringCase_firstOrLastName() {
        assertEquals(List.of("Flow"), names(trainingDao.findByTraineeUserName("dao.tr.student",
                new TrainingSearchCriteria(null, null, "LENA", null))));
        assertEquals(List.of("Flow"), names(trainingDao.findByTraineeUserName("dao.tr.student",
                new TrainingSearchCriteria(null, null, "mora", null))));
    }

    @Test
    void findByTrainee_filtersByTrainingType_andCombinesFilters() {
        assertEquals(List.of("Basics"), names(trainingDao.findByTraineeUserName("dao.tr.student",
                new TrainingSearchCriteria(null, null, null, "STRENGTH"))));
        assertTrue(trainingDao.findByTraineeUserName("dao.tr.student",
                new TrainingSearchCriteria(null, null, "Marta", "YOGA")).isEmpty());
    }

    @Test
    void findByTrainee_blankFiltersAreIgnored_andUnknownTraineeReturnsEmpty() {
        assertEquals(2, trainingDao.findByTraineeUserName("dao.tr.student",
                new TrainingSearchCriteria(null, null, "  ", " ")).size());
        assertTrue(trainingDao.findByTraineeUserName("dao.nobody", NO_FILTER).isEmpty());
    }

    @Test
    void findByTrainer_returnsOnlyThatTrainersTrainings_andFiltersByTraineeName() {
        assertEquals(List.of("Basics"), names(trainingDao.findByTrainerUserName("dao.tr.marta", NO_FILTER)));
        assertEquals(List.of("Basics"), names(trainingDao.findByTrainerUserName("dao.tr.marta",
                new TrainingSearchCriteria(null, null, "tina", null))));
        assertTrue(trainingDao.findByTrainerUserName("dao.tr.marta",
                new TrainingSearchCriteria(null, null, "Nadie", null)).isEmpty());
    }

    @Test
    void findByTrainer_ignoresTheTrainingTypeFilter() {
        // el enunciado solo pide fechas y nombre del trainee para el trainer
        assertEquals(List.of("Basics"), names(trainingDao.findByTrainerUserName("dao.tr.marta",
                new TrainingSearchCriteria(null, null, null, "YOGA"))));
    }

    private static List<String> names(List<Training> trainings) {
        return trainings.stream().map(Training::getTrainingName).collect(Collectors.toList());
    }
}
