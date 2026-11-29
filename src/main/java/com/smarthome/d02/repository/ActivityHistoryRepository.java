package com.smarthome.d02.repository;

import com.smarthome.d02.model.ActivityHistory;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Repository JPA untuk entitas ActivityHistory.
 */
@Repository
public interface ActivityHistoryRepository extends JpaRepository<ActivityHistory, Long> {

    @Query("""
            SELECT h
            FROM ActivityHistory h
            WHERE h.telemetryBaseline IS NULL OR h.telemetryBaseline = false
            ORDER BY h.activityTime DESC, h.historyId DESC
            """)
    List<ActivityHistory> findRecent(Pageable pageable);

    @Query("""
            SELECT h
            FROM ActivityHistory h
            WHERE h.telemetryBaseline IS NULL OR h.telemetryBaseline = false
            ORDER BY h.activityTime DESC, h.historyId DESC
            """)
    List<ActivityHistory> findVisibleActivities();

    List<ActivityHistory> findByDeviceDeviceId(Long deviceId);

    @Query("""
            SELECT h
            FROM ActivityHistory h
            LEFT JOIN h.device d
            LEFT JOIN d.room r
            WHERE (:fromTime IS NULL OR h.activityTime >= :fromTime)
              AND (:untilExclusive IS NULL OR h.activityTime < :untilExclusive)
              AND (h.telemetryBaseline IS NULL OR h.telemetryBaseline = false)
              AND (:roomId IS NULL OR h.roomIdSnapshot = :roomId
                   OR r.roomId = :roomId)
              AND (:deviceId IS NULL OR h.deviceIdSnapshot = :deviceId
                   OR d.deviceId = :deviceId)
              AND (:activityType IS NULL OR h.activityType = :activityType)
            ORDER BY h.activityTime DESC, h.historyId DESC
            """)
    List<ActivityHistory> findFiltered(
            @Param("fromTime") LocalDateTime fromTime,
            @Param("untilExclusive") LocalDateTime untilExclusive,
            @Param("roomId") Long roomId,
            @Param("deviceId") Long deviceId,
            @Param("activityType") String activityType);

    @Query("""
            SELECT h
            FROM ActivityHistory h
            WHERE h.deviceIdSnapshot = :deviceId
              AND h.deviceStatusSnapshot IS NOT NULL
              AND h.activityTime < :before
            ORDER BY h.activityTime DESC, h.historyId DESC
            """)
    List<ActivityHistory> findLatestEnergyEventBefore(
            @Param("deviceId") Long deviceId,
            @Param("before") LocalDateTime before,
            Pageable pageable);

    @Query("""
            SELECT h
            FROM ActivityHistory h
            WHERE h.deviceIdSnapshot IS NOT NULL
              AND h.deviceStatusSnapshot IS NOT NULL
              AND h.activityTime >= :fromTime
              AND h.activityTime < :untilExclusive
            ORDER BY h.activityTime ASC, h.historyId ASC
            """)
    List<ActivityHistory> findEnergyEventsBetween(
            @Param("fromTime") LocalDateTime fromTime,
            @Param("untilExclusive") LocalDateTime untilExclusive);

    boolean existsByDeviceIdSnapshotAndDeviceStatusSnapshotIsNotNull(Long deviceId);
}
