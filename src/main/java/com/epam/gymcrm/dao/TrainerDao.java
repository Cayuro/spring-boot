package com.epam.gymcrm.dao;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.epam.gymcrm.models.Trainer;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class TrainerDao {
    private static final Logger LOGGER = LoggerFactory.getLogger(TrainerDao.class);
    private EntityManager entityManager;

    @PersistenceContext
    public void setEntityManager(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void create(Trainer trainer) {
        entityManager.persist(trainer);
        LOGGER.debug("Created Trainer with ID: {}", trainer.getId());
    }

    public Trainer update(Trainer trainer) {
        if (trainer.getId() == null || entityManager.find(Trainer.class, trainer.getId()) == null) {
            LOGGER.warn("Trainer with ID: {} does not exist. Update skipped.", trainer.getId());
            throw new IllegalArgumentException("Trainer with ID: " + trainer.getId() + " does not exist.");
        }
        Trainer merged = entityManager.merge(trainer);
        LOGGER.debug("Updated trainer {}", merged.getId());
        return merged;
    }

    public Optional<Trainer> findById(Long trainerId) {
        LOGGER.debug("Finding Trainer with ID: {}", trainerId);
        return Optional.ofNullable(entityManager.find(Trainer.class, trainerId));
    }

    public Optional<Trainer> findByUserName(String userName) {
        LOGGER.debug("Finding Trainer with username: {}", userName);
        return entityManager.createQuery(
                        "select distinct t from Trainer t "
                                + "left join fetch t.user "
                                + "left join fetch t.specialization "
                                + "left join fetch t.trainees te "
                                + "left join fetch te.user "
                                + "where t.user.userName = :userName",
                        Trainer.class)
                .setParameter("userName", userName)
                .getResultStream().findFirst();
    }

    public List<Trainer> findByUserNames(Collection<String> userNames) {
        LOGGER.debug("Finding trainers by usernames: {}", userNames);
        if (userNames.isEmpty()) {
            return List.of();
        }
        return entityManager.createQuery(
                        "select t from Trainer t where t.user.userName in :userNames", Trainer.class)
                .setParameter("userNames", userNames)
                .getResultList();
    }

    public List<Trainer> findNotAssignedToTrainee(String traineeUserName) {
        LOGGER.debug("Finding trainers not assigned to trainee {}", traineeUserName);
        return entityManager.createQuery(
                        "select t from Trainer t where t.id not in "
                                + "(select a.id from Trainee te join te.trainers a where te.user.userName = :userName)",
                        Trainer.class)
                .setParameter("userName", traineeUserName)
                .getResultList();
    }

    public List<Trainer> findAll() {
        return entityManager.createQuery("select t from Trainer t", Trainer.class).getResultList();
    }

    public boolean existsById(Long trainerId) {
        return entityManager.find(Trainer.class, trainerId) != null;
    }

    public boolean existsByUserName(String userName) {
        Long count = entityManager.createQuery(
                        "select count(t) from Trainer t where lower(t.user.userName) = lower(:userName)", Long.class)
                .setParameter("userName", userName)
                .getSingleResult();
        return count > 0;
    }
}