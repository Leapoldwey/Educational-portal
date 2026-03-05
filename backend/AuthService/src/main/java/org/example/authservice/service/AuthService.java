package org.example.authservice.service;

import jakarta.servlet.http.HttpServletResponse;
import org.example.authservice.dto.Signin;
import org.example.authservice.dto.token.TokenPair;

public interface AuthService {
    String login(Signin signin, HttpServletResponse response);

    void logout(String refreshCookie, HttpServletResponse response);

    TokenPair refresh(String refreshCookie, String deviceId, HttpServletResponse response);
}
