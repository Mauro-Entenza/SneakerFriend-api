package com.sneakerfriend.api.exception;

import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path
) {
    public static ApiError de(HttpStatus status, String mensaje, String ruta) {
        return new ApiError(LocalDateTime.now(), status.value(), status.getReasonPhrase(), mensaje, ruta);
    }
}
