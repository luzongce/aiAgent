package lzc.agent.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 缓存服务（用于缓存常见问题答案）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String CACHE_PREFIX = "java_agent:cache:";
    private static final long DEFAULT_TTL_HOURS = 24; // 默认缓存 24 小时
    private static final long HOT_TTL_HOURS = 72; // 热门问题缓存 72 小时

    /**
     * 从缓存获取答案
     */
    public String getFromCache(String question) {
        String key = generateCacheKey(question);
        Object cached = redisTemplate.opsForValue().get(key);
        
        if (cached instanceof String) {
            log.info("✅ 缓存命中：{}", question);
            return (String) cached;
        }
        
        log.debug("❌ 缓存未命中：{}", question);
        return null;
    }

    /**
     * 将答案存入缓存
     */
    public void saveToCache(String question, String answer) {
        String key = generateCacheKey(question);
        redisTemplate.opsForValue().set(key, answer, DEFAULT_TTL_HOURS, TimeUnit.HOURS);
        log.debug("✅ 已缓存答案：{}", question.substring(0, Math.min(50, question.length())));
    }

    /**
     * 将热门问题存入缓存（更长过期时间）
     */
    public void saveHotToCache(String question, String answer) {
        String key = generateCacheKey(question);
        redisTemplate.opsForValue().set(key, answer, HOT_TTL_HOURS, TimeUnit.HOURS);
        log.info("🔥 已缓存热门问题：{}", question.substring(0, Math.min(50, question.length())));
    }

    /**
     * 从缓存删除
     */
    public void deleteFromCache(String question) {
        String key = generateCacheKey(question);
        redisTemplate.delete(key);
        log.debug("🗑️ 已删除缓存：{}", question);
    }

    /**
     * 清空所有缓存
     */
    public void clearAllCache() {
        try {
            Set<String> keys = redisTemplate.keys(CACHE_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                log.info("✅ 已清空所有缓存，共删除 {} 个 key", keys.size());
            }
        } catch (Exception e) {
            log.error("❌ 清空缓存失败", e);
        }
    }

    /**
     * 获取缓存统计
     */
    public Map<String, Object> getCacheStatistics() {
        try {
            Set<String> keys = redisTemplate.keys(CACHE_PREFIX + "*");
            int count = keys != null ? keys.size() : 0;
            
            return Map.of(
                "totalKeys", count,
                "prefix", CACHE_PREFIX
            );
        } catch (Exception e) {
            log.error("获取缓存统计失败", e);
            return Map.of("totalKeys", 0, "error", e.getMessage());
        }
    }

    /**
     * 获取所有缓存详情
     */
    public Map<String, Object> getAllCacheDetails() {
        try {
            Set<String> keys = redisTemplate.keys(CACHE_PREFIX + "*");
            if (keys == null || keys.isEmpty()) {
                return Map.of(
                    "total", 0,
                    "items", List.of()
                );
            }

            List<Map<String, Object>> items = new ArrayList<>();
            for (String key : keys) {
                try {
                    Object value = redisTemplate.opsForValue().get(key);
                    Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
                    
                    Map<String, Object> item = new HashMap<>();
                    item.put("key", key);
                    item.put("value", value instanceof String ? 
                        ((String) value).substring(0, Math.min(200, ((String) value).length())) : value);
                    item.put("valueLength", value instanceof String ? ((String) value).length() : 0);
                    item.put("ttlSeconds", ttl);
                    item.put("ttlFormatted", formatTTL(ttl));
                    item.put("isExpired", ttl != null && ttl <= 0);
                    
                    items.add(item);
                } catch (Exception e) {
                    log.error("获取缓存详情失败：{}", key, e);
                }
            }

            return Map.of(
                "total", items.size(),
                "items", items
            );
        } catch (Exception e) {
            log.error("获取所有缓存详情失败", e);
            return Map.of("total", 0, "items", List.of(), "error", e.getMessage());
        }
    }

    /**
     * 格式化过期时间
     */
    private String formatTTL(Long ttlSeconds) {
        if (ttlSeconds == null || ttlSeconds <= 0) {
            return "已过期";
        }
        
        long days = ttlSeconds / 86400;
        long hours = (ttlSeconds % 86400) / 3600;
        long minutes = (ttlSeconds % 3600) / 60;
        long seconds = ttlSeconds % 60;
        
        if (days > 0) {
            return String.format("%d天 %d小时 %d分 %d秒", days, hours, minutes, seconds);
        } else if (hours > 0) {
            return String.format("%d小时 %d分 %d秒", hours, minutes, seconds);
        } else if (minutes > 0) {
            return String.format("%d分 %d秒", minutes, seconds);
        } else {
            return String.format("%d秒", seconds);
        }
    }

    /**
     * 生成缓存 Key（使用 SHA256 哈希）
     */
    private String generateCacheKey(String question) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(question.getBytes());
            String hashHex = HexFormat.of().formatHex(hash);
            return CACHE_PREFIX + hashHex;
        } catch (NoSuchAlgorithmException e) {
            // 降级处理
            return CACHE_PREFIX + question.hashCode();
        }
    }
}
