// src/main/java/com/hshi/webhook/controller/ReplayController.java
package com.hshi.webhook.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hshi.webhook.mapper.RawEventMapper;
import com.hshi.webhook.model.RawEvent;
import com.hshi.webhook.service.WebhookService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * RAW 재처리(디버깅용): 저장된 payload를 다시 정규화 루틴에 태운다.
 */
@RestController
@RequiredArgsConstructor
public class ReplayController {
    private final RawEventMapper rawEventMapper;
    private final WebhookService webhookService;
    private final ObjectMapper objectMapper;

    @PostMapping("/replay/raw/{id}")
    public ResponseEntity<?> replay(@PathVariable Long id) {
        RawEvent raw = rawEventMapper.selectById(id);
        if (raw == null || raw.getPayload() == null) return ResponseEntity.notFound().build();
        try {
            JsonNode node = objectMapper.readTree(raw.getPayload());
            webhookService.ingestAny(node, raw.getSourceIp(), raw.getContentType());
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("replay failed: " + e.getMessage());
        }
    }
}
