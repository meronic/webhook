// src/main/java/com/hshi/webhook/controller/WebhookController.java
package com.hshi.webhook.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.hshi.webhook.service.WebhookService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * /webhook 엔드포인트:
 * - 어떤 JSON이 와도 JsonNode로 수신
 * - 서비스로 그대로 전달하여 RAW 저장 + 정규화 시도
 */
@RestController
@RequiredArgsConstructor
public class WebhookController {

    private final WebhookService webhookService;

    @PostMapping("/webhook")
    public ResponseEntity<?> receive(@RequestBody JsonNode payload,
                                     HttpServletRequest request,
                                     @RequestHeader(value = "Content-Type", required = false) String contentType) {
        webhookService.ingestAny(payload, request.getRemoteAddr(), contentType);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
