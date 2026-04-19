package lzc.agent.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lzc.agent.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 审计日志过滤器 - 自动记录所有请求
 */
@Slf4j
@Order(1)
@Component
@RequiredArgsConstructor
public class AuditLogFilter implements Filter {

    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        // 记录开始时间
        long startTime = System.currentTimeMillis();

        // 获取用户 ID（从请求属性）
        String userId = (String) httpRequest.getAttribute("userId");

        // 获取请求体（简化处理，实际可能需要包装 Request）
        String requestBody = null;

        try {
            // 继续执行过滤器链
            chain.doFilter(request, response);
            
            // 计算处理时间
            long processingTime = System.currentTimeMillis() - startTime;
            
            // 获取响应状态码
            int statusCode = httpResponse.getStatus();
            
            // 判断操作类型
            String action = mapAction(httpRequest.getRequestURI(), httpRequest.getMethod());
            
            // 记录审计日志
            if (statusCode >= 400) {
                auditLogService.logFailure(
                        userId,
                        action,
                        httpRequest.getMethod(),
                        httpRequest.getRequestURI(),
                        requestBody,
                        statusCode,
                        "HTTP Error: " + statusCode
                );
            } else {
                auditLogService.logSuccess(
                        userId,
                        action,
                        httpRequest.getMethod(),
                        httpRequest.getRequestURI(),
                        requestBody,
                        null,
                        processingTime
                );
            }
            
        } catch (Exception e) {
            // 记录异常
            long processingTime = System.currentTimeMillis() - startTime;
            String action = mapAction(httpRequest.getRequestURI(), httpRequest.getMethod());
            
            auditLogService.logFailure(
                    userId,
                    action,
                    httpRequest.getMethod(),
                    httpRequest.getRequestURI(),
                    requestBody,
                    500,
                    e.getMessage()
            );
            
            throw e;
        }
    }

    /**
     * 根据 URL 和方法映射操作类型
     */
    private String mapAction(String uri, String method) {
        if (uri.contains("/auth/login")) return "LOGIN";
        if (uri.contains("/auth/register")) return "REGISTER";
        if (uri.contains("/auth/logout")) return "LOGOUT";
        if (uri.contains("/java-agent/ask")) return "ASK_QUESTION";
        if (uri.contains("/java-agent/stream")) return "STREAM_QUESTION";
        if (uri.contains("/history")) return "HISTORY_OPERATION";
        if (uri.contains("/cache")) return "CACHE_OPERATION";
        return method + "_" + uri.replaceAll("/api/", "").replaceAll("/", "_");
    }
}
