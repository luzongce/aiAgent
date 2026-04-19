package lzc.agent.controller;

import lzc.agent.entity.QaHistory;
import lzc.agent.service.CacheService;
import lzc.agent.service.QaHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 问答历史管理接口
 */
@RestController
@RequestMapping("/api/history")
@RequiredArgsConstructor
public class HistoryController {

    private final QaHistoryService qaHistoryService;
    private final CacheService cacheService;

    /**
     * 获取会话的所有历史记录
     */
    @GetMapping("/session/{sessionId}")
    public ResponseEntity<List<QaHistory>> getSessionHistory(@PathVariable String sessionId) {
        return ResponseEntity.ok(qaHistoryService.getSessionHistory(sessionId));
    }

    /**
     * 获取最近的问答记录
     */
    @GetMapping("/recent")
    public ResponseEntity<List<QaHistory>> getRecentHistories(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(qaHistoryService.getRecentHistories(limit));
    }

    /**
     * 分页获取所有历史记录
     */
    @GetMapping("/all")
    public ResponseEntity<Page<QaHistory>> getAllHistories(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(qaHistoryService.getAllHistories(page, size));
    }

    /**
     * 获取统计信息
     */
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getStatistics(
            @RequestParam(required = false) LocalDateTime startTime,
            @RequestParam(required = false) LocalDateTime endTime) {
        
        if (startTime == null) {
            startTime = LocalDateTime.now().minusDays(7); // 默认查询最近 7 天
        }
        if (endTime == null) {
            endTime = LocalDateTime.now();
        }
        
        return ResponseEntity.ok(qaHistoryService.getStatistics(startTime, endTime));
    }

    /**
     * 删除指定会话
     */
    @DeleteMapping("/session/{sessionId}")
    public ResponseEntity<Void> deleteSession(@PathVariable String sessionId) {
        qaHistoryService.deleteSession(sessionId);
        return ResponseEntity.ok().build();
    }

    /**
     * 清理旧数据
     */
    @PostMapping("/cleanup")
    public ResponseEntity<Void> cleanupOldData() {
        qaHistoryService.cleanupOldData();
        return ResponseEntity.ok().build();
    }

    /**
     * 清空缓存
     */
    @PostMapping("/cache/clear")
    public ResponseEntity<Void> clearCache() {
        cacheService.clearAllCache();
        return ResponseEntity.ok().build();
    }
}
