package com.example.Authentication_App.security;

import com.example.Authentication_App.entity.User;
import com.example.Authentication_App.repository.UserRepository;
import io.jsonwebtoken.*;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        if(authHeader!=null && authHeader.startsWith("Bearer ")){
            String token = authHeader.substring(7);

            if(jwtService.isRefreshToken(token)){
                filterChain.doFilter(request, response);
                return;
            }
            try{
                if(!jwtService.validateAccessToken(token)){
                    filterChain.doFilter(request, response);
                    return;
                }

                Jws<Claims> user = jwtService.parseToken(token);
                Claims claims = user.getPayload();
                String userId = claims.getSubject();
                UUID userUuid = UUID.fromString(userId);
                userRepository.findById(userUuid).ifPresent(user1 -> {
                    if(user1.isEnabled()){
                        List<GrantedAuthority> authorities = user1.getRoles()==null ? List.of(): user1.getRoles().stream().map(role -> new SimpleGrantedAuthority(role.getName())).collect(Collectors.toList());
                        UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(user1, null, authorities);
                        authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        // Set the authentication in the SecurityContext
                        if(SecurityContextHolder.getContext().getAuthentication() == null) {
                            SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                        }
                    }
                });
            }catch(ExpiredJwtException e){
                request.setAttribute("error","Token expired");
                    //e.printStackTrace();
            }
            catch(Exception e){
                request.setAttribute("error","Invalid token");

                //e.printStackTrace();
            }
        }
        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String path = request.getRequestURI();
        return request.getRequestURI().startsWith("/api/auth/")|| path.startsWith("/oauth2/")
                || path.startsWith("/login/oauth2/")|| path.startsWith("/error");
    }
}
