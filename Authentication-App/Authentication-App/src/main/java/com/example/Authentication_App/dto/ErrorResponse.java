package com.example.Authentication_App.dto;

import org.springframework.http.HttpStatus;

public record ErrorResponse(
        String message,
        HttpStatus status
        //int status,
) {
}
