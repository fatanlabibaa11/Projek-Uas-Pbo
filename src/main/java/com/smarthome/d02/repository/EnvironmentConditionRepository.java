package com.smarthome.d02.repository;

import com.smarthome.d02.model.EnvironmentCondition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository JPA untuk entitas EnvironmentCondition.
 */
@Repository
public interface EnvironmentConditionRepository extends JpaRepository<EnvironmentCondition, Long> {
}
