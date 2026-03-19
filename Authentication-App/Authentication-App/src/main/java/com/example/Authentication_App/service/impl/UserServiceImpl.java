package com.example.Authentication_App.service.impl;

import com.example.Authentication_App.config.AppConstant;
import com.example.Authentication_App.dto.UserDto;
import com.example.Authentication_App.entity.Provider;
import com.example.Authentication_App.entity.Role;
import com.example.Authentication_App.entity.User;
import com.example.Authentication_App.exceptions.ResourceNotFoundException;
import com.example.Authentication_App.repository.RoleRepository;
import com.example.Authentication_App.repository.UserRepository;
import com.example.Authentication_App.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor

public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    ModelMapper modelMapper = new ModelMapper();
    private final RoleRepository roleRepository;

    @Override
    @Transactional
    public UserDto createUser(UserDto userDto) {

        if(userDto.getEmail()==null){
            throw new IllegalArgumentException("Email is required");
        }

        if(userRepository.existsByEmail(userDto.getEmail())){
            throw new IllegalArgumentException("Email already exists");
        }

        User user = modelMapper.map(userDto, User.class);
        user.setProvider(userDto.getProvider()!=null?userDto.getProvider(): Provider.LOCAL);
        Role role = roleRepository.findByName("ROLE_"+AppConstant.ROLE_GUEST).orElse(null);
        user.getRoles().add(role);
        User savedUser = userRepository.save(user);
        return modelMapper.map(savedUser, UserDto.class);

    }

    @Override
    public UserDto getUserById(String id) {
        User user = userRepository.findById(UUID.fromString(id)).orElseThrow(()->new IllegalArgumentException("User not found"));
        return modelMapper.map(user, UserDto.class);
    }

    @Override
    public UserDto getUserByEmail(String email) {
        User user = userRepository.findByEmail(email).orElseThrow(()->new IllegalArgumentException("User not found"));
        return modelMapper.map(user, UserDto.class);
    }

    @Override
    public void deleteUser(String id) {
        User user = userRepository.findById(UUID.fromString(id)).orElseThrow(()->new ResourceNotFoundException("User not found"));
        userRepository.delete(user);
    }

    @Override
    public UserDto updateUser(String id, UserDto userDto) {
        User user = userRepository.findById(UUID.fromString(id)).orElseThrow(()->new IllegalArgumentException("User not found"));
        user.setUsername(userDto.getUsername()!=null?userDto.getUsername():user.getUsername());
        user.setPassword(userDto.getPassword()!=null?userDto.getPassword():user.getPassword());
        user.setEmail(userDto.getEmail()!=null?userDto.getEmail():user.getEmail());
        user.setImage(userDto.getImage()!=null?userDto.getImage():user.getImage());
        user.setEnabled(userDto.isEnabled());
        user.setProvider(userDto.getProvider()!=null?userDto.getProvider():user.getProvider());
        User updatedUser = userRepository.save(user);
        return modelMapper.map(updatedUser, UserDto.class);
    }

    @Override
    @Transactional
    public Iterable<UserDto> getAllUsers() {
        return userRepository.findAll().stream().map(user -> modelMapper.map(user, UserDto.class)).toList();
    }
}
