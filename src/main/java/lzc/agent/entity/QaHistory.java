package lzc.agent.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 问答历史记录实体
 */
@Entity
@Table(name = "qa_history")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QaHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 会话 ID（用于关联同一轮对话）
     */
    @Column(name = "session_id")
    private String sessionId;

    /**
     * 用户问题
     */
    @Column(name = "question", columnDefinition = "TEXT")
    private String question;

    /**
     * AI 回答
     */
    @Column(name = "answer", columnDefinition = "TEXT")
    private String answer;

    /**
     * 使用的模型（openai/spark 等）
     */
    @Column(name = "ai_model", length = 50)
    private String aiModel;

    /**
     * 处理耗时（毫秒）
     */
    @Column(name = "processing_time_ms")
    private Long processingTimeMs;

    /**
     * 是否成功
     */
    @Column(name = "is_success")
    private Boolean isSuccess = true;

    /**
     * 错误信息（如果失败）
     */
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    /**
     * 创建时间
     */
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    /**
     * IP 地址
     */
    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    /**
     * Token 使用量
     */
    @Column(name = "token_count")
    private Integer tokenCount;
}
