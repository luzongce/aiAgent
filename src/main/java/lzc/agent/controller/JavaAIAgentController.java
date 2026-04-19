package lzc.agent.controller;

import lzc.agent.service.JavaAIAgentService;
import lzc.agent.service.QaHistoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@RestController
@RequestMapping("/api/java-agent")
@RequiredArgsConstructor
public class JavaAIAgentController {

    private final JavaAIAgentService javaAIAgentService;
    private final QaHistoryService qaHistoryService;

    /**
     * 处理 Java 问题的接口（普通同步）- 已注释
     * @param request 请求体，包含 key 为"question"的字符串
     * @param sessionId 可选的会话 ID（用于关联历史）
     * @return 结构化的回答
     */
    // @PostMapping("/ask")  // 已注释，保留流式接口 /stream
    public ResponseEntity<Map<String, String>> askJavaQuestion(
            @RequestBody Map<String, String> request,
            @RequestHeader(value = "X-Session-ID", required = false) String sessionId) {
        
        String question = request.getOrDefault("question", "");
        if (question.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "问题不能为空"));
        }
        
        // 如果没有传入 sessionId，生成一个新的
        if (sessionId == null || sessionId.isBlank()) {
            sessionId = qaHistoryService.generateSessionId();
        }
        
        // 获取用户 IP
        String ipAddress = getClientIp(request);
        
        String answer = javaAIAgentService.processJavaQuestion(question, sessionId, ipAddress);
        System.out.println("answer: " + answer);
        
        return ResponseEntity.ok(Map.of(
                "answer", answer,
                "sessionId", sessionId
        ));
    }
    
    /**
     * 流式响应接口（SSE）- 实时输出 AI 回答
     */
    @GetMapping(value = "/stream", produces = "text/event-stream;charset=UTF-8")
    public SseEmitter streamAskJavaQuestion(
            @RequestParam String question,
            @RequestHeader(value = "X-Session-ID", required = false) String sessionId) {
        
        if (question == null || question.isBlank()) {
            SseEmitter emitter = new SseEmitter();
            try {
                emitter.send(SseEmitter.event().name("error").data("问题不能为空"));
                emitter.complete();
            } catch (IOException e) {
                emitter.completeWithError(e);
            }
            return emitter;
        }
        
        // 如果没有传入 sessionId，生成一个新的
        if (sessionId == null || sessionId.isBlank()) {
            sessionId = qaHistoryService.generateSessionId();
        }
        
        final String finalSessionId = sessionId; // 创建 final 副本用于 lambda
        
        // 创建 SSE Emitter，设置超时时间为 5 分钟
        SseEmitter emitter = new SseEmitter(300000L);
        
        // 异步处理流式响应
        CompletableFuture.runAsync(() -> {
            try {
                // 发送会话 ID
                emitter.send(SseEmitter.event()
                        .name("session")
                        .data(Map.of("sessionId", finalSessionId)));
                
                // 流式处理问题
                javaAIAgentService.processJavaQuestionStreaming(question, finalSessionId, emitter);
                
                // 完成
                emitter.complete();
            } catch (Exception e) {
                log.error("SSE 处理失败", e);
                try {
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data("处理失败：" + e.getMessage()));
                } catch (IOException ex) {
                    // ignore
                }
                emitter.completeWithError(e);
            }
        });
        
        // 设置完成回调
        emitter.onCompletion(() -> {
            log.info("SSE 连接完成，sessionId: {}", finalSessionId);
        });
        
        emitter.onTimeout(() -> {
            log.warn("SSE 连接超时，sessionId: {}", finalSessionId);
            try {
                emitter.send(SseEmitter.event()
                        .name("error")
                        .data("连接超时"));
            } catch (IOException e) {
                // ignore
            }
            emitter.complete();
        });
        
        return emitter;
    }
    
    /**
     * 获取客户端 IP 地址
     */
    private String getClientIp(Map<String, String> request) {
        // 简化实现，实际需要从 HttpServletRequest 获取
        return "127.0.0.1";
    }
}
