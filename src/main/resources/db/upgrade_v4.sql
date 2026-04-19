-- 添加索引优化查询性能
-- v4 版本：读写分离 + ES 搜索优化

-- 为会话 ID 添加索引（优化会话查询）
CREATE INDEX idx_session_id ON qa_history(session_id);

-- 为创建时间添加索引（优化时间范围查询）
CREATE INDEX idx_created_at ON qa_history(created_at);

-- 为模型名称添加索引（优化模型统计）
CREATE INDEX idx_ai_model ON qa_history(ai_model);

-- 为 Token 数量添加索引（优化 token 统计）
CREATE INDEX idx_token_count ON qa_history(token_count);

-- 为成功状态添加索引（优化成功率统计）
CREATE INDEX idx_is_success ON qa_history(is_success);

-- 创建组合索引（优化常用查询组合）
CREATE INDEX idx_session_created ON qa_history(session_id, created_at);
CREATE INDEX idx_model_created ON qa_history(ai_model, created_at);

-- 说明
-- =====
-- 1. 此脚本在 v4 版本中添加，用于优化数据库查询性能
-- 2. 配合读写分离配置，master 库负责写操作，slave 库负责读操作
-- 3. 配合 Elasticsearch 实现全文检索功能
-- 4. 索引会占用额外磁盘空间，但能显著提升查询速度
-- 5. 建议定期执行 ANALYZE TABLE 优化索引
