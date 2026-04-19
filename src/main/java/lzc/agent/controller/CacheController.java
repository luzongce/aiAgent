package lzc.agent.controller;

import lzc.agent.service.CacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 缓存管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/cache")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CacheController {

    private final CacheService cacheService;

    /**
     * 获取缓存统计
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getCacheStatistics() {
        return ResponseEntity.ok(cacheService.getCacheStatistics());
    }

    /**
     * 获取所有缓存详情
     */
    @GetMapping("/details")
    public ResponseEntity<Map<String, Object>> getAllCacheDetails() {
        return ResponseEntity.ok(cacheService.getAllCacheDetails());
    }

    /**
     * 清空所有缓存
     */
    @PostMapping("/clear")
    public ResponseEntity<Map<String, Object>> clearAllCache() {
        try {
            cacheService.clearAllCache();
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "已清空所有缓存"
            ));
        } catch (Exception e) {
            log.error("清空缓存失败", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "error", "清空缓存失败：" + e.getMessage()
            ));
        }
    }
}
