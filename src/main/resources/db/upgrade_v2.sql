-- 技术架构升级说明
-- ===================

-- 1. 用户认证系统
--    - 新增 users 表用于存储用户信息
--    - 密码使用 BCrypt 加密存储
--    - Token 验证通过 AuthInterceptor 实现
--    - 支持注册、登录、登出功能

-- 2. API 限流保护
--    - 使用 Guava RateLimiter 实现令牌桶算法
--    - 默认每秒 2 个请求
--    - 按用户 ID 或 IP 地址进行限流
--    - 返回 HTTP 429 状态码

-- 3. 日志审计功能
--    - 新增 audit_log 表记录所有 API 调用
--    - 自动记录请求参数、响应结果、处理时间
--    - 支持定时清理（每天凌晨 2 点清理 30 天前数据）
--    - 可通过 AuditLogService 查询审计日志

-- 4. WebSocket 配置
--    - 已配置 WebSocketConfig 支持 STOMP 协议
--    - 端点：/ws (支持 SockJS 降级)
--    - 订阅路径：/topic, /queue
--    - 应用前缀：/app

-- 5. 定时任务支持
--    - 主启动类添加 @EnableScheduling 注解
--    - 审计日志清理任务已配置

-- 使用说明
-- ========

-- 1. 运行此脚本创建必要的数据库表
-- 2. 重启应用，JPA 会自动创建表结构
-- 3. 调用 /api/auth/register 注册第一个用户
-- 4. 调用 /api/auth/login 获取 Token
-- 5. 后续请求在 Authorization Header 中携带 Token

-- API 接口示例
-- ============

-- 注册:
-- POST /api/auth/register
-- {
--   "username": "admin",
--   "password": "admin123",
--   "email": "admin@example.com"
-- }

-- 登录:
-- POST /api/auth/login
-- {
--   "username": "admin",
--   "password": "admin123"
-- }
-- Response: { "token": "xxx", "username": "admin" }

-- 提问（需要认证）:
-- POST /api/java-agent/ask
-- Headers: { "Authorization": "your-token" }
-- {
--   "question": "如何创建单例模式？"
-- }

-- 限流说明
-- ========
-- 未认证请求：按 IP 限流，每秒 2 个请求
-- 已认证请求：按用户 ID 限流，每秒 2 个请求
-- 超过限制返回：{ "error": "请求过于频繁，请稍后再试", "code": 429 }

-- 审计日志查询
-- ============
-- SELECT * FROM audit_log ORDER BY created_at DESC LIMIT 100;
-- SELECT * FROM audit_log WHERE user_id = '1' AND action = 'ASK_QUESTION';
-- SELECT * FROM audit_log WHERE status = 'FAILURE';
