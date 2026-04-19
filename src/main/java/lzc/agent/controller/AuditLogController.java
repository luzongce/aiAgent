package lzc.agent.controller;

import lzc.agent.entity.AuditLog;
import lzc.agent.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 审计日志控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AuditLogController {

    private final AuditLogRepository auditLogRepository;

    /**
     * 分页查询审计日志
     */
    @GetMapping("/logs")
    public ResponseEntity<Map<String, Object>> getAuditLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "all") String timeRange) {
        
        try {
            // 构建查询条件
            LocalDateTime startTime = null;
            LocalDateTime endTime = LocalDateTime.now();
            
            if ("today".equals(timeRange)) {
                startTime = LocalDate.now().atStartOfDay();
            } else if ("week".equals(timeRange)) {
                startTime = LocalDate.now().minusDays(7).atStartOfDay();
            } else if ("month".equals(timeRange)) {
                startTime = LocalDate.now().minusDays(30).atStartOfDay();
            }
            
            // 分页排序
            Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createdAt"));
            
            // 执行查询
            Page<AuditLog> logPage;
            
            if (userId != null && !userId.isBlank() && startTime != null) {
                List<AuditLog> logs = auditLogRepository.findByUserIdAndCreatedAtBetween(userId, startTime, endTime);
                logPage = filterAndPage(logs, pageable, action, status);
            } else if (action != null && !action.isBlank()) {
                logPage = auditLogRepository.findByActionOrderByCreatedAtDesc(action, pageable);
            } else if (startTime != null) {
                List<AuditLog> logs = auditLogRepository.findByCreatedAtBetween(startTime, endTime);
                logPage = toPage(logs, pageable);
            } else {
                logPage = auditLogRepository.findAll(pageable);
            }
            
            // 计算统计数据
            Map<String, Object> statistics = calculateStatistics();
            
            // 构建响应
            Map<String, Object> response = new HashMap<>();
            response.put("content", logPage.getContent());
            response.put("totalElements", logPage.getTotalElements());
            response.put("totalPages", logPage.getTotalPages());
            response.put("number", logPage.getNumber() + 1);
            response.put("size", logPage.getSize());
            response.put("statistics", statistics);
            
            log.info("审计日志查询成功 - page: {}, size: {}, total: {}", page, size, logPage.getTotalElements());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("查询审计日志失败", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", "查询失败：" + e.getMessage()
            ));
        }
    }

    /**
     * 获取审计日志详情
     */
    @GetMapping("/logs/{id}")
    public ResponseEntity<AuditLog> getAuditLogDetail(@PathVariable Long id) {
        try {
            return auditLogRepository.findById(id)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        } catch (Exception e) {
            log.error("获取审计日志详情失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 计算统计数据
     */
    private Map<String, Object> calculateStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        try {
            // 总数
            long total = auditLogRepository.count();
            stats.put("total", total);
            
            // 成功数（简化实现，实际应该用自定义查询）
            List<AuditLog> allLogs = auditLogRepository.findAll();
            long success = allLogs.stream().filter(log -> "SUCCESS".equals(log.getStatus())).count();
            long failure = allLogs.stream().filter(log -> "FAILURE".equals(log.getStatus())).count();
            stats.put("success", success);
            stats.put("failure", failure);
            
            // 平均耗时
            double avgTime = allLogs.stream()
                    .filter(log -> log.getProcessingTimeMs() != null)
                    .mapToLong(AuditLog::getProcessingTimeMs)
                    .average()
                    .orElse(0.0);
            stats.put("avgTime", Math.round(avgTime));
        } catch (Exception e) {
            log.error("计算统计数据失败", e);
            stats.put("total", 0L);
            stats.put("success", 0L);
            stats.put("failure", 0L);
            stats.put("avgTime", 0);
        }
        
        return stats;
    }

    /**
     * 将 List 转换为 Page
     */
    private <T> Page<T> toPage(List<T> list, Pageable pageable) {
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), list.size());
        
        if (start >= list.size()) {
            return new org.springframework.data.domain.PageImpl<>(list, pageable, list.size());
        }
        
        return new org.springframework.data.domain.PageImpl<>(
                list.subList(start, end),
                pageable,
                list.size()
        );
    }

    /**
     * 过滤并分页
     */
    private Page<AuditLog> filterAndPage(List<AuditLog> logs, Pageable pageable, String action, String status) {
        var filtered = logs.stream()
                .filter(log -> action == null || action.isBlank() || action.equals(log.getAction()))
                .filter(log -> status == null || status.isBlank() || status.equals(log.getStatus()))
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .toList();
        
        return toPage(filtered, pageable);
    }
}
