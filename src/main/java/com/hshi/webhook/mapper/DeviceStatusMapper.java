// src/main/java/com/hshi/webhook/mapper/DeviceStatusMapper.java
package com.hshi.webhook.mapper;

import com.hshi.webhook.model.DeviceStatus;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DeviceStatusMapper {
    int insert(DeviceStatus status);
}
