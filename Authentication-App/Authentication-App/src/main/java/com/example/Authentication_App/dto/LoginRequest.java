package com.example.Authentication_App.dto;


import jakarta.validation.constraints.Email;
import org.hibernate.validator.constraints.Length;

public record LoginRequest(String email, String password) {

}
