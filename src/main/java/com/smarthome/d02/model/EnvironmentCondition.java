package com.smarthome.d02.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Merepresentasikan kondisi lingkungan virtual pada suatu ruangan (komposisi 1..1 dari Room).
 */
@Entity
@Table(name = "environment_conditions")
public class EnvironmentCondition {

    public static final double MIN_TEMPERATURE = -10.0;
    public static final double MAX_TEMPERATURE = 60.0;
    public static final double MIN_LIGHT_INTENSITY = 0.0;
    public static final double MAX_LIGHT_INTENSITY = 10000.0;
    public static final double DARK_THRESHOLD_LUX = 100.0;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long environmentId;

    @Column(nullable = false)
    private double temperature = 27.0;

    @Column(nullable = false)
    private double lightIntensity = 200.0;

    @Column(nullable = false)
    private boolean personPresent = true;

    public EnvironmentCondition() {
    }

    public EnvironmentCondition(double temperature, double lightIntensity, boolean personPresent) {
        setTemperature(temperature);
        setLightIntensity(lightIntensity);
        setPersonPresent(personPresent);
    }

    public Long getEnvironmentId() {
        return environmentId;
    }

    public double getTemperature() {
        return temperature;
    }

    /**
     * Mengatur suhu lingkungan dalam derajat Celcius dengan validasi batas fisik simulasi.
     */
    public void setTemperature(double temperature) {
        if (Double.isNaN(temperature) || temperature < MIN_TEMPERATURE || temperature > MAX_TEMPERATURE) {
            throw new IllegalArgumentException(
                    "Suhu lingkungan harus berada di antara " + MIN_TEMPERATURE + " °C dan " + MAX_TEMPERATURE + " °C.");
        }
        this.temperature = Math.round(temperature * 10.0) / 10.0;
    }

    public double getLightIntensity() {
        return lightIntensity;
    }

    /**
     * Mengatur intensitas cahaya (lux) dengan validasi rentang.
     */
    public void setLightIntensity(double lightIntensity) {
        if (Double.isNaN(lightIntensity)
                || lightIntensity < MIN_LIGHT_INTENSITY
                || lightIntensity > MAX_LIGHT_INTENSITY) {
            throw new IllegalArgumentException(
                    "Intensitas cahaya harus berada di antara " + MIN_LIGHT_INTENSITY + " lx dan "
                            + MAX_LIGHT_INTENSITY + " lx.");
        }
        this.lightIntensity = Math.round(lightIntensity * 10.0) / 10.0;
    }

    public boolean isPersonPresent() {
        return personPresent;
    }

    public void setPersonPresent(boolean personPresent) {
        this.personPresent = personPresent;
    }

    /**
     * Menentukan apakah ruangan tergolong gelap berdasarkan ambang intensitas cahaya.
     */
    public boolean isDark() {
        return this.lightIntensity < DARK_THRESHOLD_LUX;
    }
}
