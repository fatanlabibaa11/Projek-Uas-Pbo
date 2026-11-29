package com.smarthome.d02.exception;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Payload respons error terstruktur untuk endpoint REST (/api/**).
 */
public record ApiErrorResponse(
        int status,
        String message,
        Map<String, String> fieldErrors,
        LocalDateTime timestamp
) {
}
