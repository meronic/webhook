//  edit : 25.08.18

// src/main/java/com/hshi/webhook/service/WebhookService.java
package com.hshi.webhook.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hshi.webhook.dto.WebhookEvent;
import com.hshi.webhook.mapper.*;
import com.hshi.webhook.model.Device;
import com.hshi.webhook.model.DeviceLocation;
import com.hshi.webhook.model.DeviceStatus;
import com.hshi.webhook.model.RawEvent;

// Passcount
import com.hshi.webhook.model.DevicePassCount;
import com.hshi.webhook.mapper.DeviceStatusMapper;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

/**
 * 설계 원칙:
 * 1) 어떤 JSON이 와도 먼저 RAW 테이블에 저장(즉시 커밋) -> 유실 방지.
 * 2) 표준 DTO(WebhookEvent)로 매핑 시도 -> 성공 시 정규 테이블에 적재(@Transactional).
 * 3) 결과(성공/실패)와 사유를 raw_events에 업데이트.
 * 4) 위치는 (device_id_fk, device_time) UNIQUE로 중복 차단. 상태는 타임라인.
 */
@Service
@RequiredArgsConstructor
public class WebhookService {

    private final DeviceMapper deviceMapper;
    private final DeviceLocationMapper locationMapper;
    private final DeviceStatusMapper statusMapper;
    private final RawEventMapper rawEventMapper;
    private final ObjectMapper objectMapper; // 스레드 세이프

    // Pass count
    private final DevicePassCountMapper passCountMapper;

    /**
     * 외부에서 온 payload(JsonNode)를 수신한다.
     * - 단건/배열 모두 지원.
     * - 여기서는 트랜잭션을 걸지 않는다(= RAW는 즉시 커밋, 정규화는 내부에서 별도 트랜잭션).
     */
    public void ingestAny(JsonNode payload, String sourceIp, String contentType) {
        if (payload == null || payload.isNull()) return;

        if (payload.isArray()) {
            payload.forEach(node -> handleOne(node, sourceIp, contentType));
        } else {
            handleOne(payload, sourceIp, contentType);
        }
    }

    /**
     * 단일 JSON 객체 처리:
     * 1) RAW INSERT -> id 획득(반드시 반환되게 설정함)
     * 2) DTO 매핑 시도:
     *    - deviceId 없으면 정규화 불가 => RAW_ONLY + 사유 기록
     *    - deviceId 있으면 normalizeTransactional() 호출
     * 3) 성공 시 RAW를 OK로 업데이트(+ device_fk 연결), 실패 시 RAW_ONLY + 사유 업데이트
     */
    private void handleOne(JsonNode node, String sourceIp, String contentType) {
        final String rawStr = node.toString();

        // ---- 1) RAW 먼저 INSERT (즉시 커밋) ----
        RawEvent raw = new RawEvent();
        raw.setPayload(rawStr);
        raw.setContentType(contentType);
        raw.setSourceIp(sourceIp);
        raw.setEventType(guessEventType(node));
        raw.setPayloadSize(rawStr.getBytes(StandardCharsets.UTF_8).length);
        raw.setPayloadHash(sha256Hex(rawStr));
        raw.setIngestStatus("RAW_ONLY");  // 기본 상태는 RAW_ONLY
        rawEventMapper.insert(raw);       // id 채워짐(RETURNING + useGeneratedKeys)

        try {
            // ---- 2) 표준 DTO로 변환 시도 ----
            WebhookEvent ev = objectMapper.convertValue(node, WebhookEvent.class);

            // 필수 키 체크: deviceId가 없으면 정규화 불가
            if (ev.getDeviceId() == null || ev.getDeviceId().isBlank()) {
                rawEventMapper.updateOnFailure(raw.getId(), "missing deviceId");
                return;
            }

            // ---- 3) 정규화(트랜잭션) ----
            Long devicePk = normalizeTransactional(ev);

            // ---- 4) 성공: RAW 상태/외래키 업데이트 ----
            rawEventMapper.updateOnSuccess(raw.getId(), devicePk);

        } catch (Exception ex) {
            // ---- 5) 실패: RAW_ONLY 유지 + 실패 사유 기록 ----
            String msg = ex.getMessage();
            if (msg != null && msg.length() > 1000) msg = msg.substring(0, 1000);
            rawEventMapper.updateOnFailure(raw.getId(), msg);
        }
    }

    /**
     * 정규화(트랜잭션 경계):
     * - devices upsert
     * - device_location insertIgnore
     * - device_status insert
     * 하나라도 실패 시 전체 롤백(단, RAW는 이미 저장되어 안전).
     */
    @Transactional
    protected Long normalizeTransactional(WebhookEvent e) {
        Long devicePk = upsertDevice(e);

        // 위치(있을 때만)
        if (e.getGnssInfo() != null) {
            DeviceLocation loc = mapToLocation(devicePk, e);
            if (loc != null) {
                locationMapper.insertIgnore(loc); // UNIQUE 충돌 시 무시
            }
        }

        // 상태(있을 때만)
        DeviceStatus st = mapToStatus(devicePk, e);
        if (st != null) {
            statusMapper.insert(st);
        }

        // Pass Count
        DevicePassCount pc = mapToPassCount(devicePk, e);
        if (pc != null) {
            passCountMapper.insertIgnore(pc); // (device_id_fk, event_time) UNIQUE로 중복 무시
        }

        return devicePk;
    }

    /** devices upsert: insertIgnore -> PK 조회 -> 최신 속성 업데이트 */
    private Long upsertDevice(WebhookEvent e) {
        Device d = new Device();
        d.setDeviceId(e.getDeviceId());
        d.setDeviceName(e.getDeviceName());
        d.setDeviceToken(e.getDeviceToken());
        d.setDeviceStatus(e.getDeviceStatus());
        d.setDeviceType(e.getDeviceType());
        d.setDeviceClassification(e.getDeviceClassification());
        d.setObjectType(e.getObjectType());
        d.setLastConnectionStatus(e.getLastConnectionStatus());
        d.setLastConnectionTime(toOdt(e.getLastConnectionDatetime()));
        d.setLastDisconnectionTime(toOdt(e.getLastDisconnectionDatetime()));

        // 신규면 INSERT, 기존이면 무시
        deviceMapper.insertIgnore(d);

        // PK 조회 후 최신값 업데이트
        Long id = deviceMapper.selectIdByDeviceId(e.getDeviceId());
        if (id != null) {
            d.setId(id);
            deviceMapper.updateDeviceState(d);
        }
        return id;
    }

    /** WebhookEvent -> DeviceLocation 매핑 */
    private DeviceLocation mapToLocation(Long devicePk, WebhookEvent e) {
        WebhookEvent.GnssInfo g = e.getGnssInfo();
        if (g == null) return null;

        DeviceLocation loc = new DeviceLocation();
        loc.setDeviceIdFk(devicePk);
        loc.setDeviceTime(toOdt(g.getDeviceTime()));
        loc.setLatitude(g.getLatitude());
        loc.setLongitude(g.getLongitude());
        loc.setHeight(g.getHeight());
        loc.setSpeed(g.getSpeed());
        loc.setAngle(g.getAngle());
        loc.setPdop(g.getPdop());
        loc.setFixStatus(g.getFixStatus());
        loc.setBaseStation(g.getBaseStation());
        loc.setRmsX(g.getRmsX());
        loc.setRmsY(g.getRmsY());
        loc.setRmsZ(g.getRmsZ());
        loc.setEcefX(g.getEcefX());
        loc.setEcefY(g.getEcefY());
        loc.setEcefZ(g.getEcefZ());
        loc.setHertz(Optional.ofNullable(g.getHertz()).orElse(0));
        loc.setRaw(g.getRaw());
        return loc;
    }

    /** WebhookEvent -> DeviceStatus 매핑 */
    private DeviceStatus mapToStatus(Long devicePk, WebhookEvent e) {
        WebhookEvent.HealthInfo h = e.getHealthInfo();

        // 배터리는 우선순위: healthInfo.bettery -> batteryInfo.capacity(%) 반올림
        Integer battery = null;
        if (h != null && h.getBettery() != null) {
            battery = h.getBettery();
        } else if (e.getBatteryInfo() != null && e.getBatteryInfo().getCapacity() != null) {
            battery = (int) Math.round(e.getBatteryInfo().getCapacity());
        }

        // 저장할 내용이 전혀 없으면 null
        if (h == null && battery == null && e.getSatelliteCount() == null) return null;

        DeviceStatus st = new DeviceStatus();
        st.setDeviceIdFk(devicePk);

        if (h != null) {
            st.setCpuUsage(h.getCpuUsage());
            st.setFreeMemory(h.getFreeMemory());
            st.setTotalMemory(h.getTotalMemory());
            st.setTemperature(h.getTemperature());
            st.setNetworkType(h.getNetworkType());
            st.setCollectedAt(toOdt(h.getCollectedDate()));

            // "/" 파티션만 사용 (PoC 단순화)
            Long fs = (h.getFreeStorage() != null) ? h.getFreeStorage().get("/") : null;
            Long ts = (h.getTotalStorage() != null) ? h.getTotalStorage().get("/") : null;
            st.setFreeStorageRoot(fs);
            st.setTotalStorageRoot(ts);
        }

        st.setBattery(battery);
        st.setSatelliteCount(e.getSatelliteCount());
        return st;
    }


    // WebhookService.java 안에 추가
    private DevicePassCount mapToPassCount(Long devicePk, WebhookEvent e) {
        var p = e.getPassCountInfo();
        if (p == null) return null;

        // dateTime 또는 totalCount가 없으면 저장 의미가 없으므로 스킵
        if (p.getDateTime() == null || p.getTotalCount() == null) return null;

        DevicePassCount rec = new DevicePassCount();
        rec.setDeviceIdFk(devicePk);
        rec.setEventTime(toOdt(p.getDateTime())); // epoch ms -> UTC
        rec.setRaw(p.getRaw());
        rec.setTotalCount(p.getTotalCount());
        return rec;
    }

    /** epoch(ms) -> UTC OffsetDateTime */
    private OffsetDateTime toOdt(Long epochMs) {
        if (epochMs == null) return null;
        return OffsetDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneOffset.UTC);
    }

    /** SHA-256 hex 계산 (RAW 추적/중복 분석용) */
    private String sha256Hex(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    /** RAW 메타 event_type 추정: objectType -> deviceType 순서 */
    private String guessEventType(JsonNode node) {
        var obj = node.get("objectType");
        if (obj != null && obj.isTextual()) return obj.asText();
        var dev = node.get("deviceType");
        if (dev != null && dev.isTextual()) return dev.asText();
        return null;
    }
}
