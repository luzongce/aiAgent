package lzc.agent.service;

import lzc.agent.config.AiModelConfig;
import lzc.agent.dto.AiResponse;
import lzc.agent.entity.QaHistory;
import lzc.agent.repository.QaHistoryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ast.CompilationUnit;
import com.google.googlejavaformat.java.Formatter;
import com.google.googlejavaformat.java.FormatterException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class JavaAIAgentService {

    private final OkHttpClient okHttpClient;
    private final AiModelConfig aiModelConfig;
    private final QaHistoryRepository qaHistoryRepository;
    private final CacheService cacheService;
    private final MetricsService metricsService;

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 处理 Java 相关问题的核心方法
     * @param userQuestion 用户的 Java 问题（如"写一个 Java 单例模式代码"、"排查空指针异常"）
     * @param sessionId 会话 ID（可选，用于关联历史记录）
     * @param ipAddress 用户 IP 地址
     * @return 结构化的回答
     */
    public String processJavaQuestion(String userQuestion, String sessionId, String ipAddress) {
        long startTime = System.currentTimeMillis();
        boolean isSuccess = true;
        String errorMessage = null;
        
        try {
            // 0. 先检查缓存（优化常见问题响应速度）
            String cachedAnswer = cacheService.getFromCache(userQuestion);
            if (cachedAnswer != null) {
                log.info("缓存命中，直接返回答案");
                return cachedAnswer;
            }
            
            // 1. 预处理：给用户问题添加 Java 场景的 prompt 前缀（定制化提示）
            String enhancedPrompt = buildJavaPrompt(userQuestion);
            
            // 2. 调用大模型获取回答（根据配置自动切换）
            AiResponse aiResponse = callAiModel(enhancedPrompt);
            
            // 3. 后处理：提取代码片段并格式化、校验
            String processedAnswer = postProcessAnswer(aiResponse.getContent());
            
            // 4. 保存到缓存（常见问题 24 小时内不再重复调用 API）
            cacheService.saveToCache(userQuestion, processedAnswer);
            
            // 5. 保存历史记录（带 Token 数量）
            saveHistoryWithTokens(sessionId, userQuestion, processedAnswer, aiModelConfig.getCurrentModel(),
                       System.currentTimeMillis() - startTime, isSuccess, null, ipAddress, aiResponse.getTokenCount());
            
            return processedAnswer;
        } catch (Exception e) {
            log.error("处理 Java 问题失败", e);
            errorMessage = e.getMessage();
            isSuccess = false;
            
            // 保存失败记录
            saveHistory(sessionId, userQuestion, null, aiModelConfig.getCurrentModel(),
                       System.currentTimeMillis() - startTime, isSuccess, errorMessage, ipAddress);
            
            return "抱歉，处理你的 Java 问题时出错：" + e.getMessage();
        }
    }
    
    /**
     * 重载方法（保持向后兼容）
     */
    public String processJavaQuestion(String userQuestion) {
        return processJavaQuestion(userQuestion, null, null);
    }
    
    /**
     * 流式处理 Java 问题（SSE 实时输出）
     */
    public void processJavaQuestionStreaming(String userQuestion, String sessionId, SseEmitter emitter) {
        long startTime = System.currentTimeMillis();
        boolean isSuccess = true;
        String errorMessage = null;
        StringBuilder fullAnswer = new StringBuilder();
        
        try {
            // 1. 预处理：构建带上下文的 Prompt（如果有 sessionId）
            String enhancedPrompt;
            if (sessionId != null && !sessionId.isBlank()) {
                enhancedPrompt = buildContextualPrompt(userQuestion, sessionId);
            } else {
                enhancedPrompt = buildJavaPrompt(userQuestion);
            }
            
            // 2. 调用大模型获取流式回答（返回 token 数量）
            int tokenCount = streamCallAiModel(enhancedPrompt, emitter, fullAnswer);
            
            // 3. 保存到缓存
            cacheService.saveToCache(userQuestion, fullAnswer.toString());
            
            // 4. 保存历史记录（带 Token 数量）
            saveHistoryWithTokens(sessionId, userQuestion, fullAnswer.toString(), aiModelConfig.getCurrentModel(),
                       System.currentTimeMillis() - startTime, isSuccess, null, null, tokenCount);
            
        } catch (Exception e) {
            log.error("流式处理 Java 问题失败", e);
            errorMessage = e.getMessage();
            isSuccess = false;
            
            // 保存失败记录
            saveHistory(sessionId, userQuestion, null, aiModelConfig.getCurrentModel(),
                       System.currentTimeMillis() - startTime, isSuccess, errorMessage, null);
            
            try {
                emitter.send(SseEmitter.event()
                        .name("error")
                        .data("处理失败：" + e.getMessage()));
            } catch (IOException ex) {
                // ignore
            }
        }
    }
    
    /**
     * 保存问答历史到数据库
     */
    private void saveHistory(String sessionId, String question, String answer, String model,
                            Long processingTime, Boolean isSuccess, String errorMessage, String ipAddress) {
        saveHistoryWithTokens(sessionId, question, answer, model, processingTime, isSuccess, errorMessage, ipAddress, 0);
    }
    
    /**
     * 保存问答历史到数据库（带 Token 数量）
     */
    private void saveHistoryWithTokens(String sessionId, String question, String answer, String model,
                                      Long processingTime, Boolean isSuccess, String errorMessage, String ipAddress, int tokenCount) {
        try {
            QaHistory history = QaHistory.builder()
                    .sessionId(sessionId != null ? sessionId : "default")
                    .question(question)
                    .answer(answer)
                    .aiModel(model)
                    .processingTimeMs(processingTime)
                    .isSuccess(isSuccess)
                    .errorMessage(errorMessage)
                    .ipAddress(ipAddress)
                    .tokenCount(tokenCount)
                    .build();
            
            qaHistoryRepository.save(history);
            log.info("已保存问答历史：{}, Token: {}", question.substring(0, Math.min(50, question.length())), tokenCount);
        } catch (Exception e) {
            log.error("保存历史记录失败", e);
        }
    }

    /**
     * 构建 Java 场景的定制化 Prompt
     */
    private String buildJavaPrompt(String userQuestion) {
        String template = """
                你是一个专业的 Java 开发智能助手，请严格按照以下要求回答问题：
                1. 所有 Java 代码必须符合 Java 17 规范，格式规范，无语法错误；
                2. 回答需详细完整，包含「问题分析」+「代码实现（如有）」+「详细代码解释」三部分；
                3. 代码片段使用 ```java ``` 包裹，便于解析；
                4. 优先使用标准库，避免引入不必要的第三方依赖；
                5. 对于异常排查类问题，需指出可能原因和解决方案；
                6. **请提供详细、完整的回答，不要省略重要内容**；
                7. 代码示例要包含完整的注释和说明。
                    
                用户问题：%s
                """;
        return String.format(template, userQuestion);
    }
    
    /**
     * 构建带上下文的 Prompt（多轮对话）
     */
    private String buildContextualPrompt(String userQuestion, String sessionId) {
        // 从缓存或数据库获取历史对话
        List<QaHistory> recentHistory = qaHistoryRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
        
        StringBuilder contextBuilder = new StringBuilder();
        contextBuilder.append("""
                你是一个专业的 Java 开发智能助手。以下是之前的对话历史：
                
                """);
        
        // 添加最近 5 条历史记录作为上下文
        recentHistory.stream()
            .limit(5)
            .forEach(history -> {
                contextBuilder.append("用户：").append(history.getQuestion()).append("\n");
                if (history.getAnswer() != null) {
                    contextBuilder.append("助手：").append(history.getAnswer()).append("\n\n");
                }
            });
        
        contextBuilder.append("\n当前问题：").append(userQuestion).append("\n");
        contextBuilder.append("""
                
                请根据上述对话历史，连贯地回答当前问题。注意：
                1. 保持回答的连贯性和一致性
                2. 引用之前提到的代码或概念时需准确
                3. 如果有代码示例，确保与之前的讨论一致
                """);
        
        return contextBuilder.toString();
    }

    /**
     * 调用大模型 API 获取回答（根据配置自动切换 OpenAI 或星火）
     * @return AiResponse 包含答案内容和 Token 数量
     */
    private AiResponse callAiModel(String prompt) throws Exception {
        String currentModel = aiModelConfig.getCurrentModel();
            
        if ("openai".equalsIgnoreCase(currentModel)) {
            return callOpenAI(prompt);
        } else if ("spark".equalsIgnoreCase(currentModel)) {
            return callSparkAI(prompt);
        } else if ("deepseek".equalsIgnoreCase(currentModel)) {
            return callDeepSeek(prompt);
        } else if ("zhipu".equalsIgnoreCase(currentModel)) {
            return callZhipu(prompt);
        } else {
            throw new IllegalArgumentException("不支持的模型类型：" + currentModel + ", 请配置为 'openai'、'spark'、'deepseek' 或'zhipu'");
        }
    }
        
    /**
     * 流式调用大模型 API（SSE 实时输出）
     * @return int Token 使用量
     */
    private int streamCallAiModel(String prompt, SseEmitter emitter, StringBuilder fullAnswer) throws Exception {
        String currentModel = aiModelConfig.getCurrentModel();
            
        if ("openai".equalsIgnoreCase(currentModel)) {
            return streamCallOpenAI(prompt, emitter, fullAnswer);
        } else if ("spark".equalsIgnoreCase(currentModel)) {
            return streamCallSparkAI(prompt, emitter, fullAnswer);
        } else if ("deepseek".equalsIgnoreCase(currentModel)) {
            return streamCallDeepSeek(prompt, emitter, fullAnswer);
        } else if ("zhipu".equalsIgnoreCase(currentModel)) {
            return streamCallZhipu(prompt, emitter, fullAnswer);
        } else {
            throw new IllegalArgumentException("不支持的模型类型：" + currentModel);
        }
    }
    
    /**
     * 调用 OpenAI API 获取回答
     * @return AiResponse 包含答案内容和 Token 数量
     */
    private AiResponse callOpenAI(String prompt) throws IOException {
        // 构建请求体
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", aiModelConfig.getOpenai().getModel());
        requestBody.put("temperature", aiModelConfig.getOpenai().getTemperature());
        requestBody.put("max_tokens", aiModelConfig.getOpenai().getMaxTokens());
        
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);
        messages.add(message);
        requestBody.put("messages", messages);
        
        // 创建 HTTP 请求
        Request request = new Request.Builder()
                .url(aiModelConfig.getOpenai().getBaseUrl() + "/chat/completions")
                .addHeader("Authorization", "Bearer " + aiModelConfig.getOpenai().getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                        objectMapper.writeValueAsString(requestBody),
                        MediaType.parse("application/json; charset=utf-8")
                ))
                .build();
        
        // 执行请求
        try (Response response = okHttpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("API 调用失败：" + response.message());
            }
            
            String responseBody = response.body().string();
            JsonNode jsonNode = objectMapper.readTree(responseBody);
            String content = jsonNode.get("choices").get(0).get("message").get("content").asText();
            
            // 解析 Token 使用量
            int totalTokens = 0;
            JsonNode usageNode = jsonNode.get("usage");
            if (usageNode != null) {
                int inputTokens = usageNode.get("prompt_tokens").asInt();
                int outputTokens = usageNode.get("completion_tokens").asInt();
                totalTokens = usageNode.get("total_tokens").asInt();
                
                log.info("OpenAI Token 使用 - 输入：{}, 输出：{}, 总计：{}", inputTokens, outputTokens, totalTokens);
                
                // 记录到监控系统
                metricsService.recordTokenUsage("openai", totalTokens);
            }
            
            return AiResponse.builder()
                    .content(content)
                    .tokenCount(totalTokens)
                    .build();
        }
    }
    
    /**
     * 流式调用 OpenAI API（SSE）
     * @return int Token 使用量
     */
    private int streamCallOpenAI(String prompt, SseEmitter emitter, StringBuilder fullAnswer) throws Exception {
        // 构建请求体（添加 stream=true）
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", aiModelConfig.getOpenai().getModel());
        requestBody.put("temperature", aiModelConfig.getOpenai().getTemperature());
        requestBody.put("max_tokens", aiModelConfig.getOpenai().getMaxTokens());
        requestBody.put("stream", true); // 启用流式
        
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);
        messages.add(message);
        requestBody.put("messages", messages);
        
        // 创建 HTTP 请求
        Request request = new Request.Builder()
                .url(aiModelConfig.getOpenai().getBaseUrl() + "/chat/completions")
                .addHeader("Authorization", "Bearer " + aiModelConfig.getOpenai().getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                        objectMapper.writeValueAsString(requestBody),
                        MediaType.parse("application/json; charset=utf-8")
                ))
                .build();
        
        // 执行请求并处理流式响应
        try (Response response = okHttpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("API 调用失败：" + response.message());
            }
            
            // 读取流式数据
            String line;
            int chunkCount = 0;
            int totalTokens = 0;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body().byteStream()))) {
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("data: ")) {
                        String data = line.substring(6);
                        if ("[DONE]".equals(data)) {
                            break;
                        }
                        
                        // 解析 SSE 数据
                        JsonNode jsonNode = objectMapper.readTree(data);
                        JsonNode choices = jsonNode.get("choices");
                        if (choices != null && choices.size() > 0) {
                            String content = choices.get(0).get("delta").get("content").asText();
                            fullAnswer.append(content);
                            chunkCount++;
                            
                            // 实时发送到前端
                            try {
                                emitter.send(SseEmitter.event()
                                        .name("message")
                                        .data(Map.of(
                                                "content", content,
                                                "type", "text"
                                        )));
                            } catch (IOException e) {
                                log.error("发送 SSE 数据失败 #{}", chunkCount, e);
                                throw e;
                            }
                        }
                        
                        // 检查是否有 usage 字段
                        JsonNode usageNode = jsonNode.get("usage");
                        if (usageNode != null) {
                            totalTokens = usageNode.get("total_tokens").asInt();
                            log.info("OpenAI 流式 Token 使用 - 总计：{}", totalTokens);
                            metricsService.recordTokenUsage("openai", totalTokens);
                        }
                    }
                }
            }
            log.info("流式输出：接收到 {} 个数据块，总字符数：{}, Token: {}", chunkCount, fullAnswer.length(), totalTokens);
            
            return totalTokens;
        }
    }
    
    /**
     * 调用星火大模型 API 获取回答
     * @return AiResponse 包含答案内容和 Token 数量
     */
    private AiResponse callSparkAI(String prompt) throws Exception {
        // 构建请求 URL
        String url = aiModelConfig.getSpark().getBaseUrl();
        
        // 构建鉴权头
        Map<String, String> authHeaders = buildAuthHeaders(url);
        
        log.info("星火 API 请求 URL: {}", url);
        log.info("Authorization: Bearer {}...", aiModelConfig.getSpark().getApiSecret().substring(0, Math.min(20, aiModelConfig.getSpark().getApiSecret().length())));
        log.info("请求 prompt: {}", prompt.substring(0, Math.min(100, prompt.length())));
        
        // 构建请求体
        Map<String, Object> requestBody = new HashMap<>();
        Map<String, Object> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(message);
        requestBody.put("messages", messages);
        requestBody.put("model", aiModelConfig.getSpark().getModel());
        requestBody.put("temperature", aiModelConfig.getSpark().getTemperature());
        requestBody.put("max_tokens", aiModelConfig.getSpark().getMaxTokens());
        
        log.info("完整请求体：{}", objectMapper.writeValueAsString(requestBody));
        
        // 创建 HTTP 请求
        Request request = new Request.Builder()
                .url(url + "chat/completions")
                .addHeader("Authorization", authHeaders.get("Authorization"))
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                        objectMapper.writeValueAsString(requestBody),
                        MediaType.parse("application/json; charset=utf-8")
                ))
                .build();
        
        // 执行请求
        try (Response response = okHttpClient.newCall(request).execute()) {
            log.info("响应状态码：{}", response.code());
            log.info("响应消息：{}", response.message());
            
            if (!response.isSuccessful() || response.body() == null) {
                String errorBody = response.body() != null ? response.body().string() : "无响应体";
                log.error("API 调用失败，状态码：{}, 消息：{}, 响应体：{}", response.code(), response.message(), errorBody);
                throw new IOException("API 调用失败：" + response.message());
            }
            
            String responseBody = response.body().string();
            log.info("星火 API 完整响应：{}", responseBody);
            JsonNode jsonNode = objectMapper.readTree(responseBody);
            String content = jsonNode.get("choices").get(0).get("message").get("content").asText();
            
            // 解析 Token 使用量（星火 API 的 usage 字段）
            int totalTokens = 0;
            JsonNode usageNode = jsonNode.get("usage");
            if (usageNode != null) {
                int inputTokens = usageNode.get("prompt_tokens").asInt();
                int outputTokens = usageNode.get("completion_tokens").asInt();
                totalTokens = usageNode.get("total_tokens").asInt();
                
                log.info("星火 Token 使用 - 输入：{}, 输出：{}, 总计：{}", inputTokens, outputTokens, totalTokens);
                
                // 记录到监控系统
                metricsService.recordTokenUsage("spark", totalTokens);
            } else {
                log.warn("星火 API 响应中没有 usage 字段！");
            }
            
            return AiResponse.builder()
                    .content(content)
                    .tokenCount(totalTokens)
                    .build();
        }
    }
    
    /**
     * 构建星火鉴权头
     */
    private Map<String, String> buildAuthHeaders(String url) throws Exception {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + aiModelConfig.getSpark().getApiSecret());
        return headers;
    }
    
    /**
     * 流式调用星火大模型 API（SSE）
     * @return int Token 使用量
     */
    private int streamCallSparkAI(String prompt, SseEmitter emitter, StringBuilder fullAnswer) throws Exception {
        // 构建请求 URL
        String url = aiModelConfig.getSpark().getBaseUrl();
        
        // 构建鉴权头
        Map<String, String> authHeaders = buildAuthHeaders(url);
        
        log.info("星火 API 流式请求 URL: {}", url);
        
        // 构建请求体（添加 stream=true）
        Map<String, Object> requestBody = new HashMap<>();
        Map<String, Object> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(message);
        requestBody.put("messages", messages);
        requestBody.put("model", aiModelConfig.getSpark().getModel());
        requestBody.put("temperature", aiModelConfig.getSpark().getTemperature());
        requestBody.put("max_tokens", aiModelConfig.getSpark().getMaxTokens());
        requestBody.put("stream", true); // 启用流式
        
        // 创建 HTTP 请求
        Request request = new Request.Builder()
                .url(url + "chat/completions")
                .addHeader("Authorization", authHeaders.get("Authorization"))
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                        objectMapper.writeValueAsString(requestBody),
                        MediaType.parse("application/json; charset=utf-8")
                ))
                .build();
        
        // 执行请求并处理流式响应
        try (Response response = okHttpClient.newCall(request).execute()) {
            log.info("星火流式响应状态码：{}", response.code());
            
            if (!response.isSuccessful() || response.body() == null) {
                String errorBody = response.body() != null ? response.body().string() : "无响应体";
                log.error("API 调用失败，状态码：{}, 消息：{}, 响应体：{}", response.code(), response.message(), errorBody);
                throw new IOException("API 调用失败：" + response.message());
            }
            
            // 读取流式数据
            String line;
            int chunkCount = 0;
            int totalTokens = 0;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body().byteStream()))) {
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("data: ")) {
                        String data = line.substring(6);
                        if ("[DONE]".equals(data)) {
                            break;
                        }
                        
                        // 解析 SSE 数据
                        JsonNode jsonNode = objectMapper.readTree(data);
                        JsonNode choices = jsonNode.get("choices");
                        if (choices != null && choices.size() > 0) {
                            String content = choices.get(0).get("delta").get("content").asText();
                            if (content != null) {
                                fullAnswer.append(content);
                                chunkCount++;
                                
                                log.debug("发送内容片段 #{}: {}", chunkCount, content);
                                
                                // 实时发送到前端
                                try {
                                    emitter.send(SseEmitter.event()
                                            .name("message")
                                            .data(Map.of(
                                                    "content", content,
                                                    "type", "text"
                                            )));
                                } catch (IOException e) {
                                    log.error("发送 SSE 数据失败 #{}", chunkCount, e);
                                    throw e;
                                }
                            }
                        }
                        
                        // 检查是否有 usage 字段（通常在最后一个消息中）
                        JsonNode usageNode = jsonNode.get("usage");
                        if (usageNode != null) {
                            int inputTokens = usageNode.get("prompt_tokens").asInt();
                            int outputTokens = usageNode.get("completion_tokens").asInt();
                            totalTokens = usageNode.get("total_tokens").asInt();
                            
                            log.info("星火流式 Token 使用 - 输入：{}, 输出：{}, 总计：{}", inputTokens, outputTokens, totalTokens);
                            
                            // 记录到监控系统
                            metricsService.recordTokenUsage("spark", totalTokens);
                        }
                    }
                }
            }
            log.info("星火流式输出：接收到 {} 个数据块，总字符数：{}, Token: {}", chunkCount, fullAnswer.length(), totalTokens);
            
            return totalTokens;
        }
    }
    /**
     * HMAC-SHA256 加密
     */
    private String hmacSHA256(String data, String key) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(), "HmacSHA256");
        mac.init(secretKey);
        byte[] rawHmac = mac.doFinal(data.getBytes());
        return Base64.getEncoder().encodeToString(rawHmac);
    }

    /**
     * 后处理回答：格式化代码、校验语法、美化输出
     */
    private String postProcessAnswer(String aiAnswer) {
        // 1. 清理多余的空白行和格式标记
        String cleanedAnswer = aiAnswer.replaceAll("\\n{3,}", "\n\n"); // 将 3 个以上换行符替换为 2 个
        
        // 2. 提取并格式化所有 Java 代码片段 (匹配 ```java ... ```)
        String codePattern = "```java([\\s\\S]*?)```";
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(codePattern);
        java.util.regex.Matcher matcher = pattern.matcher(cleanedAnswer);
            
        StringBuffer processedAnswer = new StringBuffer();
        while (matcher.find()) {
            String rawCode = matcher.group(1).trim();
            // 1. 语法校验 (使用 Java 17 语法支持)
            JavaParser javaParser = new JavaParser();
            javaParser.getParserConfiguration().setLanguageLevel(com.github.javaparser.ParserConfiguration.LanguageLevel.JAVA_17);
            ParseResult<CompilationUnit> parseResult = javaParser.parse(rawCode);
            if (parseResult.getProblems().isEmpty()) {
                // 2. 代码格式化 (暂时禁用，避免 JDK21 模块访问问题)
                // String formattedCode = new Formatter().formatSource(rawCode);
                String formattedCode = rawCode;
                // 替换原代码为格式化后的代码，保持 Markdown 格式
                matcher.appendReplacement(processedAnswer, "```java\n" + formattedCode + "\n```");
            } else {
                // 代码有语法问题，标注并保留原代码
                String errorMsg = "⚠️ 代码存在语法问题：" + parseResult.getProblems().get(0).getMessage();
                matcher.appendReplacement(processedAnswer, "```java\n" + rawCode + "\n```\n> " + errorMsg);
            }
        }
        matcher.appendTail(processedAnswer);
            
        return processedAnswer.toString();
    }
    
    /**
     * 调用 DeepSeek API 获取回答
     * @return AiResponse 包含答案内容和 Token 数量
     */
    private AiResponse callDeepSeek(String prompt) throws IOException {
        // 构建请求体
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", aiModelConfig.getDeepseek().getModel());
        requestBody.put("temperature", aiModelConfig.getDeepseek().getTemperature());
        requestBody.put("max_tokens", aiModelConfig.getDeepseek().getMaxTokens());
        
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);
        messages.add(message);
        requestBody.put("messages", messages);
        
        // 创建 HTTP 请求
        Request request = new Request.Builder()
                .url(aiModelConfig.getDeepseek().getBaseUrl() + "/chat/completions")
                .addHeader("Authorization", "Bearer " + aiModelConfig.getDeepseek().getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                        objectMapper.writeValueAsString(requestBody),
                        MediaType.parse("application/json; charset=utf-8")
                ))
                .build();
        
        // 执行请求
        try (Response response = okHttpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("API 调用失败：" + response.message());
            }
            
            String responseBody = response.body().string();
            JsonNode jsonNode = objectMapper.readTree(responseBody);
            String content = jsonNode.get("choices").get(0).get("message").get("content").asText();
            
            // 解析 Token 使用量（DeepSeek API 的 usage 字段）
            int totalTokens = 0;
            JsonNode usageNode = jsonNode.get("usage");
            if (usageNode != null) {
                int inputTokens = usageNode.get("prompt_tokens").asInt();
                int outputTokens = usageNode.get("completion_tokens").asInt();
                totalTokens = usageNode.get("total_tokens").asInt();
                
                log.info("DeepSeek Token 使用 - 输入：{}, 输出：{}, 总计：{}", inputTokens, outputTokens, totalTokens);
                
                // 记录到监控系统
                metricsService.recordTokenUsage("deepseek", totalTokens);
            }
            
            return AiResponse.builder()
                    .content(content)
                    .tokenCount(totalTokens)
                    .build();
        }
    }
    
    /**
     * 流式调用 DeepSeek API（SSE）
     * @return int Token 使用量
     */
    private int streamCallDeepSeek(String prompt, SseEmitter emitter, StringBuilder fullAnswer) throws Exception {
        // 构建请求体（添加 stream=true）
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", aiModelConfig.getDeepseek().getModel());
        requestBody.put("temperature", aiModelConfig.getDeepseek().getTemperature());
        requestBody.put("max_tokens", aiModelConfig.getDeepseek().getMaxTokens());
        requestBody.put("stream", true); // 启用流式
        
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);
        messages.add(message);
        requestBody.put("messages", messages);
        
        // 创建 HTTP 请求
        Request request = new Request.Builder()
                .url(aiModelConfig.getDeepseek().getBaseUrl() + "/chat/completions")
                .addHeader("Authorization", "Bearer " + aiModelConfig.getDeepseek().getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                        objectMapper.writeValueAsString(requestBody),
                        MediaType.parse("application/json; charset=utf-8")
                ))
                .build();
        
        // 执行请求并处理流式响应
        try (Response response = okHttpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("API 调用失败：" + response.message());
            }
            
            // 读取流式数据
            String line;
            int chunkCount = 0;
            int totalTokens = 0;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body().byteStream()))) {
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("data: ")) {
                        String data = line.substring(6);
                        if ("[DONE]".equals(data)) {
                            break;
                        }
                        
                        // 解析 SSE 数据
                        JsonNode jsonNode = objectMapper.readTree(data);
                        JsonNode choices = jsonNode.get("choices");
                        if (choices != null && choices.size() > 0) {
                            String content = choices.get(0).get("delta").get("content").asText();
                            fullAnswer.append(content);
                            chunkCount++;
                            
                            // 实时发送到前端
                            try {
                                emitter.send(SseEmitter.event()
                                        .name("message")
                                        .data(Map.of(
                                                "content", content,
                                                "type", "text"
                                        )));
                            } catch (IOException e) {
                                log.error("发送 SSE 数据失败 #{}", chunkCount, e);
                                throw e;
                            }
                        }
                        
                        // 检查是否有 usage 字段
                        JsonNode usageNode = jsonNode.get("usage");
                        if (usageNode != null) {
                            totalTokens = usageNode.get("total_tokens").asInt();
                            log.info("DeepSeek 流式 Token 使用 - 总计：{}", totalTokens);
                            metricsService.recordTokenUsage("deepseek", totalTokens);
                        }
                    }
                }
            }
            log.info("流式输出：接收到 {} 个数据块，总字符数：{}, Token: {}", chunkCount, fullAnswer.length(), totalTokens);
            
            return totalTokens;
        }
    }
    
    /**
     * 调用智谱 AI API 获取回答
     * @return AiResponse 包含答案内容和 Token 数量
     */
    private AiResponse callZhipu(String prompt) throws IOException {
        // 构建请求体
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", aiModelConfig.getZhipu().getModel());
        requestBody.put("temperature", aiModelConfig.getZhipu().getTemperature());
        requestBody.put("max_tokens", aiModelConfig.getZhipu().getMaxTokens());
        
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);
        messages.add(message);
        requestBody.put("messages", messages);
        
        // 创建 HTTP 请求
        Request request = new Request.Builder()
                .url(aiModelConfig.getZhipu().getBaseUrl() + "/chat/completions")
                .addHeader("Authorization", "Bearer " + aiModelConfig.getZhipu().getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                        objectMapper.writeValueAsString(requestBody),
                        MediaType.parse("application/json; charset=utf-8")
                ))
                .build();
        
        // 执行请求
        try (Response response = okHttpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("API 调用失败：" + response.message());
            }
            
            String responseBody = response.body().string();
            JsonNode jsonNode = objectMapper.readTree(responseBody);
            String content = jsonNode.get("choices").get(0).get("message").get("content").asText();
            
            // 解析 Token 使用量（智谱 AI API 的 usage 字段）
            int totalTokens = 0;
            JsonNode usageNode = jsonNode.get("usage");
            if (usageNode != null) {
                int inputTokens = usageNode.get("prompt_tokens").asInt();
                int outputTokens = usageNode.get("completion_tokens").asInt();
                totalTokens = usageNode.get("total_tokens").asInt();
                
                log.info("智谱 AI Token 使用 - 输入：{}, 输出：{}, 总计：{}", inputTokens, outputTokens, totalTokens);
                
                // 记录到监控系统
                metricsService.recordTokenUsage("zhipu", totalTokens);
            }
            
            return AiResponse.builder()
                    .content(content)
                    .tokenCount(totalTokens)
                    .build();
        }
    }
    
    /**
     * 流式调用智谱 AI API（SSE）
     * @return int Token 使用量
     */
    private int streamCallZhipu(String prompt, SseEmitter emitter, StringBuilder fullAnswer) throws Exception {
        // 构建请求体（添加 stream=true）
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", aiModelConfig.getZhipu().getModel());
        requestBody.put("temperature", aiModelConfig.getZhipu().getTemperature());
        requestBody.put("max_tokens", aiModelConfig.getZhipu().getMaxTokens());
        requestBody.put("stream", true); // 启用流式
        
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);
        messages.add(message);
        requestBody.put("messages", messages);
        
        // 创建 HTTP 请求
        Request request = new Request.Builder()
                .url(aiModelConfig.getZhipu().getBaseUrl() + "/chat/completions")
                .addHeader("Authorization", "Bearer " + aiModelConfig.getZhipu().getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                        objectMapper.writeValueAsString(requestBody),
                        MediaType.parse("application/json; charset=utf-8")
                ))
                .build();
        
        // 执行请求并处理流式响应
        try (Response response = okHttpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("API 调用失败：" + response.message());
            }
            
            // 读取流式数据
            String line;
            int chunkCount = 0;
            int totalTokens = 0;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body().byteStream()))) {
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("data: ")) {
                        String data = line.substring(6);
                        if ("[DONE]".equals(data)) {
                            break;
                        }
                        
                        // 解析 SSE 数据
                        JsonNode jsonNode = objectMapper.readTree(data);
                        JsonNode choices = jsonNode.get("choices");
                        if (choices != null && choices.size() > 0) {
                            String content = choices.get(0).get("delta").get("content").asText();
                            if (content != null) {
                                fullAnswer.append(content);
                                chunkCount++;
                                
                                log.debug("发送内容片段 #{}: {}", chunkCount, content);
                                
                                // 实时发送到前端
                                try {
                                    emitter.send(SseEmitter.event()
                                            .name("message")
                                            .data(Map.of(
                                                    "content", content,
                                                    "type", "text"
                                            )));
                                } catch (IOException e) {
                                    log.error("发送 SSE 数据失败 #{}", chunkCount, e);
                                    throw e;
                                }
                            }
                        }
                        
                        // 检查是否有 usage 字段
                        JsonNode usageNode = jsonNode.get("usage");
                        if (usageNode != null) {
                            totalTokens = usageNode.get("total_tokens").asInt();
                            log.info("智谱 AI 流式 Token 使用 - 总计：{}", totalTokens);
                            metricsService.recordTokenUsage("zhipu", totalTokens);
                        }
                    }
                }
            }
            log.info("智谱 AI 流式输出：接收到 {} 个数据块，总字符数：{}, Token: {}", chunkCount, fullAnswer.length(), totalTokens);
            
            return totalTokens;
        }
    }

}
