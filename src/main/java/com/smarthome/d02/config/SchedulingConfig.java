package com.smarthome.d02.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Mengaktifkan eksekusi scheduler periodik untuk jadwal perangkat otomatis.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "smarthome.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}