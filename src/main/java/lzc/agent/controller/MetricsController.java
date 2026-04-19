package lzc.agent.controller;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import lzc.agent.entity.QaHistory;
import lzc.agent.repository.QaHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lzc.agent.service.MetricsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * 监控指标控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/metrics")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class MetricsController {

    private final MeterRegistry meterRegistry;
    private final QaHistoryRepository qaHistoryRepository;
    private final MetricsService metricsService;

    /**
     * 获取系统概览指标（公开访问，无需认证）
     */
    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> getOverviewMetrics() {
        try {
            Map<String, Object> metrics = new HashMap<>();
            
            // 调试：打印所有可用的指标
            log.info("可用的 Meter 数量：{}", meterRegistry.getMeters().size());
            meterRegistry.getMeters().forEach(meter -> 
                log.debug("Meter: {} - Tags: {}", meter.getId().getName(), meter.getId().getTags())
            );
            
            // JVM 内存
            double heapMemory = getGaugeValue("jvm.memory.used", "area", "heap");
            double maxHeap = getGaugeValue("jvm.memory.max", "area", "heap");
            metrics.put("heapMemoryUsed", formatBytes(heapMemory));
            metrics.put("heapMemoryMax", formatBytes(maxHeap));
            metrics.put("heapMemoryPercent", maxHeap > 0 ? String.format("%.1f", (heapMemory / maxHeap) * 100) + "%" : "0%");
            
            // CPU
            double cpuUsage = getGaugeValue("system.cpu.usage");
            metrics.put("cpuUsage", String.format("%.1f", cpuUsage * 100) + "%");
            
            // 线程
            double threadCount = getGaugeValue("jvm.threads.live");
            metrics.put("threadCount", (int) threadCount);
            
            // GC
            double gcCount = getCounterValue("jvm.gc.pause");
            metrics.put("gcCount", (int) gcCount);
            
            // 请求统计 - 从所有 API 端点收集
            metrics.put("totalRequests", getTotalApiCalls());
            metrics.put("totalErrors", getTotalErrors());
            
            // 缓存 - 从 CacheService 的指标收集
            metrics.put("cacheHits", getCacheHits());
            metrics.put("cacheMisses", getCacheMisses());
            double hitRate = calculateCacheHitRate();
            metrics.put("cacheHitRate", String.format("%.1f", hitRate) + "%");
            
            // AI 模型调用 - 从历史记录统计
            metrics.put("aiModelCalls", getAIModelCalls());
            
            log.info("返回监控指标数据：{}", metrics);
            
            return ResponseEntity.ok(metrics);
        } catch (Exception e) {
            log.error("获取概览指标失败", e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * 获取 API 调用统计
     */
    @GetMapping("/api-calls")
    public ResponseEntity<List<Map<String, Object>>> getApiCallMetrics() {
        try {
            List<Map<String, Object>> apiCalls = new ArrayList<>();
            
            meterRegistry.getMeters().stream()
                    .filter(meter -> meter.getId().getName().equals("api.calls"))
                    .forEach(meter -> {
                        Map<String, Object> call = new HashMap<>();
                        call.put("api", meter.getId().getTag("api"));
                        call.put("status", meter.getId().getTag("status"));
                        call.put("count", StreamSupport.stream(meter.measure().spliterator(), false)
                                .filter(ms -> ms.getStatistic().name().equals("COUNT"))
                                .findFirst()
                                .map(m -> (long) m.getValue())
                                .orElse(0L));
                        apiCalls.add(call);
                    });
            
            return ResponseEntity.ok(apiCalls);
        } catch (Exception e) {
            log.error("获取 API 调用统计失败", e);
            return ResponseEntity.internalServerError().body(null);
        }
    }

    /**
     * 获取错误统计
     */
    @GetMapping("/errors")
    public ResponseEntity<List<Map<String, Object>>> getErrorMetrics() {
        try {
            List<Map<String, Object>> errors = new ArrayList<>();
            
            meterRegistry.getMeters().stream()
                    .filter(meter -> meter.getId().getName().equals("errors.total"))
                    .forEach(meter -> {
                        Map<String, Object> error = new HashMap<>();
                        error.put("type", meter.getId().getTag("type"));
                        error.put("message", meter.getId().getTag("message"));
                        error.put("count", StreamSupport.stream(meter.measure().spliterator(), false)
                                .filter(ms -> ms.getStatistic().name().equals("COUNT"))
                                .findFirst()
                                .map(m -> (long) m.getValue())
                                .orElse(0L));
                        errors.add(error);
                    });
            
            return ResponseEntity.ok(errors);
        } catch (Exception e) {
            log.error("获取错误统计失败", e);
            return ResponseEntity.internalServerError().body(null);
        }
    }

    /**
     * 获取 AI 模型使用统计
     */
    @GetMapping("/ai-usage")
    public ResponseEntity<Map<String, Object>> getAIUsageMetrics() {
        try {
            Map<String, Object> aiUsage = new HashMap<>();
            Map<String, Long> modelCalls = new HashMap<>();
            Map<String, Long> tokenUsage = new HashMap<>();
            
            // 从数据库历史记录统计模型调用次数和 Token 使用量（最近 7 天）
            LocalDateTime startTime = LocalDateTime.now().minusDays(7);
            LocalDateTime endTime = LocalDateTime.now();
            
            log.info("开始统计 AI 使用数据，时间范围：{} ~ {}", startTime, endTime);
            
            // 统计模型调用次数
            List<Object[]> modelStats = qaHistoryRepository.countByModel(startTime, endTime);
            log.info("模型调用统计结果：{} 条", modelStats.size());
            for (Object[] stat : modelStats) {
                String model = (String) stat[0];
                Long count = (Long) stat[1];
                modelCalls.put(model, count);
                log.info("  - {}: {} 次", model, count);
            }
            
            // 统计模型 Token 使用量（从数据库汇总）
            List<Object[]> tokenStats = qaHistoryRepository.sumTokenByModel(startTime, endTime);
            log.info("Token 使用统计结果：{} 条", tokenStats.size());
            for (Object[] stat : tokenStats) {
                String model = (String) stat[0];
                Number tokens = (Number) stat[1];
                Long tokenValue = tokens.longValue();
                tokenUsage.put(model, tokenValue);
                log.info("  - {}: {} tokens", model, tokenValue);
            }
            
            // 调试：查询数据库中的 token_count 值
            List<QaHistory> recentRecords = qaHistoryRepository.findTop10ByOrderByCreatedAtDesc();
            log.info("最近 10 条记录的 token_count:");
            for (QaHistory record : recentRecords) {
                log.info("  ID {}: model={}, token_count={}", 
                    record.getId(), record.getAiModel(), record.getTokenCount());
            }
            
            log.info("AI 模型使用统计 - 模型调用：{}, Token 使用：{}", modelCalls, tokenUsage);
            
            aiUsage.put("modelCalls", modelCalls);
            aiUsage.put("tokenUsage", tokenUsage);
            
            return ResponseEntity.ok(aiUsage);
        } catch (Exception e) {
            log.error("获取 AI 使用统计失败", e);
            return ResponseEntity.internalServerError().body(null);
        }
    }

    // 辅助方法
    private double getGaugeValue(String name, String... tags) {
        return meterRegistry.getMeters().stream()
                .filter(meter -> meter.getId().getName().equals(name))
                .filter(meter -> {
                    for (int i = 0; i < tags.length; i += 2) {
                        if (!meter.getId().getTag(tags[i]).equals(tags[i + 1])) {
                            return false;
                        }
                    }
                    return true;
                })
                .findFirst()
                .map(meter -> StreamSupport.stream(meter.measure().spliterator(), false)
                        .filter(ms -> ms.getStatistic().name().equals("VALUE"))
                        .findFirst()
                        .map(m -> m.getValue())
                        .orElse(0.0))
                .orElse(0.0);
    }

    private double getCounterValue(String name) {
        return meterRegistry.getMeters().stream()
                .filter(meter -> meter.getId().getName().equals(name))
                .mapToDouble(meter -> StreamSupport.stream(meter.measure().spliterator(), false)
                        .filter(ms -> ms.getStatistic().name().equals("COUNT"))
                        .findFirst()
                        .map(m -> m.getValue())
                        .orElse(0.0))
                .sum();
    }

    private long getTotalApiCalls() {
        return meterRegistry.getMeters().stream()
                .filter(meter -> meter.getId().getName().equals("api.calls"))
                .mapToLong(meter -> StreamSupport.stream(meter.measure().spliterator(), false)
                        .filter(ms -> ms.getStatistic().name().equals("COUNT"))
                        .findFirst()
                        .map(m -> (long) m.getValue())
                        .orElse(0L))
                .sum();
    }

    private long getTotalErrors() {
        return meterRegistry.getMeters().stream()
                .filter(meter -> meter.getId().getName().equals("errors.total"))
                .mapToLong(meter -> StreamSupport.stream(meter.measure().spliterator(), false)
                        .filter(ms -> ms.getStatistic().name().equals("COUNT"))
                        .findFirst()
                        .map(m -> (long) m.getValue())
                        .orElse(0L))
                .sum();
    }

    private long getCacheHits() {
        return (long) getCounterValue("cache_operations.result.hit");
    }

    private long getCacheMisses() {
        return (long) getCounterValue("cache_operations.result.miss");
    }

    private double calculateCacheHitRate() {
        long hits = getCacheHits();
        long misses = getCacheMisses();
        long total = hits + misses;
        return total > 0 ? (double) hits / total * 100 : 0;
    }

    private long getAIModelCalls() {
        // 从历史记录统计 AI 模型调用次数（最近 7 天）
        LocalDateTime startTime = LocalDateTime.now().minusDays(7);
        LocalDateTime endTime = LocalDateTime.now();
        
        List<Object[]> modelStats = qaHistoryRepository.countByModel(startTime, endTime);
        long totalCalls = 0;
        for (Object[] stat : modelStats) {
            totalCalls += (Long) stat[1];
        }
        
        log.debug("AI 模型调用统计 - 总调用：{} 次", totalCalls);
        return totalCalls;
    }

    private String formatBytes(double bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024 * 1024));
        return String.format("%.1f GB", bytes / (1024 * 1024 * 1024));
    }
}
