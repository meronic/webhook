// src/main/java/com/hshi/webhook/mapper/DeviceMapper.java
package com.hshi.webhook.mapper;

import com.hshi.webhook.model.Device;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface DeviceMapper {
    Long selectIdByDeviceId(@Param("deviceId") String deviceId);
    int insertIgnore(Device device);      // ON CONFLICT DO NOTHING
    int updateDeviceState(Device device); // 최신값 갱신
}
