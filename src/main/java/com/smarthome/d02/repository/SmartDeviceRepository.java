package com.smarthome.d02.repository;

import com.smarthome.d02.model.SmartDevice;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Repository JPA untuk seluruh perangkat pintar (polimorfik SmartDevice).
 */
@Repository
public interface SmartDeviceRepository extends JpaRepository<SmartDevice, Long> {

    @Query("""
            SELECT d
            FROM SmartDevice d
            JOIN FETCH d.room r
            LEFT JOIN FETCH r.environmentCondition
            WHERE r.roomId = :roomId
            ORDER BY d.deviceId ASC
            """)
    List<SmartDevice> findByRoomIdWithRoom(@Param("roomId") Long roomId);

    @Query("""
            SELECT d
            FROM SmartDevice d
            JOIN FETCH d.room r
            LEFT JOIN FETCH r.environmentCondition
            WHERE d.deviceId = :deviceId
            """)
    Optional<SmartDevice> findByIdWithRoom(@Param("deviceId") Long deviceId);

    @Query("""
            SELECT d
            FROM SmartDevice d
            JOIN FETCH d.room r
            LEFT JOIN FETCH r.environmentCondition
            ORDER BY r.roomId ASC, d.deviceId ASC
            """)
    List<SmartDevice> findAllWithRoom();
}
