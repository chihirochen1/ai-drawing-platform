package com.aiplatform.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CacheService 测试：TTL 随机偏移（防雪崩）与 LocalDateTime 序列化。
 */
class CacheServiceTest {

    @Test
    void ttlRandomOffsetShouldBeWithin20Percent() throws Exception {
        Method m = CacheService.class.getDeclaredMethod("addRandomOffset", long.class);
        m.setAccessible(true);
        CacheService service = new CacheService();

        for (int i = 0; i < 100; i++) {
            long actual = (long) m.invoke(service, 300L);
            assertTrue(actual >= 240 && actual <= 360,
                    "TTL 偏移应在 240~360 之间，实际: " + actual);
        }
    }

    @Test
    void localDateTimeShouldBeSerializable() throws Exception {
        // 验证注册 JavaTimeModule 后的 ObjectMapper 能序列化含 LocalDateTime 的 VO
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        Map<String, Object> vo = Map.of("createdAt", LocalDateTime.of(2026, 12, 1, 16, 0));
        String json = mapper.writeValueAsString(vo);

        assertNotNull(json);
        assertTrue(json.contains("2026"), "序列化结果应包含日期: " + json);
    }
}
