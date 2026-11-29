package com.smarthome.d02.repository;

import com.smarthome.d02.model.AutomationRule;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Repository JPA untuk entitas AutomationRule (kontrak data untuk modul Otomatisasi).
 */
@Repository
public interface AutomationRuleRepository extends JpaRepository<AutomationRule, Long> {

    List<AutomationRule> findByRoomRoomId(Long roomId);

    List<AutomationRule> findByTargetDevicesDeviceId(Long deviceId);

    List<AutomationRule> findByActiveTrue();

    @Query("""
            SELECT DISTINCT ar
            FROM AutomationRule ar
            LEFT JOIN FETCH ar.room r
            LEFT JOIN FETCH r.environmentCondition
            LEFT JOIN FETCH ar.targetDevices
            ORDER BY ar.ruleId ASC
            """)
    List<AutomationRule> findAllWithDetails();

    @Query("""
            SELECT DISTINCT ar
            FROM AutomationRule ar
            LEFT JOIN FETCH ar.room r
            LEFT JOIN FETCH r.environmentCondition
            LEFT JOIN FETCH ar.targetDevices
            WHERE ar.ruleId = :ruleId
            """)
    Optional<AutomationRule> findByIdWithDetails(@Param("ruleId") Long ruleId);

    @Query("""
            SELECT DISTINCT ar
            FROM AutomationRule ar
            LEFT JOIN FETCH ar.room r
            LEFT JOIN FETCH r.environmentCondition
            LEFT JOIN FETCH ar.targetDevices
            WHERE ar.active = true AND r.roomId = :roomId
            ORDER BY ar.ruleId ASC
            """)
    List<AutomationRule> findActiveByRoomIdWithDetails(@Param("roomId") Long roomId);
}