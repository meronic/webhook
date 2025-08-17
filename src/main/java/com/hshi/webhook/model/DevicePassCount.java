// src/main/java/com/hshi/webhook/model/DevicePassCount.java
package com.hshi.webhook.model;

import lombok.Data;
import java.time.OffsetDateTime;

/** device_pass_count 테이블 매핑 */
@Data
public class DevicePassCount {
    private Long id;
    private Long deviceIdFk;
    private OffsetDateTime eventTime; // passCountInfo.dateTime -> UTC
    private String raw;               // "[001]" 등
    private Integer totalCount;       // 누적 값 (재부팅 시 0으로 초기화될 수 있음)
}
