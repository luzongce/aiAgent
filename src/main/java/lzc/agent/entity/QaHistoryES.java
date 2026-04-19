package lzc.agent.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.LocalDateTime;

/**
 * 问答历史 ES 实体（用于全文检索）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "qa_history")
public class QaHistoryES {

    @Id
    private String id;

    @Field(type = FieldType.Keyword)
    private Long dbId;

    @Field(type = FieldType.Text, analyzer = "standard", searchAnalyzer = "standard")
    private String question;

    @Field(type = FieldType.Text, analyzer = "standard", searchAnalyzer = "standard")
    private String answer;

    @Field(type = FieldType.Keyword)
    private String aiModel;

    @Field(type = FieldType.Keyword)
    private String sessionId;

    @Field(type = FieldType.Integer)
    private Integer tokenCount;

    @Field(type = FieldType.Boolean)
    private Boolean isSuccess;

    @Field(type = FieldType.Long)
    private Long processingTimeMs;

    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @Field(type = FieldType.Keyword)
    private String ipAddress;
}
