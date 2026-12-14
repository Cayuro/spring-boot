package com.epam.gymcrm.services;

import com.epam.gymcrm.dao.TraineeDao;
import com.epam.gymcrm.dao.TrainerDao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CredentialGeneratorTest {

    @Mock private TrainerDao trainerDao;
    @Mock private TraineeDao traineeDao;
    @InjectMocks private CredentialGenerator credentialGenerator;

    @Test
    void generateUniqueUserName_noCollision_usesFirstDotLast() {
        assertEquals("John.Smith", credentialGenerator.generateUniqueUserName(" John ", "Smith "));
    }

    @Test
    void generateUniqueUserName_collisionWithTrainer_addsSerial() {
        when(trainerDao.existsByUserName("John.Smith")).thenReturn(true);

        assertEquals("John.Smith1", credentialGenerator.generateUniqueUserName("John", "Smith"));
    }

    @Test
    void generateUniqueUserName_collisionsAcrossTraineesAndTrainers_incrementsSerial() {
        doReturn(true).when(trainerDao).existsByUserName("John.Smith");
        doReturn(false).when(trainerDao).existsByUserName("John.Smith1");
        doReturn(true).when(traineeDao).existsByUserName("John.Smith1");
        doReturn(false).when(trainerDao).existsByUserName("John.Smith2");
        doReturn(false).when(traineeDao).existsByUserName("John.Smith2");

        assertEquals("John.Smith2", credentialGenerator.generateUniqueUserName("John", "Smith"));
    }

    @Test
    void generateRandomPassword_hasTenAlphanumericChars() {
        String password = credentialGenerator.generateRandomPassword();

        assertEquals(10, password.length());
        assertTrue(password.matches("[A-Za-z0-9]{10}"));
    }
}