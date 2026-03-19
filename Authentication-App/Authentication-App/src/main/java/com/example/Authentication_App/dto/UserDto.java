package com.example.Authentication_App.dto;

import com.example.Authentication_App.entity.Provider;
import com.example.Authentication_App.entity.Role;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.UUID;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder

public class UserDto {

    private UUID id;
    private String username;
    private String password;
    private String email;
    private String image;
    private boolean enabled=true;
    private Instant createdAt=Instant.now();
    private Instant updatedAt=Instant.now();
    private Provider provider=Provider.LOCAL;
    HashSet<RoleDto> roles=new HashSet<>();

}
