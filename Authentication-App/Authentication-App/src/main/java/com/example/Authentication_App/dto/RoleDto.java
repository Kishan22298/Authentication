package com.example.Authentication_App.dto;

import jakarta.persistence.Column;
import lombok.*;

import java.util.UUID;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder

public class RoleDto {

    private UUID id;
    private String name;

}
