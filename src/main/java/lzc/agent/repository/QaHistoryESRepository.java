package lzc.agent.repository;

import lzc.agent.entity.QaHistoryES;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 问答历史 ES 仓库（全文检索）
 */
@Repository
public interface QaHistoryESRepository extends ElasticsearchRepository<QaHistoryES, String> {

    /**
     * 全文搜索问题
     */
    List<QaHistoryES> findByQuestionContaining(String keyword);

    /**
     * 全文搜索答案
     */
    List<QaHistoryES> findByAnswerContaining(String keyword);

    /**
     * 按会话 ID 搜索
     */
    List<QaHistoryES> findBySessionId(String sessionId);

    /**
     * 按模型和时间范围搜索
     */
    List<QaHistoryES> findByAiModelAndCreatedAtBetween(String model, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 搜索成功记录
     */
    List<QaHistoryES> findByIsSuccessTrueAndCreatedAtBetween(LocalDateTime startTime, LocalDateTime endTime);
}
