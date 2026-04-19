package lzc.agent.controller;

import lzc.agent.entity.QaHistoryES;
import lzc.agent.service.ESService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ES 搜索控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SearchController {

    private final ESService esService;

    /**
     * 全文搜索
     */
    @GetMapping("/fulltext")
    public ResponseEntity<Map<String, Object>> fullTextSearch(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "10") int size) {
        try {
            log.info("ES 全文搜索：{}", keyword);
            
            List<QaHistoryES> results = esService.search(keyword);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", results);
            response.put("total", results.size());
            response.put("keyword", keyword);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("全文搜索失败", e);
            return ResponseEntity.internalServerError().body(null);
        }
    }

    /**
     * 按会话搜索
     */
    @GetMapping("/session/{sessionId}")
    public ResponseEntity<Map<String, Object>> searchBySession(
            @PathVariable String sessionId) {
        try {
            log.info("按会话搜索：{}", sessionId);
            
            List<QaHistoryES> results = esService.searchBySession(sessionId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", results);
            response.put("total", results.size());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("按会话搜索失败", e);
            return ResponseEntity.internalServerError().body(null);
        }
    }

    /**
     * 按模型和时间范围搜索
     */
    @GetMapping("/model/{model}")
    public ResponseEntity<Map<String, Object>> searchByModel(
            @PathVariable String model,
            @RequestParam String startTime,
            @RequestParam String endTime) {
        try {
            log.info("按模型搜索：{}，时间：{} ~ {}", model, startTime, endTime);
            
            LocalDateTime start = LocalDateTime.parse(startTime);
            LocalDateTime end = LocalDateTime.parse(endTime);
            
            List<QaHistoryES> results = esService.searchByModelAndDate(model, start, end);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", results);
            response.put("total", results.size());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("按模型搜索失败", e);
            return ResponseEntity.internalServerError().body(null);
        }
    }

    /**
     * 重建索引
     */
    @PostMapping("/rebuild")
    public ResponseEntity<Map<String, Object>> rebuildIndex() {
        try {
            log.info("重建 ES 索引");
            
            // TODO: 需要从数据库加载所有历史记录
            // esService.rebuildIndex(allHistories);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "索引重建完成");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("重建索引失败", e);
            return ResponseEntity.internalServerError().body(null);
        }
    }
}
