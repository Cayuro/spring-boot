package com.epam.gymcrm.actuator;

import com.epam.gymcrm.dao.TrainingTypeDao;
import com.epam.gymcrm.models.TrainingType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingTypesHealthIndicatorTest {

    @Mock
    private TrainingTypeDao dao;
    @InjectMocks
    private TrainingTypesHealthIndicator indicator;

    @Test
    void upWhenTheCatalogHasRows() {
        when(dao.findAll()).thenReturn(List.of(new TrainingType("STRENGTH"), new TrainingType("YOGA")));

        Health health = indicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(2, health.getDetails().get("trainingTypes"));
    }

    @Test
    void downWhenTheCatalogIsEmpty() {
        when(dao.findAll()).thenReturn(List.of());

        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals("training_type table is empty", health.getDetails().get("reason"));
    }

    @Test
    void downWhenTheQueryFails() {
        when(dao.findAll()).thenThrow(new IllegalStateException("db down"));

        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals("java.lang.IllegalStateException: db down", health.getDetails().get("error"));
    }
}
