// src/main/java/com/hshi/webhook/mapper/DeviceLocationMapper.java
package com.hshi.webhook.mapper;

import com.hshi.webhook.model.DeviceLocation;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DeviceLocationMapper {
    int insertIgnore(DeviceLocation loc); // UNIQUE(device_id_fk, device_time) 충돌시 무시
}
