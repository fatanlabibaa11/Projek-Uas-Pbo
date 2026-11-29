package com.smarthome.d02.service;

import com.smarthome.d02.dto.EnergySummaryDto;

/**
 * Kontrak layanan pemantauan energi listrik (KF-07).
 * Fondasi menyediakan ringkasan daya aktif, estimasi kWh harian, dan estimasi biaya.
 * Dapat diperluas pada tahap berikutnya untuk grafik per periode dan rincian per tipe perangkat.
 */
public interface EnergyService {

    EnergySummaryDto getEnergySummary();

    double calculateDevicePower(Long deviceId);

    double getTariffPerKwh();
}
