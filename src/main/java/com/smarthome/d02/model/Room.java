package com.smarthome.d02.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Merepresentasikan ruangan di rumah pintar.
 * Memiliki relasi komposisi 1..0..* terhadap SmartDevice dan 1..1 terhadap EnvironmentCondition.
 */
@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long roomId;

    @Column(nullable = false, unique = true, length = 60)
    private String roomName;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SmartDevice> devices = new ArrayList<>();

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, optional = false)
    @JoinColumn(name = "environment_id", nullable = false, unique = true)
    private EnvironmentCondition environmentCondition;

    public Room() {
        this.environmentCondition = new EnvironmentCondition();
    }

    public Room(String roomName) {
        setRoomName(roomName);
        this.environmentCondition = new EnvironmentCondition();
    }

    public Room(String roomName, EnvironmentCondition environmentCondition) {
        setRoomName(roomName);
        this.environmentCondition = environmentCondition != null
                ? environmentCondition
                : new EnvironmentCondition();
    }

    public Long getRoomId() {
        return roomId;
    }

    public String getRoomName() {
        return roomName;
    }

    public void setRoomName(String roomName) {
        if (roomName == null || roomName.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama ruangan tidak boleh kosong.");
        }
        String trimmed = roomName.trim();
        if (trimmed.length() < 2 || trimmed.length() > 60) {
            throw new IllegalArgumentException("Nama ruangan harus terdiri dari 2 hingga 60 karakter.");
        }
        this.roomName = trimmed;
    }

    public List<SmartDevice> getDevices() {
        return Collections.unmodifiableList(devices);
    }

    public EnvironmentCondition getEnvironmentCondition() {
        return environmentCondition;
    }

    public void setEnvironmentCondition(EnvironmentCondition environmentCondition) {
        if (environmentCondition == null) {
            throw new IllegalArgumentException("Kondisi lingkungan ruangan tidak boleh null.");
        }
        this.environmentCondition = environmentCondition;
    }

    /**
     * Menambahkan perangkat ke dalam ruangan dan mengikat relasi komposisinya.
     */
    public void addDevice(SmartDevice device) {
        if (device == null) {
            throw new IllegalArgumentException("Perangkat tidak boleh null.");
        }
        if (!devices.contains(device)) {
            devices.add(device);
        }
        device.setRoom(this);
    }

    /**
     * Menghapus perangkat dari ruangan berdasarkan deviceId.
     */
    public void removeDevice(Long deviceId) {
        if (deviceId == null) {
            return;
        }
        devices.removeIf(device -> {
            if (deviceId.equals(device.getDeviceId())) {
                device.setRoom(null);
                return true;
            }
            return false;
        });
    }

    /**
     * Mengembalikan daftar perangkat yang sedang menyala di ruangan ini.
     */
    public List<SmartDevice> getActiveDevices() {
        List<SmartDevice> active = new ArrayList<>();
        for (SmartDevice device : devices) {
            if (device.getStatus()) {
                active.add(device);
            }
        }
        return active;
    }

    /**
     * Menghitung total konsumsi daya aktual (Watt) seluruh perangkat di ruangan secara polimorfik.
     */
    public double getTotalPower() {
        double total = 0.0;
        for (SmartDevice device : devices) {
            total += device.getPowerConsumption();
        }
        return Math.round(total * 10.0) / 10.0;
    }
}
