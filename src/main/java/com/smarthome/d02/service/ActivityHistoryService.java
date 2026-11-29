package com.smarthome.d02.service;

import com.smarthome.d02.dto.ActivityHistoryItemDto;
import com.smarthome.d02.model.AutomationRule;
import com.smarthome.d02.model.SmartDevice;
import java.time.LocalDate;
import java.util.List;

/**
 * Kontrak layanan pencatatan dan pembacaan riwayat aktivitas (KF-08).
 * Diimplementasikan pada tahap fondasi untuk pencatatan perubahan status perangkat
 * dan siap diperluas untuk filter periode, sumber, serta ruangan pada tahap berikutnya.
 */
public interface ActivityHistoryService {

    ActivityHistoryItemDto recordDeviceActivity(String activityType, String description, SmartDevice device);

    ActivityHistoryItemDto recordAutomationActivity(String description, SmartDevice device, AutomationRule rule);

    ActivityHistoryItemDto recordSystemActivity(String activityType, String description, String roomName);

    ActivityHistoryItemDto recordSystemActivity(
            String activityType, String description, String roomName, Long roomId);

    List<ActivityHistoryItemDto> getRecentActivities(int limit);

    List<ActivityHistoryItemDto> getAllActivities();

    List<ActivityHistoryItemDto> findActivities(
            LocalDate fromDate, LocalDate toDate, Long roomId, Long deviceId, String activityType);
}
