// src/main/java/com/hshi/webhook/model/Device.java
package com.hshi.webhook.model;

import lombok.Data;
import java.time.OffsetDateTime;

/** devices 테이블 매핑 */
@Data
public class Device {
    private Long id;
    private String deviceId;
    private String deviceName;
    private String deviceToken;
    private String deviceStatus;
    private String deviceType;
    private String deviceClassification;
    private String objectType;
    private String lastConnectionStatus;
    private OffsetDateTime lastConnectionTime;
    private OffsetDateTime lastDisconnectionTime;
}
