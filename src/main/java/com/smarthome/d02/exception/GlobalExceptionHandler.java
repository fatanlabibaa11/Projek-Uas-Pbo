package com.smarthome.d02.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.ui.Model;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * Penanganan error terpusat untuk endpoint REST (/api/**) dan halaman MVC.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public Object handleNotFound(ResourceNotFoundException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return buildJsonError(HttpStatus.NOT_FOUND, ex.getMessage(), Map.of());
        }
        model.addAttribute("statusCode", 404);
        model.addAttribute("errorTitle", "Data Tidak Ditemukan");
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("activeMenu", "dashboard");
        model.addAttribute("pageTitle", "Tidak Ditemukan");
        return "error/error-page";
    }

    @ExceptionHandler({ValidationException.class, IllegalArgumentException.class})
    public Object handleValidation(RuntimeException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return buildJsonError(HttpStatus.BAD_REQUEST, ex.getMessage(), Map.of());
        }
        model.addAttribute("statusCode", 400);
        model.addAttribute("errorTitle", "Input Tidak Valid");
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("activeMenu", "dashboard");
        model.addAttribute("pageTitle", "Input Tidak Valid");
        return "error/error-page";
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleBeanValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        String firstMessage = fieldErrors.values().stream()
                .findFirst()
                .orElse("Permintaan tidak valid.");
        return buildJsonError(HttpStatus.BAD_REQUEST, firstMessage, fieldErrors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleMalformedJson(HttpMessageNotReadableException ex) {
        return buildJsonError(
                HttpStatus.BAD_REQUEST,
                "Format data permintaan tidak valid. Periksa kembali nilai angka atau status yang dikirim.",
                Map.of()
        );
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri != null && uri.startsWith("/api/");
    }

    private ResponseEntity<ApiErrorResponse> buildJsonError(
            HttpStatus status, String message, Map<String, String> fieldErrors) {
        return ResponseEntity.status(status)
                .body(new ApiErrorResponse(status.value(), message, fieldErrors, LocalDateTime.now()));
    }
}
