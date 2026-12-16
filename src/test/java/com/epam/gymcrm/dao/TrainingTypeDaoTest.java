package com.epam.gymcrm.dao;

import com.epam.gymcrm.models.TrainingType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Training types are seeded by V2__insert_training_types.sql and are read-only here. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TrainingTypeDaoTest {

    @Autowired
    private TrainingTypeDao trainingTypeDao;

    @Test
    void findByName_returnsTheSeededType() {
        Optional<TrainingType> type = trainingTypeDao.findByName("STRENGTH");

        assertTrue(type.isPresent());
        assertEquals("STRENGTH", type.get().getName());
    }

    @Test
    void findByName_ignoresCase() {
        assertTrue(trainingTypeDao.findByName("yoga").isPresent());
    }

    @Test
    void findByName_unknownOrNull_returnsEmpty() {
        assertTrue(trainingTypeDao.findByName("PILATES").isEmpty());
        assertTrue(trainingTypeDao.findByName(null).isEmpty());
    }
}
