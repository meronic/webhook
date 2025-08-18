// src/main/java/com/hshi/webhook/auth/ApiKeyInterceptor.java
package com.hshi.webhook.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 모든 요청에 대해 X-API-Key 헤더를 검증한다.
 * - 누락: 401 "missing X-API-Key header"
 * - 불일치: 401 "invalid api key"
 * 실패 시 GlobalExceptionHandler가 JSON 바디로 변환해 응답한다.
 */
@Component
public class ApiKeyInterceptor implements HandlerInterceptor {

    @Value("${app.api-key}")
    private String configuredApiKey;

    private static boolean constTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        final String provided = request.getHeader("X-API-Key");
        if (provided == null || provided.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "missing X-API-Key header");
        }
        if (!constTimeEquals(provided, configuredApiKey)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid api key");
        }
        return true;
    }
}
