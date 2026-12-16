package com.epam.gymcrm.dao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import com.epam.gymcrm.models.Trainee;

import java.util.List;
import java.util.Optional;

@Repository
public class TraineeDao {
    private static final Logger LOGGER = LoggerFactory.getLogger(TraineeDao.class);
    private EntityManager entityManager;

    @PersistenceContext
    public void setEntityManager(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void createTrainee(Trainee trainee) {
        entityManager.persist(trainee);   // cascade ALL also persists the User
        LOGGER.debug("Created Trainee with ID: {}", trainee.getId());
    }

    public Trainee updateTrainee(Trainee trainee) {
        if (trainee.getId() == null || entityManager.find(Trainee.class, trainee.getId()) == null) {
            LOGGER.warn("Trainee with ID: {} does not exist. Update skipped.", trainee.getId());
            throw new IllegalArgumentException("Trainee with ID: " + trainee.getId() + " does not exist.");
        }
        Trainee merged = entityManager.merge(trainee);
        LOGGER.debug("Updated Trainee with ID: {}", merged.getId());
        return merged;
    }

    public boolean deleteTrainee(Long traineeId) {
        Trainee trainee = entityManager.find(Trainee.class, traineeId);
        if (trainee == null) {
            LOGGER.warn("Trainee with ID: {} does not exist. Delete skipped.", traineeId);
            return false;
        }
        entityManager.remove(trainee);    // cascade removes the User and its Trainings
        LOGGER.debug("Deleted Trainee with ID: {}", traineeId);
        return true;
    }

    public Optional<Trainee> findById(Long traineeId) {
        LOGGER.debug("Finding Trainee with ID: {}", traineeId);
        return Optional.ofNullable(entityManager.find(Trainee.class, traineeId));
    }

    public Optional<Trainee> findByUserName(String userName) {
        LOGGER.debug("Finding Trainee with username: {}", userName);
        return entityManager.createQuery(
                        "select distinct t from Trainee t "
                                + "left join fetch t.user "
                                + "left join fetch t.trainers tr "
                                + "left join fetch tr.user "
                                + "left join fetch tr.specialization "
                                + "where t.user.userName = :userName",
                        Trainee.class)
                .setParameter("userName", userName)
                .getResultStream().findFirst();
    }

    public List<Trainee> findAll() {
        return entityManager.createQuery("select t from Trainee t", Trainee.class).getResultList();
    }

    public boolean existsById(Long traineeId) {
        return entityManager.find(Trainee.class, traineeId) != null;
    }

    public boolean existsByUserName(String userName) {
        Long count = entityManager.createQuery(
                        "select count(t) from Trainee t where lower(t.user.userName) = lower(:userName)", Long.class)
                .setParameter("userName", userName)
                .getSingleResult();
        return count > 0;
    }
}