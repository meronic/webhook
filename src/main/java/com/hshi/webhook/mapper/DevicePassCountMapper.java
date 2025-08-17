// src/main/java/com/hshi/webhook/mapper/DevicePassCountMapper.java
package com.hshi.webhook.mapper;

import com.hshi.webhook.model.DevicePassCount;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DevicePassCountMapper {
    int insertIgnore(DevicePassCount rec); // UNIQUE 충돌 시 무시 (멱등)
}
