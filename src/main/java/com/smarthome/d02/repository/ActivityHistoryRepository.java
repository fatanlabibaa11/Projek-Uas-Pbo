package com.smarthome.d02.repository;

import com.smarthome.d02.model.ActivityHistory;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/**
 * Repository JPA untuk entitas ActivityHistory.
 */
@Repository
public interface ActivityHistoryRepository extends JpaRepository<ActivityHistory, Long> {

    @Query("""
            SELECT h
            FROM ActivityHistory h
            ORDER BY h.activityTime DESC, h.historyId DESC
            """)
    List<ActivityHistory> findRecent(Pageable pageable);

    List<ActivityHistory> findAllByOrderByActivityTimeDescHistoryIdDesc();

    List<ActivityHistory> findByDeviceDeviceId(Long deviceId);
}
