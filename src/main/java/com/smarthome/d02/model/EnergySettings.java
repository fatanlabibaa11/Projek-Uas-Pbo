package com.smarthome.d02.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Persisted energy tariff and global energy-saving mode settings.
 */
@Entity
@Table(name = "energy_settings")
public class EnergySettings {

    public static final long SETTINGS_ID = 1L;

    @Id
    private Long settingsId = SETTINGS_ID;

    @Column(nullable = false)
    private double tariffPerKwh;

    @Column(nullable = false)
    private boolean energySavingModeActive;

    public EnergySettings() {
    }

    public EnergySettings(double tariffPerKwh) {
        setTariffPerKwh(tariffPerKwh);
    }

    public Long getSettingsId() {
        return settingsId;
    }

    public void setSettingsId(Long settingsId) {
        if (settingsId == null || settingsId != SETTINGS_ID) {
            throw new IllegalArgumentException("ID pengaturan energi tidak valid.");
        }
        this.settingsId = settingsId;
    }

    public double getTariffPerKwh() {
        return tariffPerKwh;
    }

    public void setTariffPerKwh(double tariffPerKwh) {
        if (!Double.isFinite(tariffPerKwh) || tariffPerKwh < 0) {
            throw new IllegalArgumentException("Tarif listrik per kWh harus berupa angka nol atau lebih.");
        }
        this.tariffPerKwh = tariffPerKwh;
    }

    public boolean isEnergySavingModeActive() {
        return energySavingModeActive;
    }

    public void setEnergySavingModeActive(boolean energySavingModeActive) {
        this.energySavingModeActive = energySavingModeActive;
    }
}
