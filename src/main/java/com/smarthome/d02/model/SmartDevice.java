package com.smarthome.d02.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Kelas abstrak dasar bagi seluruh perangkat pintar (Abstraction & Inheritance).
 * Menyediakan perilaku umum ON/OFF serta kontrak polimorfik perhitungan konsumsi daya.
 */
@Entity
@Table(name = "smart_devices")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "device_type", discriminatorType = DiscriminatorType.STRING)
public abstract class SmartDevice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected Long deviceId;

    @Column(nullable = false, length = 80)
    protected String deviceName;

    @Column(nullable = false)
    protected boolean status;

    @Column(nullable = false)
    protected double powerWatt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    protected Room room;

    @OneToMany(mappedBy = "device", cascade = CascadeType.ALL, orphanRemoval = true)
    protected List<Schedule> schedules = new ArrayList<>();

    protected SmartDevice() {
    }

    protected SmartDevice(String deviceName, double powerWatt, boolean status) {
        setDeviceName(deviceName);
        setPowerWatt(powerWatt);
        this.status = status;
    }

    public Long getDeviceId() {
        return deviceId;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        if (deviceName == null || deviceName.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama perangkat tidak boleh kosong.");
        }
        this.deviceName = deviceName.trim();
    }

    public void turnOn() {
        this.status = true;
    }

    public void turnOff() {
        this.status = false;
    }

    public boolean getStatus() {
        return status;
    }

    public void setStatus(boolean status) {
        this.status = status;
    }

    public double getPowerWatt() {
        return powerWatt;
    }

    public void setPowerWatt(double powerWatt) {
        if (Double.isNaN(powerWatt) || powerWatt < 0) {
            throw new IllegalArgumentException("Daya perangkat (Watt) tidak boleh bernilai negatif.");
        }
        this.powerWatt = powerWatt;
    }

    public Room getRoom() {
        return room;
    }

    protected void setRoom(Room room) {
        this.room = room;
    }

    public List<Schedule> getSchedules() {
        return Collections.unmodifiableList(schedules);
    }

    public void addSchedule(Schedule schedule) {
        if (schedule != null && !schedules.contains(schedule)) {
            schedules.add(schedule);
            schedule.setDevice(this);
        }
    }

    public void removeSchedule(Schedule schedule) {
        if (schedule != null && schedules.remove(schedule)) {
            schedule.setDevice(null);
        }
    }

    /**
     * Menghitung konsumsi daya aktual (dalam Watt) sesuai status dan parameter spesifik subclass.
     */
    public abstract double getPowerConsumption();

    /**
     * Kode tipe perangkat untuk API dan pembeda UI ("LAMP", "AC", "FAN", "TV").
     */
    public abstract String getDeviceType();

    /**
     * Label tipe perangkat yang ramah pengguna dalam bahasa Indonesia.
     */
    public abstract String getDeviceTypeLabel();

    /**
     * Ringkasan parameter kontrol perangkat saat ini.
     */
    public abstract String getControlSummary();

    /**
     * Menentukan apakah perangkat masih esensial ketika mode hemat energi dijalankan.
     */
    public boolean isEssentialForEnergySaving() {
        return false;
    }
}
