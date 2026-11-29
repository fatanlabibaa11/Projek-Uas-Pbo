package com.smarthome.d02.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Payload permintaan ubah status daya (ON/OFF) perangkat.
 */
public class DevicePowerRequest {

    @NotNull(message = "Status daya perangkat (true/false) wajib diisi.")
    private Boolean status;

    public DevicePowerRequest() {
    }

    public DevicePowerRequest(Boolean status) {
        this.status = status;
    }

    public Boolean getStatus() {
        return status;
    }

    public void setStatus(Boolean status) {
        this.status = status;
    }
}
