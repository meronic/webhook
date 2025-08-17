// src/main/java/com/hshi/webhook/model/DeviceLocation.java
package com.hshi.webhook.model;

import lombok.Data;
import java.time.OffsetDateTime;

/** device_location 테이블 매핑 */
@Data
public class DeviceLocation {
    private Long id;
    private Long deviceIdFk;
    private OffsetDateTime deviceTime;
    private Double latitude, longitude, height, speed, angle, pdop;
    private String fixStatus, baseStation;
    private Double rmsX, rmsY, rmsZ, ecefX, ecefY, ecefZ;
    private Integer hertz;
    private String raw;
}
