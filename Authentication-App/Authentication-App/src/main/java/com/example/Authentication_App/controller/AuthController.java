package com.example.Authentication_App.controller;

import com.example.Authentication_App.dto.LoginRequest;
import com.example.Authentication_App.dto.RefreshTokenRequest;
import com.example.Authentication_App.dto.TokenResponse;
import com.example.Authentication_App.dto.UserDto;
import com.example.Authentication_App.entity.RefreshToken;
import com.example.Authentication_App.entity.User;
import com.example.Authentication_App.exceptions.ResourceNotFoundException;
import com.example.Authentication_App.repository.RefreshTokenRepository;
import com.example.Authentication_App.repository.UserRepository;
import com.example.Authentication_App.security.CookieService;
import com.example.Authentication_App.security.JwtService;
import com.example.Authentication_App.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.method.P;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    private final AuthenticationManager authenticationManager;

    private final UserRepository userRepository;

    private final JwtService jwtService;

    private final ModelMapper modelMapper;

    private final RefreshTokenRepository refreshTokenRepository;

    private final CookieService cookieService;

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> loginUser(@RequestBody LoginRequest loginRequest, HttpServletResponse response) {

        Authentication authentication = authentication(loginRequest);
        User user = userRepository.findByEmail(loginRequest.email()).orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + loginRequest.email()));
        if(!user.isEnabled()){
            throw new DisabledException("User account is disabled");
        }
        //Refresh token is generated in the filter and sent in the response header, so we only need to generate access token here
        String jti = UUID.randomUUID().toString();
        var refreshToken = RefreshToken.builder()
                .jti(jti)
                .user(user)
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(jwtService.getRefreshTtlSeconds()))
                .revoked(false)
                .build();

        refreshTokenRepository.save(refreshToken);

        //generate access token
        String accessToken = jwtService.generateAccessToken(user);
        String refreshTokenString = jwtService.generateRefreshToken(user, refreshToken.getJti());

        //Attach refresh token in the cookie
        cookieService.attachRefreshCookie(response, refreshTokenString, (int)jwtService.getRefreshTtlSeconds());
        cookieService.addNoStoreHeaders(response);

        TokenResponse tokenResponse= TokenResponse.of(accessToken, null, jwtService.getAccessTtlSeconds(), modelMapper.map(user, UserDto.class));
        return new ResponseEntity<>(tokenResponse, HttpStatus.OK);
    }

    private Authentication authentication(LoginRequest loginRequest) {
        try{
            return authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.email(),
                            loginRequest.password()
                    )
            );
        }catch (Exception e){
            throw new BadCredentialsException("Invalid email or password");
        }
    }

    //access and refresh token ko renew karne ke liye api banayenge

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refreshToken(
            HttpServletResponse response,
            @RequestBody(required = false) RefreshTokenRequest refreshTokenRequest,
            HttpServletRequest request) {

        String refreshToken = readRefreshTokenFromRequest(request, refreshTokenRequest).orElseThrow(()-> new BadCredentialsException("Refresh token is missing"));

        if(!jwtService.isRefreshToken(refreshToken)){
            throw new BadCredentialsException("Invalid refresh token");
        }

        String jti = jwtService.getJti(refreshToken);
        UUID id =  jwtService.getUserId(refreshToken);
        RefreshToken storeRefreshToken = refreshTokenRepository.findByJti(jti).orElseThrow(()-> new BadCredentialsException("Invalid refresh token"));

        if(storeRefreshToken.isRevoked() || storeRefreshToken.getExpiresAt().isBefore(Instant.now())){
            throw new BadCredentialsException("Refresh token is expired or revoked");
        }

        if(!storeRefreshToken.getUser().getId().equals(id)){
            throw new BadCredentialsException("Invalid refresh token");
        }

        // refresh token rotate
        String newJti = UUID.randomUUID().toString();
        storeRefreshToken.setRevoked(true);
        storeRefreshToken.setReplacedByToken(newJti);
        refreshTokenRepository.save(storeRefreshToken);

        User user = storeRefreshToken.getUser();
        RefreshToken newRefreshToken = RefreshToken.builder()
                .jti(newJti)
                .user(user)
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(jwtService.getRefreshTtlSeconds()))
                .revoked(false)
                .build();
        refreshTokenRepository.save(newRefreshToken);

        String newAccessToken = jwtService.generateAccessToken(user);
        String newRefreshTokenString = jwtService.generateRefreshToken(user, newJti);

        //Attach new refresh token in the cookie
        cookieService.attachRefreshCookie(response, newRefreshTokenString, (int)jwtService.getRefreshTtlSeconds());
        cookieService.addNoStoreHeaders(response);
        return new ResponseEntity<>(TokenResponse.of(newAccessToken, newRefreshTokenString, jwtService.getAccessTtlSeconds(), modelMapper.map(user, UserDto.class)), HttpStatus.OK);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = readRefreshTokenFromRequest(request, null).orElse(null);
        if(refreshToken != null && jwtService.isRefreshToken(refreshToken)){
            String jti = jwtService.getJti(refreshToken);
            RefreshToken storeRefreshToken = refreshTokenRepository.findByJti(jti).orElse(null);
            if(storeRefreshToken != null){
                storeRefreshToken.setRevoked(true);
                refreshTokenRepository.save(storeRefreshToken);
            }
        }
        cookieService.clearRefreshCookie(response);
        cookieService.addNoStoreHeaders(response);
        SecurityContextHolder.clearContext();
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    public Optional<String> readRefreshTokenFromRequest(HttpServletRequest request, RefreshTokenRequest refreshTokenRequest) {

        //Try to read from cookie
        if (request.getCookies() != null) {
            Optional<String> fromCookie = Arrays.stream(
                            request.getCookies()
                    ).filter(cookie -> cookie.getName().equals(cookieService.getRefreshTokenCookieName()))
                    .map(c -> c.getValue())
                    .filter(c -> !c.isBlank())
                    .findFirst();
            if (fromCookie.isPresent()) {
                return fromCookie;
            }
        }
        //1.body
        if (refreshTokenRequest != null && refreshTokenRequest.refreshToken() != null && !refreshTokenRequest.refreshToken().isBlank()) {
            return Optional.of(refreshTokenRequest.refreshToken());
        }

        //2.Custom header
        String customHeaderToken = request.getHeader("X-Refresh-Token");
        if (customHeaderToken != null && !customHeaderToken.isBlank()) {
            return Optional.of(customHeaderToken.trim());
        }
        //Authorization header with Bearer scheme
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = authHeader.substring(7).trim();
            if (!token.isEmpty()) {
                try {
                    if (jwtService.isRefreshToken(token)) {
                        return Optional.of(token);
                    }
                } catch (Exception e) {
                    //log the exception
                    e.printStackTrace();
                }
            }
        }
            return Optional.empty();
        }


    @PostMapping("/register")
    public ResponseEntity<UserDto> registerUser(@RequestBody UserDto userDto) {
        UserDto registeredUser = authService.registerUser(userDto);
        return new ResponseEntity<>(registeredUser, HttpStatus.CREATED); // Placeholder response
    }
}
