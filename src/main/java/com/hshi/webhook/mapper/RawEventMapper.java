// src/main/java/com/hshi/webhook/mapper/RawEventMapper.java
package com.hshi.webhook.mapper;

import com.hshi.webhook.model.RawEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RawEventMapper {
    int insert(RawEvent raw);                                   // 키 반환
    int updateOnSuccess(@Param("id") Long id, @Param("deviceIdFk") Long deviceIdFk);
    int updateOnFailure(@Param("id") Long id, @Param("errorMsg") String errorMsg);
    RawEvent selectById(@Param("id") Long id);
}
