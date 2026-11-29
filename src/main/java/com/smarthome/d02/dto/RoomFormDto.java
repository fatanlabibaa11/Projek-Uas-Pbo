package com.smarthome.d02.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Form DTO untuk tambah dan ubah ruangan.
 */
public class RoomFormDto {

    @NotBlank(message = "Nama ruangan wajib diisi.")
    @Size(min = 2, max = 60, message = "Nama ruangan harus terdiri dari 2 hingga 60 karakter.")
    private String roomName;

    public RoomFormDto() {
    }

    public RoomFormDto(String roomName) {
        this.roomName = roomName;
    }

    public String getRoomName() {
        return roomName;
    }

    public void setRoomName(String roomName) {
        this.roomName = roomName;
    }
}
