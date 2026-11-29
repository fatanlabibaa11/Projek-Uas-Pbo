package com.smarthome.d02.repository;

import com.smarthome.d02.model.Schedule;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository JPA untuk entitas Schedule (kontrak data untuk modul Penjadwalan).
 */
@Repository
public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    List<Schedule> findByDeviceDeviceId(Long deviceId);

    List<Schedule> findByActiveTrue();
}
