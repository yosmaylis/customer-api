package com.yrondon.dto;

import jakarta.ws.rs.core.Response;

import java.time.Instant;

public record ErrorResponse(
        int status,
        String error,
        String message,
        Instant timestamp
) {

    public static ErrorResponse of(Response.Status status, String message) {
        return new ErrorResponse(
                status.getStatusCode(),
                status.getReasonPhrase(),
                message,
                Instant.now()
        );
    }
}