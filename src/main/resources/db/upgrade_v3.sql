-- 添加 token_count 字段到问答历史表
-- 用于统计每次调用的 Token 使用量

ALTER TABLE `qa_history` 
ADD COLUMN `token_count` INT DEFAULT 0 COMMENT 'Token 使用量' AFTER `ip_address`;

-- 为现有记录设置默认值（0）- 使用主键范围更新避免安全模式限制
UPDATE `qa_history` SET `token_count` = 0 WHERE `id` >= 0;

-- 创建索引以优化查询
CREATE INDEX idx_token_count ON `qa_history` (`token_count`);

-- 说明
-- =====
-- 1. 此脚本在 v3 版本中添加，用于支持 Token 使用量的精确统计
-- 2. 应用重启后会自动记录每次 AI 调用的 token_count
-- 3. 可通过 /api/metrics/ai-usage 接口查看真实的 Token 使用统计
-- 4. 统计数据基于数据库历史记录，永久保存
