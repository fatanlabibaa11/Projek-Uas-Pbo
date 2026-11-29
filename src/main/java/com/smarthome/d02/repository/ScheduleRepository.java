package com.smarthome.d02.repository;

import com.smarthome.d02.model.Schedule;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Repository JPA untuk entitas Schedule (kontrak data untuk modul Penjadwalan).
 */
@Repository
public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    List<Schedule> findByDeviceDeviceId(Long deviceId);

    List<Schedule> findByActiveTrue();

    @Query("""
            SELECT s
            FROM Schedule s
            JOIN FETCH s.device d
            JOIN FETCH d.room r
            LEFT JOIN FETCH r.environmentCondition
            ORDER BY s.scheduleId ASC
            """)
    List<Schedule> findAllWithDeviceAndRoom();

    @Query("""
            SELECT s
            FROM Schedule s
            JOIN FETCH s.device d
            JOIN FETCH d.room r
            LEFT JOIN FETCH r.environmentCondition
            WHERE d.deviceId = :deviceId
            ORDER BY s.scheduleId ASC
            """)
    List<Schedule> findByDeviceIdWithDeviceAndRoom(@Param("deviceId") Long deviceId);

    @Query("""
            SELECT s
            FROM Schedule s
            JOIN FETCH s.device d
            JOIN FETCH d.room r
            LEFT JOIN FETCH r.environmentCondition
            WHERE s.scheduleId = :scheduleId
            """)
    Optional<Schedule> findByIdWithDeviceAndRoom(@Param("scheduleId") Long scheduleId);

    @Query("""
            SELECT s
            FROM Schedule s
            JOIN FETCH s.device d
            JOIN FETCH d.room r
            LEFT JOIN FETCH r.environmentCondition
            WHERE s.active = true
            ORDER BY s.scheduleId ASC
            """)
    List<Schedule> findActiveWithDeviceAndRoom();
}