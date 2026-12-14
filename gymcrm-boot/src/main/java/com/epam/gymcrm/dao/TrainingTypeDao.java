package com.epam.gymcrm.dao;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import com.epam.gymcrm.models.TrainingType;

@Repository 
public class TrainingTypeDao {
    private EntityManager entityManager;

    @PersistenceContext
    public void setEntityManager(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public Optional<TrainingType> findByName(String name) {
        String query = "SELECT t FROM TrainingType t WHERE lower(t.name) = lower(:name)";
        if (name == null) {
            return Optional.empty();
        }

        return entityManager.createQuery(query, TrainingType.class)
            .setParameter("name", name)
            .getResultList()
            .stream()
            .findFirst();
    }

    public List<TrainingType> findAll() {
        return entityManager.createQuery("SELECT t FROM TrainingType t ORDER BY t.id", TrainingType.class)
                .getResultList();
    }
}