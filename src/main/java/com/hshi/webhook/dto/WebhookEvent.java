// src/main/java/com/hshi/webhook/dto/WebhookEvent.java
package com.hshi.webhook.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 공급사 JSON을 매핑할 표준 DTO.
 * 필드가 더 오거나 빠져도 FAIL_ON_UNKNOWN_PROPERTIES=false 덕에 에러 없이 수신된다.
 */
@Data
public class WebhookEvent {
    private Map<String, Object> tenant;

    private String deviceName;
    private String productName;
    private String modelName;
    private String serialNumber;
    private String deviceIdType;

    private String deviceId;           // 멱등성의 기준키
    private String deviceToken;

    private String deviceStatus;       // READY/ACTIVE/INACTIVE
    private String deviceType;         // GNSS_STATION 등
    private String deviceClassification;
    private String objectType;

    private String lastConnectionStatus;
    private Long lastConnectionDatetime;     // epoch(ms)
    private Long lastDisconnectionDatetime;  // epoch(ms)

    private GnssInfo gnssInfo;               // 위치
    private HealthInfo healthInfo;           // 상태
    private PassCountInfo passCountInfo;     // 카운트
    private Integer satelliteCount;

    private Map<String, Object> remoteControlInfo;
    private BarometerInfo barometerInfo;
    private ThermoHygrometerInfo thermoHygrometerInfo;
    private BatteryInfo batteryInfo;

    private String additionalInfo;
    private String imuInfo;
    private Boolean fusion;
    private Object adasInfo;
    private Object waterLevelInfo;
    private AttitudeInfo attitudeInfo;

    @Data
    public static class GnssInfo {
        private String deviceId;
        private Long deviceTime;     // epoch(ms)
        private String type;
        private String raw;
        private Integer hertz;
        private Double latitude, longitude, height, speed, angle, pdop;
        private String fixStatus, baseStation;
        private Double rmsX, rmsY, rmsZ, ecefX, ecefY, ecefZ;
        private List<Object> satellites;
    }

    @Data
    public static class HealthInfo {
        private String deviceId;
        private String osFamily, osVersion;
        private Double cpuUsage, temperature;
        private Long freeMemory, totalMemory;
        private Map<String, Long> freeStorage, totalStorage; // "/" 키 사용
        private Integer bettery;     // 오탈자 대응(공급사 데이터)
        private String networkType;
        private Long collectedDate;  // epoch(ms)
    }

    @Data
    public static class PassCountInfo {
        private String deviceId;
        private Long dateTime;
        private String raw;
        private Integer totalCount;
    }

    @Data
    public static class BarometerInfo {
        private String raw;
        private Double pressure;
    }

    @Data
    public static class ThermoHygrometerInfo {
        private String raw;
        private Double temperature;
        private Double humidity;
    }

    @Data
    public static class BatteryInfo {
        private String raw;
        private Double capacity;
        private Double voltage;
        private Double current;
    }

    @Data
    public static class AttitudeInfo {
        private String raw;
    }
}
