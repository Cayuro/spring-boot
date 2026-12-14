package com.epam.gymcrm.config;

import com.epam.gymcrm.dao.TrainingTypeDao;
import com.epam.gymcrm.facade.ApplicationFacade;
import com.epam.gymcrm.services.TraineeService;
import com.epam.gymcrm.services.TrainerService;
import com.epam.gymcrm.services.TrainingService;
import com.epam.gymcrm.web.TransactionIdFilter;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba de integración: Spring Boot arranca de verdad (autoconfiguración + perfil "test" con H2) y todo
 * queda cableado. Sustituye al antiguo @SpringJUnitConfig(ApplicationConfig.class).
 */
@SpringBootTest
@ActiveProfiles("test")
class ApplicationContextTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void infrastructureBeansAreAutoConfigured() {
        assertNotNull(context.getBean(DataSource.class));
        assertNotNull(context.getBean(EntityManagerFactory.class));
        assertNotNull(context.getBean(PlatformTransactionManager.class));
    }

    @Test
    void componentScanFromRootPackageFindsEveryLayer() {
        assertNotNull(context.getBean(ApplicationFacade.class));
        assertNotNull(context.getBean(TraineeService.class));
        assertNotNull(context.getBean(TrainerService.class));
        assertNotNull(context.getBean(TrainingService.class));
        assertNotNull(context.getBean(TransactionIdFilter.class));
    }

    @Test
    void servicesAreWrappedInTransactionalProxies() {
        assertTrue(AopUtils.isAopProxy(context.getBean(TraineeService.class)));
        assertTrue(AopUtils.isAopProxy(context.getBean(TrainerService.class)));
        assertTrue(AopUtils.isAopProxy(context.getBean(TrainingService.class)));
    }

    @Test
    void flywayMigrationsSeededTheTrainingTypes() {
        assertTrue(context.getBean(TrainingTypeDao.class).findByName("STRENGTH").isPresent());
    }
}
