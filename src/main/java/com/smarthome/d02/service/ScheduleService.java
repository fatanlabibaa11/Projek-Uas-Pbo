package com.smarthome.d02.service;

import com.smarthome.d02.model.Schedule;
import java.time.LocalTime;
import java.util.List;

/**
 * Kontrak layanan penjadwalan perangkat otomatis (KF-04) untuk implementasi tahap berikutnya.
 * <p>
 * Panduan integrasi:
 * <ul>
 *   <li>Gunakan {@link com.smarthome.d02.repository.ScheduleRepository} dan entitas {@link Schedule}.</li>
 *   <li>Panggil {@link Schedule#execute(LocalTime)} untuk mengevaluasi jadwal lintas tengah malam.</li>
 *   <li>Catat perubahan perangkat ke {@link ActivityHistoryService#recordDeviceActivity(String, String, com.smarthome.d02.model.SmartDevice)}
 *       dengan tipe {@code "SCHEDULE"}.</li>
 * </ul>
 */
public interface ScheduleService {

    List<Schedule> getAllSchedules();

    List<Schedule> getSchedulesByDevice(Long deviceId);

    Schedule createSchedule(Long deviceId, LocalTime onTime, LocalTime offTime, boolean repeatDaily);

    Schedule toggleSchedule(Long scheduleId, boolean active);

    void deleteSchedule(Long scheduleId);

    int executeDueSchedules(LocalTime currentTime);
}
