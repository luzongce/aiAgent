package lzc.agent.config;

import com.google.common.util.concurrent.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 限流拦截器 - 基于令牌桶算法
 */
@Slf4j
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    // 每个用户的限流器（按 IP 或用户 ID）
    private final Map<String, RateLimiter> rateLimiters = new ConcurrentHashMap<>();
    
    // 默认每秒 2 个请求
    private static final double DEFAULT_RATE = 2.0;
    
    // 最大请求间隔（秒）
    private static final int MAX_REQUEST_INTERVAL = 60;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 获取客户端标识（优先使用用户 ID，其次使用 IP）
        String clientId = getClientId(request);
        
        // 获取或创建限流器
        RateLimiter limiter = rateLimiters.computeIfAbsent(clientId, k -> RateLimiter.create(DEFAULT_RATE));
        
        // 尝试获取令牌，最多等待 1 秒
        if (!limiter.tryAcquire(1)) {
            log.warn("请求频率过高 - clientId: {}, IP: {}", clientId, getClientIp(request));
            response.setStatus(429); // HTTP 429 Too Many Requests
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"error\":\"请求过于频繁，请稍后再试\",\"code\":429}");
            return false;
        }
        
        return true;
    }

    /**
     * 获取客户端标识
     */
    private String getClientId(HttpServletRequest request) {
        // 优先使用用户 ID
        String userId = (String) request.getAttribute("userId");
        if (userId != null && !userId.isBlank()) {
            return "user:" + userId;
        }
        
        // 使用 IP 地址
        return "ip:" + getClientIp(request);
    }

    /**
     * 获取客户端 IP 地址
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 如果是多个 IP，取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    /**
     * 清理长时间不活跃的限流器（可选，定期调用）
     */
    public void cleanupInactiveLimiters() {
        // TODO: 可以结合定时任务清理
        rateLimiters.clear();
    }
}
