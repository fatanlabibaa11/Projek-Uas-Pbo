package com.smarthome.d02.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalTime;

/**
 * Merepresentasikan jadwal menyala dan mati otomatis untuk suatu SmartDevice (Agregasi 1..0..*).
 */
@Entity
@Table(name = "schedules")
public class Schedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long scheduleId;

    @Column(nullable = false)
    private LocalTime onTime;

    @Column(nullable = false)
    private LocalTime offTime;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private boolean repeatDaily = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "device_id", nullable = false)
    private SmartDevice device;

    public Schedule() {
    }

    public Schedule(SmartDevice device, LocalTime onTime, LocalTime offTime) {
        createSchedule(device, onTime, offTime);
    }

    public Long getScheduleId() {
        return scheduleId;
    }

    public LocalTime getOnTime() {
        return onTime;
    }

    public void setOnTime(LocalTime onTime) {
        if (onTime == null) {
            throw new IllegalArgumentException("Waktu menyala tidak boleh kosong.");
        }
        this.onTime = onTime;
    }

    public LocalTime getOffTime() {
        return offTime;
    }

    public void setOffTime(LocalTime offTime) {
        if (offTime == null) {
            throw new IllegalArgumentException("Waktu mati tidak boleh kosong.");
        }
        this.offTime = offTime;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isRepeatDaily() {
        return repeatDaily;
    }

    public void setRepeatDaily(boolean repeatDaily) {
        this.repeatDaily = repeatDaily;
    }

    public SmartDevice getDevice() {
        return device;
    }

    public void setDevice(SmartDevice device) {
        this.device = device;
    }

    /**
     * Menginisialisasi jadwal untuk perangkat target sesuai kontrak UML.
     */
    public void createSchedule(SmartDevice targetDevice, LocalTime onTime, LocalTime offTime) {
        if (targetDevice == null) {
            throw new IllegalArgumentException("Perangkat target jadwal wajib dipilih.");
        }
        if (onTime == null || offTime == null) {
            throw new IllegalArgumentException("Waktu menyala dan waktu mati wajib diisi.");
        }
        if (onTime.equals(offTime)) {
            throw new IllegalArgumentException("Waktu menyala dan waktu mati tidak boleh sama.");
        }
        this.onTime = onTime;
        this.offTime = offTime;
        this.active = true;
        targetDevice.addSchedule(this);
    }

    /**
     * Menonaktifkan dan melepaskan jadwal dari perangkat.
     */
    public void deleteSchedule() {
        this.active = false;
        if (this.device != null) {
            this.device.removeSchedule(this);
        }
    }

    /**
     * Mengeksekusi jadwal terhadap waktu saat ini, mendukung rentang lintas tengah malam (misal 18:00 -> 06:00).
     */
    public boolean execute(LocalTime currentTime) {
        if (!active || device == null || onTime == null || offTime == null || currentTime == null) {
            return false;
        }
        boolean shouldBeOn = isWithinOnWindow(currentTime);
        if (shouldBeOn && !device.getStatus()) {
            device.turnOn();
            return true;
        }
        if (!shouldBeOn && device.getStatus()) {
            device.turnOff();
            return true;
        }
        return false;
    }

    private boolean isWithinOnWindow(LocalTime currentTime) {
        if (onTime.isBefore(offTime)) {
            return !currentTime.isBefore(onTime) && currentTime.isBefore(offTime);
        }
        // Jadwal lintas tengah malam (contoh 18:00 -> 06:00)
        return !currentTime.isBefore(onTime) || currentTime.isBefore(offTime);
    }
}
