package lzc.agent.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * WebSocket 消息传输对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebSocketMessage {
    
    /**
     * 消息类型：thinking（思考中）、chunk（文本片段）、code（代码片段）、complete（完成）、error（错误）
     */
    private String type;
    
    /**
     * 消息内容
     */
    private String content;
    
    /**
     * 会话 ID
     */
    private String sessionId;
    
    /**
     * 时间戳
     */
    private Long timestamp;
}
