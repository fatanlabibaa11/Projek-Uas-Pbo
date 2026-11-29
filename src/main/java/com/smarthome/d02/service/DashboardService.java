package com.smarthome.d02.service;

import com.smarthome.d02.dto.DashboardSummaryDto;

/**
 * Kontrak layanan agregasi data Dashboard utama (KF-01).
 */
public interface DashboardService {

    DashboardSummaryDto getDashboardSummary();
}
