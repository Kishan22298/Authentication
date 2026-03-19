package com.example.Authentication_App.dto;

import java.time.OffsetDateTime;

public record ErrorApi(
        String message,
        String error,
        int status,
        OffsetDateTime timestamp,
        String path
) {
        public ErrorApi(int status, String message, String error, String path) {
                this(message, error, status, OffsetDateTime.now(), path);
        }
}
