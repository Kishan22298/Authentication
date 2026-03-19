package com.example.Authentication_App.security;

import com.example.Authentication_App.entity.Provider;
import com.example.Authentication_App.entity.RefreshToken;
import com.example.Authentication_App.entity.User;
import com.example.Authentication_App.repository.RefreshTokenRepository;
import com.example.Authentication_App.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;
import java.util.logging.Logger;

@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler{

    private final Logger logger = Logger.getLogger(this.getClass().getName());

    private final UserRepository userRepository;

    private final JwtService jwtService;

     private final CookieService cookieService;

     private final RefreshTokenRepository refreshTokenRepository;

     @Value("${app.auth.frontend.success-url}")
     private String frontendSuccessUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        logger.info("Successfully authenticated user: " + authentication.getName());
        logger.info(authentication.toString());

        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String registrationId = "unknown";
        if (authentication instanceof OAuth2AuthenticationToken token) {
            registrationId = token.getAuthorizedClientRegistrationId();
        }

        logger.info("OAuth2 provider: " + registrationId);
        logger.info("User attributes: " + oAuth2User.getAttributes().toString());

        User user;
        switch (registrationId) {
            case "google" -> {

                String email = oAuth2User.getAttribute("email");
                String name = oAuth2User.getAttribute("name");
                String picture = oAuth2User.getAttribute("picture");

                user = userRepository.findByEmail(email)
                        .orElseGet(() -> {
                            User newUser = User.builder()
                                    .email(email)
                                    .username(name)
                                    .image(picture)
                                    .provider(Provider.GOOGLE)
                                    .build();

                            logger.info("Created new user: " + email);
                            return userRepository.save(newUser);
                        });
            }

            case "github" -> {

                String login = (String) oAuth2User.getAttributes().get("login");
                String name = (String) oAuth2User.getAttributes().get("name");
                String picture = (String) oAuth2User.getAttributes().get("avatar_url");

                String email = (String) oAuth2User.getAttributes().get("email");

                if(email == null || email.isBlank()){
                    email = login + "@github-user.com";
                }

                String finalEmail = email;
                user = userRepository.findByEmail(email)
                        .orElseGet(() -> {
                            User newUser = User.builder()
                                    .email(finalEmail)
                                    .username(name != null ? name : login)
                                    .image(picture)
                                    .provider(Provider.GITHUB)
                                    .build();

                            logger.info("Created new GitHub user: " + finalEmail);
                            return userRepository.save(newUser);
                        });
            }

            default -> throw new RuntimeException("Invalid OAuth2 provider");
            }

        //Create refresh token
        String jti = UUID.randomUUID().toString();
        RefreshToken refreshToken = RefreshToken.builder()
                .jti(jti)
                .user(user)
                .revoked(false)
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(jwtService.getRefreshTtlSeconds()))
                .build();

        refreshTokenRepository.save(refreshToken);

        String accessToken = jwtService.generateAccessToken(user);
        String refreshTokenString = jwtService.generateRefreshToken(user, jti);

        cookieService.attachRefreshCookie(response, refreshTokenString, (int) jwtService.getRefreshTtlSeconds());
        //response.getWriter().write("Login successful");
        response.sendRedirect(frontendSuccessUrl );
    }
}
