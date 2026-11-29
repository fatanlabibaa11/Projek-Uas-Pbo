package com.smarthome.d02.exception;

/**
 * Exception ketika entitas yang diminta tidak ditemukan di database.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
