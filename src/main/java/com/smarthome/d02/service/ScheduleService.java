package com.smarthome.d02.service;

import com.smarthome.d02.model.Schedule;
import java.time.LocalTime;
import java.util.List;

/**
 * Kontrak layanan penjadwalan perangkat otomatis (KF-04).
 */
public interface ScheduleService {

    List<Schedule> getAllSchedules();

    List<Schedule> getSchedulesByDevice(Long deviceId);

    Schedule getScheduleById(Long scheduleId);

    Schedule createSchedule(Long deviceId, LocalTime onTime, LocalTime offTime, boolean repeatDaily);

    Schedule updateSchedule(
            Long scheduleId, Long deviceId, LocalTime onTime, LocalTime offTime, boolean active, boolean repeatDaily);

    Schedule toggleSchedule(Long scheduleId, boolean active);

    void deleteSchedule(Long scheduleId);

    int executeDueSchedules(LocalTime currentTime);
}