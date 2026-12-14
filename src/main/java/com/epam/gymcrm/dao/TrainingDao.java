package com.epam.gymcrm.dao;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.epam.gymcrm.models.Training;
import com.epam.gymcrm.models.User;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class TrainingDao {
    private static final Logger LOGGER = LoggerFactory.getLogger(TrainingDao.class);
    private EntityManager entityManager;

    @PersistenceContext
    public void setEntityManager(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void create(Training training) {
        entityManager.persist(training);
        LOGGER.debug("Created training {}", training.getId());
    }

    public Optional<Training> findById(Long trainingId) {
        LOGGER.debug("Finding Training with ID: {}", trainingId);
        return Optional.ofNullable(entityManager.find(Training.class, trainingId));
    }

    public List<Training> findAll() {
        return entityManager.createQuery("select t from Training t", Training.class).getResultList();
    }

    public List<Training> findByTraineeUserName(String userName, TrainingSearchCriteria criteria) {
        LOGGER.debug("Searching trainings of trainee {} with {}", userName, criteria);
        return search("trainee", userName, "trainer", criteria, true);
    }

    public List<Training> findByTrainerUserName(String userName, TrainingSearchCriteria criteria) {
        LOGGER.debug("Searching trainings of trainer {} with {}", userName, criteria);
        return search("trainer", userName, "trainee", criteria, false);
    }

    private List<Training> search(String ownerRole, String ownerUserName, String partnerRole,
                                  TrainingSearchCriteria criteria, boolean filterByType) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Training> query = cb.createQuery(Training.class);
        Root<Training> training = query.from(Training.class);

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.equal(training.get(ownerRole).get("user").get("userName"), ownerUserName));
        if (criteria.from() != null) {
            predicates.add(cb.greaterThanOrEqualTo(training.<LocalDate>get("trainingDate"), criteria.from()));
        }
        if (criteria.to() != null) {
            predicates.add(cb.lessThanOrEqualTo(training.<LocalDate>get("trainingDate"), criteria.to()));
        }
        if (criteria.partnerName() != null && !criteria.partnerName().isBlank()) {
            Path<User> partner = training.get(partnerRole).get("user");
            String name = criteria.partnerName().trim().toLowerCase();
            predicates.add(cb.or(
                    cb.equal(cb.lower(partner.get("firstName")), name),
                    cb.equal(cb.lower(partner.get("lastName")), name)));
        }
        if (filterByType && criteria.trainingTypeName() != null && !criteria.trainingTypeName().isBlank()) {
            predicates.add(cb.equal(training.get("trainingType").get("name"), criteria.trainingTypeName()));
        }
        query.select(training)
                .where(predicates.toArray(new Predicate[0]))
                .orderBy(cb.asc(training.get("trainingDate")));
        return entityManager.createQuery(query).getResultList();
    }
}