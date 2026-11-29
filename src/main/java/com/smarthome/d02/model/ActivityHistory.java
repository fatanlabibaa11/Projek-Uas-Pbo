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
import java.time.LocalDateTime;

/**
 * Mencatat riwayat perubahan status perangkat, jadwal, otomatisasi, dan mode hemat energi.
 */
@Entity
@Table(name = "activity_histories")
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
        } else if (automationRule != null && automationRule.getRoom() != null) {
            this.roomNameSnapshot = automationRule.getRoom().getRoomName();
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
        this.activityType = type.trim().toUpperCase();
        this.description = desc.trim();
        this.activityTime = LocalDateTime.now();
    }

    public static ActivityHistory createRecord(
            String type, String desc, SmartDevice device, AutomationRule automationRule) {
        return new ActivityHistory(type, desc, device, automationRule);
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
