package com.smarthome.d02.repository;

import com.smarthome.d02.model.Room;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Repository JPA untuk entitas Room beserta komposisi EnvironmentCondition dan SmartDevice.
 */
@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {

    @Query("""
            SELECT DISTINCT r
            FROM Room r
            LEFT JOIN FETCH r.environmentCondition
            LEFT JOIN FETCH r.devices
            ORDER BY r.roomId ASC
            """)
    List<Room> findAllWithDetails();

    @Query("""
            SELECT DISTINCT r
            FROM Room r
            LEFT JOIN FETCH r.environmentCondition
            LEFT JOIN FETCH r.devices
            WHERE r.roomId = :roomId
            """)
    Optional<Room> findByIdWithDetails(@Param("roomId") Long roomId);

    boolean existsByRoomNameIgnoreCase(String roomName);

    boolean existsByRoomNameIgnoreCaseAndRoomIdNot(String roomName, Long roomId);
}
