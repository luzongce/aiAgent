package lzc.agent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 大模型统一配置（支持多模型）
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class AiModelConfig {
    
    /**
     * 当前使用的模型：spark, openai, deepseek, zhipu
     */
    private String currentModel = "spark";
    
    /**
     * OpenAI 配置
     */
    private OpenAiConfig openai = new OpenAiConfig();
    
    /**
     * 星火大模型配置
     */
    private SparkConfig spark = new SparkConfig();
    
    /**
     * DeepSeek 配置
     */
    private DeepSeekConfig deepseek = new DeepSeekConfig();
    
    /**
     * 智谱 AI 配置
     */
    private ZhipuConfig zhipu = new ZhipuConfig();
    
    @Data
    public static class OpenAiConfig {
        private String apiKey;
        private String baseUrl;
        private String model;
        private Double temperature;
        private Integer maxTokens;
    }
    
    @Data
    public static class SparkConfig {
        private String appId;
        private String apiSecret;
        private String apiKey;
        private String baseUrl;
        private String model;
        private Double temperature;
        private Integer maxTokens;
    }
    
    @Data
    public static class DeepSeekConfig {
        private String apiKey;
        private String baseUrl;
        private String model;
        private Double temperature;
        private Integer maxTokens;
    }
    
    @Data
    public static class ZhipuConfig {
        private String apiKey;
        private String baseUrl;
        private String model;
        private Double temperature;
        private Integer maxTokens;
    }
}
