package com.example.Authentication_App.service.impl;

import com.example.Authentication_App.dto.UserDto;
import com.example.Authentication_App.service.AuthService;
import com.example.Authentication_App.service.UserService;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class AuthServiceImpl implements AuthService {

    private UserService userService;
    private PasswordEncoder passwordEncoder;

     @Override
    public UserDto registerUser(UserDto userDto) {

         userDto.setPassword(passwordEncoder.encode(userDto.getPassword())); // Encode the password before saving
        return userService.createUser(userDto) ; // Return the registered user details (you can replace this with actual implementation)
    }

}
