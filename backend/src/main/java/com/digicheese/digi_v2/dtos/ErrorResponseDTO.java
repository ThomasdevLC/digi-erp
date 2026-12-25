package com.digicheese.digi_v2.dtos;

import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;

public record ErrorResponseDTO(
        Instant timestamp, int status, String error, String message, String path, Map<String, String> fieldErrors) {

    public ErrorResponseDTO(HttpStatus status, String message, String path, Map<String, String> fieldErrors) {
        this(Instant.now(), status.value(), status.getReasonPhrase(), message, path, fieldErrors);
    }
}
