package lzc.agent.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import lzc.agent.entity.QaHistory;
import lzc.agent.repository.QaHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 问答历史服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QaHistoryService {

    private final QaHistoryRepository qaHistoryRepository;
    private final ESService esService;

    /**
     * 生成会话 ID
     */
    public String generateSessionId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 保存问答记录（同步到 ES）
     */
    @Transactional
    public QaHistory saveHistory(QaHistory history) {
        QaHistory saved = qaHistoryRepository.save(history);
        // 异步同步到 ES
        esService.syncToES(saved);
        return saved;
    }

    /**
     * 查询会话的所有历史记录（读从库）
     */
    @DS("slave")
    public List<QaHistory> getSessionHistory(String sessionId) {
        return qaHistoryRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
    }

    /**
     * 查询最近的问答记录（读从库）
     */
    @DS("slave")
    public List<QaHistory> getRecentHistories(int limit) {
        return qaHistoryRepository.findTop10ByOrderByCreatedAtDesc();
    }

    /**
     * 分页查询所有历史记录（读从库）
     */
    @DS("slave")
    public Page<QaHistory> getAllHistories(int page, int size) {
        return qaHistoryRepository.findAllByOrderByCreatedAtDesc(
            PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
    }

    /**
     * 查询统计信息（读从库）
     */
    @DS("slave")
    public Map<String, Object> getStatistics(LocalDateTime startTime, LocalDateTime endTime) {
        Map<String, Object> stats = new HashMap<>();
        
        Long total = qaHistoryRepository.countByTimeRange(startTime, endTime);
        Long success = qaHistoryRepository.countSuccessByTimeRange(startTime, endTime);
        List<Object[]> modelStats = qaHistoryRepository.countByModel(startTime, endTime);
        
        stats.put("total", total);
        stats.put("success", success);
        stats.put("failure", total - success);
        stats.put("successRate", total > 0 ? (double) success / total : 0.0);
        
        // 模型使用统计
        Map<String, Long> modelUsage = new HashMap<>();
        for (Object[] stat : modelStats) {
            modelUsage.put((String) stat[0], (Long) stat[1]);
        }
        stats.put("modelUsage", modelUsage);
        
        return stats;
    }

    /**
     * 删除会话
     */
    @Transactional
    public void deleteSession(String sessionId) {
        qaHistoryRepository.deleteBySessionId(sessionId);
    }

    /**
     * 清理旧数据（保留最近 30 天）
     */
    @Transactional
    public void cleanupOldData() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(30);
        qaHistoryRepository.deleteByCreatedAtBefore(threshold);
        log.info("已清理 30 天前的问答记录");
    }
}
