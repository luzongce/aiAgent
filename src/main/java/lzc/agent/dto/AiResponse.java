package lzc.agent.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 响应结果（包含答案和 Token 使用量）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiResponse {
    
    /**
     * AI 回答内容
     */
    private String content;
    
    /**
     * Token 使用量
     */
    private int tokenCount;
}
