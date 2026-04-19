package lzc.agent.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI 模型枚举
 */
@Getter
@AllArgsConstructor
public enum AiModelEnum {
    
    SPARK("spark", "讯飞星火", "星火大模型"),
    OPENAI("openai", "OpenAI", "OpenAI GPT 模型"),
    DEEPSEEK("deepseek", "深度求索", "DeepSeek 大模型"),
    ZHIPU("zhipu", "智谱 AI", "智谱清言大模型");
    
    private final String code;
    private final String name;
    private final String description;
    
    public static AiModelEnum fromCode(String code) {
        for (AiModelEnum model : values()) {
            if (model.getCode().equals(code)) {
                return model;
            }
        }
        return SPARK; // 默认返回星火
    }
}
