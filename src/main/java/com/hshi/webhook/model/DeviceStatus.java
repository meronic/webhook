// src/main/java/com/hshi/webhook/model/DeviceStatus.java
package com.hshi.webhook.model;

import lombok.Data;
import java.time.OffsetDateTime;

/** device_status 테이블 매핑 */
@Data
public class DeviceStatus {
    private Long id;
    private Long deviceIdFk;
    private Double cpuUsage;
    private Long freeMemory, totalMemory;
    private Long freeStorageRoot, totalStorageRoot;
    private Double temperature;
    private Integer battery;
    private String networkType;
    private Integer satelliteCount;
    private OffsetDateTime collectedAt;
}
