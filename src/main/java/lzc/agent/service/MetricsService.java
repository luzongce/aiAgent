package lzc.agent.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 监控指标服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MetricsService {

    private final MeterRegistry meterRegistry;

    // 计数器
    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    // 计时器
    private final Map<String, Timer> timers = new ConcurrentHashMap<>();

    /**
     * 记录 API 调用次数
     */
    public void recordApiCall(String apiName, String status) {
        String name = "api.calls";
        Counter counter = counters.computeIfAbsent(name + "." + status, k ->
                Counter.builder(name)
                        .tag("api", apiName)
                        .tag("status", status)
                        .description("API 调用次数")
                        .register(meterRegistry)
        );
        counter.increment();
        log.debug("记录 API 调用 - {}, 状态：{}", apiName, status);
    }

    /**
     * 记录请求耗时
     */
    public void recordRequestDuration(String apiName, long durationMs) {
        String name = "request.duration";
        Timer timer = timers.computeIfAbsent(name, k ->
                Timer.builder(name)
                        .description("请求耗时")
                        .tag("unit", "ms")
                        .register(meterRegistry)
        );
        timer.record(durationMs, java.util.concurrent.TimeUnit.MILLISECONDS);
        log.debug("记录请求耗时 - {}ms", durationMs);
    }

    /**
     * 记录错误次数
     */
    public void recordError(String errorType, String message) {
        String name = "errors.total";
        Counter counter = counters.computeIfAbsent(name + "." + errorType, k ->
                Counter.builder(name)
                        .tag("type", errorType)
                        .tag("message", message.length() > 50 ? message.substring(0, 50) : message)
                        .description("错误次数")
                        .register(meterRegistry)
        );
        counter.increment();
        log.error("记录错误 - 类型：{}, 消息：{}", errorType, message);
    }

    /**
     * 记录缓存命中率
     */
    public void recordCacheHit(boolean hit) {
        String name = "cache.operations";
        Counter counter = counters.computeIfAbsent(name + "." + (hit ? "hit" : "miss"), k ->
                Counter.builder(name)
                        .tag("result", hit ? "hit" : "miss")
                        .description("缓存操作")
                        .register(meterRegistry)
        );
        counter.increment();
    }

    /**
     * 记录活跃用户数
     */
    public void recordActiveUsers(int count) {
        String name = "users.active";
        Gauge.builder(name, count, Number::intValue)
                .description("活跃用户数")
                .register(meterRegistry);
    }

    /**
     * 记录 AI 模型调用次数
     */
    public void recordModelCall(String model, String status) {
        String name = "ai.model.calls";
        Counter counter = counters.computeIfAbsent(name + "." + model + "." + status, k ->
                Counter.builder(name)
                        .tag("model", model)
                        .tag("status", status)
                        .description("AI 模型调用次数")
                        .register(meterRegistry)
        );
        counter.increment();
        log.debug("记录 AI 模型调用 - {}, 状态：{}", model, status);
    }

    /**
     * 记录 Token 使用量
     */
    public void recordTokenUsage(String model, int tokens) {
        String name = "ai.tokens.usage";
        Counter counter = counters.computeIfAbsent(name + "." + model, k ->
                Counter.builder(name)
                        .tag("model", model)
                        .description("Token 使用量")
                        .register(meterRegistry)
        );
        counter.increment(tokens);
        log.debug("记录 Token 使用 - {}, 数量：{}", model, tokens);
    }
}
