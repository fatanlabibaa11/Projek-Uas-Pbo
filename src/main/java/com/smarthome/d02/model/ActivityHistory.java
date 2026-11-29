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
import jakarta.persistence.Index;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Mencatat riwayat perubahan status perangkat, jadwal, otomatisasi, dan mode hemat energi.
 */
@Entity
@Table(name = "activity_histories", indexes = {
        @Index(name = "idx_activity_device_time", columnList = "device_id_snapshot, activity_time, history_id")
})
public class ActivityHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long historyId;

    @Column(nullable = false, length = 30)
    private String activityType;

    @Column(nullable = false)
    private LocalDateTime activityTime;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(length = 60)
    private String roomNameSnapshot;

    @Column
    private Long roomIdSnapshot;

    @Column
    private Long deviceIdSnapshot;

    @Column(length = 80)
    private String deviceNameSnapshot;

    @Column(length = 20)
    private String deviceTypeSnapshot;

    @Column
    private Boolean deviceStatusSnapshot;

    @Column
    private Double devicePowerWattSnapshot;

    @Column
    private Boolean telemetryBaseline;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id")
    private SmartDevice device;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_id")
    private AutomationRule automationRule;

    public ActivityHistory() {
    }

    public ActivityHistory(String activityType, String description, SmartDevice device, AutomationRule automationRule) {
        record(activityType, description);
        this.device = device;
        this.automationRule = automationRule;
        if (device != null && device.getRoom() != null) {
            this.roomNameSnapshot = device.getRoom().getRoomName();
            this.roomIdSnapshot = device.getRoom().getRoomId();
        } else if (automationRule != null && automationRule.getRoom() != null) {
            this.roomNameSnapshot = automationRule.getRoom().getRoomName();
            this.roomIdSnapshot = automationRule.getRoom().getRoomId();
        }
        if (device != null) {
            this.deviceIdSnapshot = device.getDeviceId();
            this.deviceNameSnapshot = device.getDeviceName();
            this.deviceTypeSnapshot = device.getDeviceType();
            this.deviceStatusSnapshot = device.getStatus();
            this.devicePowerWattSnapshot = device.getPowerConsumption();
        }
    }

    /**
     * Mengisi tipe, waktu saat ini, dan deskripsi aktivitas sesuai kontrak UML.
     */
    public void record(String type, String desc) {
        if (type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("Tipe aktivitas tidak boleh kosong.");
        }
        if (desc == null || desc.trim().isEmpty()) {
            throw new IllegalArgumentException("Deskripsi aktivitas tidak boleh kosong.");
        }
        this.activityType = type.trim().toUpperCase(Locale.ROOT);
        this.description = desc.trim();
        this.activityTime = LocalDateTime.now();
    }

    public static ActivityHistory createRecord(
            String type, String desc, SmartDevice device, AutomationRule automationRule) {
        return new ActivityHistory(type, desc, device, automationRule);
    }

    public static ActivityHistory createTelemetryBaseline(SmartDevice device) {
        ActivityHistory baseline = new ActivityHistory(
                "SYSTEM", "Snapshot awal monitoring energi", device, null);
        baseline.telemetryBaseline = true;
        return baseline;
    }

    public Long getHistoryId() {
        return historyId;
    }

    public String getActivityType() {
        return activityType;
    }

    public void setActivityType(String activityType) {
        this.activityType = activityType;
    }

    public LocalDateTime getActivityTime() {
        return activityTime;
    }

    public void setActivityTime(LocalDateTime activityTime) {
        this.activityTime = activityTime;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRoomNameSnapshot() {
        return roomNameSnapshot;
    }

    public void setRoomNameSnapshot(String roomNameSnapshot) {
        this.roomNameSnapshot = roomNameSnapshot;
    }

    public Long getRoomIdSnapshot() {
        return roomIdSnapshot;
    }

    public void setRoomIdSnapshot(Long roomIdSnapshot) {
        this.roomIdSnapshot = roomIdSnapshot;
    }

    public Long getDeviceIdSnapshot() {
        return deviceIdSnapshot;
    }

    public void setDeviceIdSnapshot(Long deviceIdSnapshot) {
        this.deviceIdSnapshot = deviceIdSnapshot;
    }

    public String getDeviceNameSnapshot() {
        return deviceNameSnapshot;
    }

    public void setDeviceNameSnapshot(String deviceNameSnapshot) {
        this.deviceNameSnapshot = deviceNameSnapshot;
    }

    public String getDeviceTypeSnapshot() {
        return deviceTypeSnapshot;
    }

    public void setDeviceTypeSnapshot(String deviceTypeSnapshot) {
        this.deviceTypeSnapshot = deviceTypeSnapshot;
    }

    public Boolean getDeviceStatusSnapshot() {
        return deviceStatusSnapshot;
    }

    public void setDeviceStatusSnapshot(Boolean deviceStatusSnapshot) {
        this.deviceStatusSnapshot = deviceStatusSnapshot;
    }

    public Double getDevicePowerWattSnapshot() {
        return devicePowerWattSnapshot;
    }

    public void setDevicePowerWattSnapshot(Double devicePowerWattSnapshot) {
        this.devicePowerWattSnapshot = devicePowerWattSnapshot;
    }

    public boolean isTelemetryBaseline() {
        return Boolean.TRUE.equals(telemetryBaseline);
    }

    public SmartDevice getDevice() {
        return device;
    }

    public void setDevice(SmartDevice device) {
        this.device = device;
    }

    public AutomationRule getAutomationRule() {
        return automationRule;
    }

    public void setAutomationRule(AutomationRule automationRule) {
        this.automationRule = automationRule;
    }
}
