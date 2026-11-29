package com.smarthome.d02.service.impl;

import com.smarthome.d02.exception.ResourceNotFoundException;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.model.Schedule;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.repository.ScheduleRepository;
import com.smarthome.d02.repository.SmartDeviceRepository;
import com.smarthome.d02.service.ActivityHistoryService;
import com.smarthome.d02.service.ScheduleService;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementasi layanan penjadwalan otomatis perangkat pintar (KF-04).
 * <p>
 * Mendukung jadwal lintas tengah malam (misalnya 18:00 -> 06:00) serta mencegah eksekusi
 * berulang pada jendela waktu yang sama dengan menyimpan state transisi terakhir per jadwal.
 */
@Service
@Transactional
public class ScheduleServiceImpl implements ScheduleService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final ScheduleRepository scheduleRepository;
    private final SmartDeviceRepository smartDeviceRepository;
    private final ActivityHistoryService activityHistoryService;

    /**
     * Menyimpan state terakhir (true = ON window, false = OFF window) yang telah diproses
     * oleh scheduler untuk masing-masing scheduleId agar jadwal yang sama tidak dieksekusi
     * berulang kali secara tidak semestinya dalam rentang jendela yang sama.
     */
    private final Map<Long, Boolean> lastProcessedWindowState = new ConcurrentHashMap<>();

    public ScheduleServiceImpl(
            ScheduleRepository scheduleRepository,
            SmartDeviceRepository smartDeviceRepository,
            ActivityHistoryService activityHistoryService) {
        this.scheduleRepository = scheduleRepository;
        this.smartDeviceRepository = smartDeviceRepository;
        this.activityHistoryService = activityHistoryService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Schedule> getAllSchedules() {
        return scheduleRepository.findAllWithDeviceAndRoom();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Schedule> getSchedulesByDevice(Long deviceId) {
        if (deviceId == null) {
            throw new ValidationException("ID perangkat tidak boleh kosong.");
        }
        return scheduleRepository.findByDeviceIdWithDeviceAndRoom(deviceId);
    }

    @Override
    @Transactional(readOnly = true)
    public Schedule getScheduleById(Long scheduleId) {
        return scheduleRepository.findByIdWithDeviceAndRoom(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Jadwal dengan ID " + scheduleId + " tidak ditemukan."));
    }

    @Override
    public Schedule createSchedule(Long deviceId, LocalTime onTime, LocalTime offTime, boolean repeatDaily) {
        validateScheduleInput(deviceId, onTime, offTime);

        SmartDevice device = smartDeviceRepository.findById(deviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Perangkat dengan ID " + deviceId + " tidak ditemukan."));

        ensureNoDuplicateSchedule(deviceId, onTime, offTime, null);

        Schedule schedule = new Schedule();
        schedule.createSchedule(device, onTime, offTime);
        schedule.setRepeatDaily(repeatDaily);

        Schedule saved = scheduleRepository.save(schedule);
        lastProcessedWindowState.remove(saved.getScheduleId());

        String roomName = device.getRoom() != null ? device.getRoom().getRoomName() : "Sistem";
        activityHistoryService.recordSystemActivity(
                "SCHEDULE",
                "Jadwal dibuat untuk " + device.getDeviceName()
                        + " (" + formatTime(onTime) + " - " + formatTime(offTime) + ")",
                roomName
        );
        return saved;
    }

    @Override
    public Schedule updateSchedule(
            Long scheduleId, Long deviceId, LocalTime onTime, LocalTime offTime, boolean active, boolean repeatDaily) {
        validateScheduleInput(deviceId, onTime, offTime);

        Schedule schedule = scheduleRepository.findByIdWithDeviceAndRoom(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Jadwal dengan ID " + scheduleId + " tidak ditemukan."));

        SmartDevice targetDevice = smartDeviceRepository.findById(deviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Perangkat dengan ID " + deviceId + " tidak ditemukan."));

        ensureNoDuplicateSchedule(deviceId, onTime, offTime, scheduleId);

        if (schedule.getDevice() != null && !schedule.getDevice().getDeviceId().equals(targetDevice.getDeviceId())) {
            schedule.getDevice().removeSchedule(schedule);
            targetDevice.addSchedule(schedule);
        }

        schedule.setOnTime(onTime);
        schedule.setOffTime(offTime);
        schedule.setActive(active);
        schedule.setRepeatDaily(repeatDaily);

        Schedule saved = scheduleRepository.save(schedule);
        lastProcessedWindowState.remove(saved.getScheduleId());

        String roomName = targetDevice.getRoom() != null ? targetDevice.getRoom().getRoomName() : "Sistem";
        activityHistoryService.recordSystemActivity(
                "SCHEDULE",
                "Jadwal diperbarui untuk " + targetDevice.getDeviceName()
                        + " (" + formatTime(onTime) + " - " + formatTime(offTime) + ")",
                roomName
        );
        return saved;
    }

    @Override
    public Schedule toggleSchedule(Long scheduleId, boolean active) {
        Schedule schedule = scheduleRepository.findByIdWithDeviceAndRoom(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Jadwal dengan ID " + scheduleId + " tidak ditemukan."));

        schedule.setActive(active);
        Schedule saved = scheduleRepository.save(schedule);
        lastProcessedWindowState.remove(scheduleId);

        SmartDevice device = saved.getDevice();
        String roomName = (device != null && device.getRoom() != null) ? device.getRoom().getRoomName() : "Sistem";
        String deviceName = device != null ? device.getDeviceName() : "Perangkat";
        activityHistoryService.recordSystemActivity(
                "SCHEDULE",
                "Jadwal " + deviceName + " " + (active ? "diaktifkan" : "dinonaktifkan"),
                roomName
        );
        return saved;
    }

    @Override
    public void deleteSchedule(Long scheduleId) {
        Schedule schedule = scheduleRepository.findByIdWithDeviceAndRoom(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Jadwal dengan ID " + scheduleId + " tidak ditemukan."));

        SmartDevice device = schedule.getDevice();
        String roomName = (device != null && device.getRoom() != null) ? device.getRoom().getRoomName() : "Sistem";
        String deviceName = device != null ? device.getDeviceName() : "Perangkat";
        String timeRange = formatTime(schedule.getOnTime()) + " - " + formatTime(schedule.getOffTime());

        schedule.deleteSchedule();
        scheduleRepository.delete(schedule);
        lastProcessedWindowState.remove(scheduleId);

        activityHistoryService.recordSystemActivity(
                "SCHEDULE",
                "Jadwal " + deviceName + " (" + timeRange + ") dihapus",
                roomName
        );
    }

    @Override
    public int executeDueSchedules(LocalTime currentTime) {
        if (currentTime == null) {
            throw new ValidationException("Waktu evaluasi jadwal tidak boleh kosong.");
        }

        List<Schedule> activeSchedules = scheduleRepository.findActiveWithDeviceAndRoom();
        int executedCount = 0;

        for (Schedule schedule : activeSchedules) {
            Long id = schedule.getScheduleId();
            boolean shouldBeOn = isWithinOnWindow(schedule, currentTime);
            Boolean previousWindowState = lastProcessedWindowState.get(id);

            // Cegah eksekusi berulang pada jendela waktu (ON/OFF) yang sama
            if (previousWindowState != null && previousWindowState == shouldBeOn) {
                continue;
            }

            boolean changed = schedule.execute(currentTime);
            lastProcessedWindowState.put(id, shouldBeOn);

            if (changed) {
                SmartDevice device = schedule.getDevice();
                smartDeviceRepository.save(device);

                String actionText = device.getStatus() ? "dinyalakan" : "dimatikan";
                String description = device.getDeviceName() + " " + actionText
                        + " otomatis oleh jadwal (" + formatTime(schedule.getOnTime())
                        + " - " + formatTime(schedule.getOffTime()) + ") pada " + formatTime(currentTime);
                activityHistoryService.recordDeviceActivity("SCHEDULE", description, device);
                executedCount++;

                // Jika jadwal satu kali (repeatDaily = false) dan baru saja menyelesaikan fase OFF, nonaktifkan jadwal
                if (!schedule.isRepeatDaily() && !shouldBeOn) {
                    schedule.setActive(false);
                    scheduleRepository.save(schedule);
                }
            }
        }

        return executedCount;
    }

    private void validateScheduleInput(Long deviceId, LocalTime onTime, LocalTime offTime) {
        if (deviceId == null) {
            throw new ValidationException("Perangkat target jadwal wajib dipilih.");
        }
        if (onTime == null || offTime == null) {
            throw new ValidationException("Jam menyala dan jam mati wajib diisi.");
        }
        if (onTime.equals(offTime)) {
            throw new ValidationException("Jam menyala dan jam mati tidak boleh sama.");
        }
    }

    private void ensureNoDuplicateSchedule(Long deviceId, LocalTime onTime, LocalTime offTime, Long excludeScheduleId) {
        List<Schedule> existingSchedules = scheduleRepository.findByDeviceDeviceId(deviceId);
        boolean duplicate = existingSchedules.stream()
                .filter(s -> excludeScheduleId == null || !s.getScheduleId().equals(excludeScheduleId))
                .anyMatch(s -> onTime.equals(s.getOnTime()) && offTime.equals(s.getOffTime()));

        if (duplicate) {
            throw new ValidationException("Jadwal dengan jam menyala dan jam mati yang sama sudah terdaftar untuk perangkat ini.");
        }
    }

    private boolean isWithinOnWindow(Schedule schedule, LocalTime currentTime) {
        LocalTime onTime = schedule.getOnTime();
        LocalTime offTime = schedule.getOffTime();
        if (onTime.isBefore(offTime)) {
            return !currentTime.isBefore(onTime) && currentTime.isBefore(offTime);
        }
        // Mendukung jadwal lintas tengah malam (contoh 18:00 -> 06:00)
        return !currentTime.isBefore(onTime) || currentTime.isBefore(offTime);
    }

    private String formatTime(LocalTime time) {
        return time != null ? time.format(TIME_FORMATTER) : "--:--";
    }
}