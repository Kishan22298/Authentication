package com.example.Authentication_App.security;

import jakarta.servlet.http.HttpServletResponse;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

@Service
@Getter
@Setter
public class CookieService {

    private final String refreshTokenCookieName;
    private final boolean cookieHttpOnly;
    private final boolean cookieSecure;
    private final String cookieSameSite;
    private final String cookieDomain;

    public CookieService(
            @Value("${security.jwt.refresh-token-cookie-name}") String refreshTokenCookieName,
            @Value("${security.cookies.http-only}") boolean cookieHttpOnly,
            @Value("${security.cookies.secure}") boolean cookieSecure,
            @Value("${security.cookies.same-site}") String cookieSameSite,
            @Value("${security.cookies.domain}") String cookieDomain) {

        this.refreshTokenCookieName = refreshTokenCookieName;
        this.cookieHttpOnly = cookieHttpOnly;
        this.cookieSecure = cookieSecure;
        this.cookieSameSite = cookieSameSite;
        this.cookieDomain = cookieDomain;
    }

    //Create a method to attach cookie to the response
    public void attachRefreshCookie(HttpServletResponse response, String value, int age){
       var responseCookieBuilder= ResponseCookie.from(refreshTokenCookieName, value)
                .httpOnly(cookieHttpOnly)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path("/")
                .maxAge(age);

       if(cookieDomain != null && !cookieDomain.isEmpty()){
           responseCookieBuilder.domain(cookieDomain);
       }

       ResponseCookie cookie = responseCookieBuilder.build();
         response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

    }

    public void clearRefreshCookie(HttpServletResponse response){
        var responseCookieBuilder= ResponseCookie.from(refreshTokenCookieName, "")
                .httpOnly(cookieHttpOnly)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path("/")
                .maxAge(0);

        if(cookieDomain != null && !cookieDomain.isEmpty()){
            responseCookieBuilder.domain(cookieDomain);
        }

        ResponseCookie cookie = responseCookieBuilder.build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public void addNoStoreHeaders(HttpServletResponse response){
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader("Pragma", "no-cache");
    }
}
