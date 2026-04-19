package lzc.agent.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lzc.agent.entity.AuditLog;
import lzc.agent.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 审计日志服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    /**
     * 记录审计日志
     */
    public void logAudit(String userId, String action, String method, String url,
                         String requestBody, String responseBody, Long processingTimeMs,
                         Integer statusCode, String status, String errorMessage) {
        
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder
                .currentRequestAttributes()).getRequest();
        
        String ipAddress = getClientIp(request);
        String userAgent = request.getHeader("User-Agent");

        AuditLog auditLog = AuditLog.builder()
                .userId(userId != null ? userId : "anonymous")
                .action(action)
                .method(method)
                .url(url)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .requestBody(truncate(requestBody, 2000))
                .responseBody(truncate(responseBody, 2000))
                .processingTimeMs(processingTimeMs)
                .statusCode(statusCode)
                .status(status)
                .errorMessage(errorMessage)
                .build();

        try {
            auditLogRepository.save(auditLog);
            log.debug("审计日志记录成功 - userId: {}, action: {}", userId, action);
        } catch (Exception e) {
            log.error("审计日志记录失败", e);
        }
    }

    /**
     * 记录成功的 API 调用
     */
    public void logSuccess(String userId, String action, String method, String url,
                           Object requestBody, Object responseBody, long processingTimeMs) {
        try {
            logAudit(
                    userId,
                    action,
                    method,
                    url,
                    requestBody != null ? objectMapper.writeValueAsString(requestBody) : null,
                    responseBody != null ? objectMapper.writeValueAsString(responseBody) : null,
                    processingTimeMs,
                    200,
                    "SUCCESS",
                    null
            );
        } catch (Exception e) {
            log.error("序列化审计日志数据失败", e);
        }
    }

    /**
     * 记录失败的 API 调用
     */
    public void logFailure(String userId, String action, String method, String url,
                           Object requestBody, Integer statusCode, String errorMessage) {
        try {
            logAudit(
                    userId,
                    action,
                    method,
                    url,
                    requestBody != null ? objectMapper.writeValueAsString(requestBody) : null,
                    null,
                    null,
                    statusCode,
                    "FAILURE",
                    errorMessage
            );
        } catch (Exception e) {
            log.error("序列化审计日志数据失败", e);
        }
    }

    /**
     * 定时清理 30 天前的审计日志
     */
    @Scheduled(cron = "0 0 2 * * ?") // 每天凌晨 2 点执行
    public void cleanupOldLogs() {
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        try {
            auditLogRepository.deleteByCreatedAtBefore(thirtyDaysAgo);
            log.info("清理审计日志完成，删除了 30 天前的数据");
        } catch (Exception e) {
            log.error("清理审计日志失败", e);
        }
    }

    /**
     * 截断字符串到指定长度
     */
    private String truncate(String str, int maxLength) {
        if (str == null || str.length() <= maxLength) {
            return str;
        }
        return str.substring(0, maxLength) + "...";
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
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
