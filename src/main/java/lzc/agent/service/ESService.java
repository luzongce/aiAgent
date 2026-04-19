package lzc.agent.service;

import lzc.agent.entity.QaHistory;
import lzc.agent.entity.QaHistoryES;
import lzc.agent.repository.QaHistoryESRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * ES 搜索服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ESService {

    private final QaHistoryESRepository esRepository;
    private final ElasticsearchOperations elasticsearchOperations;

    /**
     * 同步单条记录到 ES
     */
    @Transactional
    public void syncToES(QaHistory history) {
        try {
            QaHistoryES esHistory = QaHistoryES.builder()
                    .dbId(history.getId())
                    .question(history.getQuestion())
                    .answer(history.getAnswer())
                    .aiModel(history.getAiModel())
                    .sessionId(history.getSessionId())
                    .tokenCount(history.getTokenCount())
                    .isSuccess(history.getIsSuccess())
                    .processingTimeMs(history.getProcessingTimeMs())
                    .createdAt(history.getCreatedAt())
                    .ipAddress(history.getIpAddress())
                    .build();

            esRepository.save(esHistory);
            log.debug("同步历史记录到 ES: {}", history.getId());
        } catch (Exception e) {
            log.error("同步到 ES 失败", e);
        }
    }

    /**
     * 批量同步到 ES
     */
    @Transactional
    public void batchSyncToES(List<QaHistory> histories) {
        try {
            List<QaHistoryES> esHistories = histories.stream()
                    .map(history -> QaHistoryES.builder()
                            .dbId(history.getId())
                            .question(history.getQuestion())
                            .answer(history.getAnswer())
                            .aiModel(history.getAiModel())
                            .sessionId(history.getSessionId())
                            .tokenCount(history.getTokenCount())
                            .isSuccess(history.getIsSuccess())
                            .processingTimeMs(history.getProcessingTimeMs())
                            .createdAt(history.getCreatedAt())
                            .ipAddress(history.getIpAddress())
                            .build())
                    .collect(Collectors.toList());

            esRepository.saveAll(esHistories);
            log.info("批量同步 {} 条记录到 ES", histories.size());
        } catch (Exception e) {
            log.error("批量同步到 ES 失败", e);
        }
    }

    /**
     * 全文搜索（支持中文分词）
     */
    public List<QaHistoryES> search(String keyword) {
        try {
            Criteria criteria = new Criteria("question").contains(keyword)
                    .or(new Criteria("answer").contains(keyword));
            
            CriteriaQuery query = new CriteriaQuery(criteria);
            SearchHits<QaHistoryES> searchHits = elasticsearchOperations.search(query, QaHistoryES.class);
            
            return searchHits.getSearchHits().stream()
                    .map(SearchHit::getContent)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("ES 搜索失败", e);
            return new ArrayList<>();
        }
    }

    /**
     * 按会话搜索
     */
    public List<QaHistoryES> searchBySession(String sessionId) {
        return esRepository.findBySessionId(sessionId);
    }

    /**
     * 按模型和时间范围搜索
     */
    public List<QaHistoryES> searchByModelAndDate(String model, LocalDateTime startTime, LocalDateTime endTime) {
        return esRepository.findByAiModelAndCreatedAtBetween(model, startTime, endTime);
    }

    /**
     * 高亮搜索（需要配置高亮）
     */
    public List<QaHistoryES> searchWithHighlight(String keyword) {
        // TODO: 配置高亮显示
        return search(keyword);
    }

    /**
     * 删除索引
     */
    @Transactional
    public void deleteFromES(Long dbId) {
        try {
            Iterable<QaHistoryES> results = esRepository.findAll();
            List<QaHistoryES> esList = (results instanceof List) ? (List<QaHistoryES>) results 
                : new ArrayList<>();
            esList.stream()
                    .filter(es -> es.getDbId().equals(dbId))
                    .findFirst()
                    .ifPresent(es -> {
                        esRepository.delete(es);
                        log.debug("从 ES 删除记录：{}", dbId);
                    });
        } catch (Exception e) {
            log.error("从 ES 删除失败", e);
        }
    }

    /**
     * 重建索引
     */
    @Transactional
    public void rebuildIndex(List<QaHistory> allHistories) {
        try {
            // 删除旧索引
            elasticsearchOperations.indexOps(QaHistoryES.class).delete();
            // 创建新索引
            elasticsearchOperations.indexOps(QaHistoryES.class).create();
            // 批量同步
            batchSyncToES(allHistories);
            log.info("ES 索引重建完成");
        } catch (Exception e) {
            log.error("ES 索引重建失败", e);
        }
    }
}
