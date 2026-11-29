package com.smarthome.d02.config;

import com.smarthome.d02.service.ScheduleService;
import java.time.LocalTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Runner periodik yang mengevaluasi seluruh jadwal aktif tanpa eksekusi berulang yang tidak semestinya.
 */
@Component
public class DeviceScheduleRunner {

    private static final Logger log = LoggerFactory.getLogger(DeviceScheduleRunner.class);

    private final ScheduleService scheduleService;

    public DeviceScheduleRunner(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @Scheduled(fixedDelayString = "${smarthome.scheduler.fixed-delay-ms:30000}")
    public void runDueSchedules() {
        int executed = scheduleService.executeDueSchedules(LocalTime.now());
        if (executed > 0) {
            log.info("Scheduler mengeksekusi {} perubahan status perangkat.", executed);
        }
    }
}