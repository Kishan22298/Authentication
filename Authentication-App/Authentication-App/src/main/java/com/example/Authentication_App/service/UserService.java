package com.example.Authentication_App.service;

import com.example.Authentication_App.dto.UserDto;

public interface UserService {

    UserDto createUser(UserDto userDto);

    UserDto getUserById(String id);

    UserDto getUserByEmail(String email);

    void deleteUser(String id);

    UserDto updateUser(String id, UserDto userDto);

    Iterable<UserDto> getAllUsers();

}
