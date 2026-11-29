package com.smarthome.d02.exception;

/**
 * Exception untuk pelanggaran validasi domain atau input pengguna.
 */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
