package lzc.agent.repository;

import lzc.agent.entity.QaHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 问答历史 Repository
 */
@Repository
public interface QaHistoryRepository extends JpaRepository<QaHistory, Long> {

    /**
     * 按会话 ID 查询历史记录
     */
    List<QaHistory> findBySessionIdOrderByCreatedAtAsc(String sessionId);

    /**
     * 分页查询所有历史记录
     */
    Page<QaHistory> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /**
     * 查询最近的记录
     */
    List<QaHistory> findTop10ByOrderByCreatedAtDesc();

    /**
     * 按时间段查询
     */
    @Query("SELECT q FROM QaHistory q WHERE q.createdAt BETWEEN :startTime AND :endTime ORDER BY q.createdAt DESC")
    List<QaHistory> findByTimeRange(@Param("startTime") LocalDateTime startTime, 
                                    @Param("endTime") LocalDateTime endTime);

    /**
     * 统计成功率
     */
    @Query("SELECT COUNT(q) FROM QaHistory q WHERE q.isSuccess = true AND q.createdAt BETWEEN :startTime AND :endTime")
    Long countSuccessByTimeRange(@Param("startTime") LocalDateTime startTime, 
                                 @Param("endTime") LocalDateTime endTime);

    /**
     * 统计总数量
     */
    @Query("SELECT COUNT(q) FROM QaHistory q WHERE q.createdAt BETWEEN :startTime AND :endTime")
    Long countByTimeRange(@Param("startTime") LocalDateTime startTime, 
                          @Param("endTime") LocalDateTime endTime);

    /**
     * 按模型统计
     */
    @Query("SELECT q.aiModel, COUNT(q) FROM QaHistory q WHERE q.createdAt BETWEEN :startTime AND :endTime GROUP BY q.aiModel")
    List<Object[]> countByModel(@Param("startTime") LocalDateTime startTime, 
                                @Param("endTime") LocalDateTime endTime);

    /**
     * 按模型统计 Token 使用总量
     */
    @Query("SELECT q.aiModel, COALESCE(SUM(q.tokenCount), 0) FROM QaHistory q WHERE q.createdAt BETWEEN :startTime AND :endTime GROUP BY q.aiModel")
    List<Object[]> sumTokenByModel(@Param("startTime") LocalDateTime startTime, 
                                   @Param("endTime") LocalDateTime endTime);

    /**
     * 统计所有 Token 使用总量
     */
    @Query("SELECT COALESCE(SUM(q.tokenCount), 0) FROM QaHistory q WHERE q.createdAt BETWEEN :startTime AND :endTime")
    Long sumAllTokens(@Param("startTime") LocalDateTime startTime, 
                      @Param("endTime") LocalDateTime endTime);

    /**
     * 删除指定会话的所有记录
     */
    void deleteBySessionId(String sessionId);

    /**
     * 删除指定时间之前的记录
     */
    void deleteByCreatedAtBefore(LocalDateTime dateTime);
}
