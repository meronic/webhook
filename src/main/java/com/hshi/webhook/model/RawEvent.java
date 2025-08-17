// src/main/java/com/hshi/webhook/model/RawEvent.java
package com.hshi.webhook.model;

import lombok.Data;

/** raw_events 테이블 매핑 */
@Data
public class RawEvent {
    private Long id;
    private Long deviceIdFk;    // 정규화 이후 updateOnSuccess에서 세팅
    private String payload;
    private String eventType;
    private String contentType;
    private String payloadHash;
    private Integer payloadSize;
    private String sourceIp;
    private String ingestStatus; // OK / RAW_ONLY
    private String errorMsg;
}
