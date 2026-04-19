# 技术架构升级 - 快速启动指南

## 🚀 5 分钟快速开始

### 前置条件
- ✅ Java 21+
- ✅ MySQL 8.0+
- ✅ Maven 3.6+
- ✅ （可选）Redis 6.0+

### 步骤 1: 配置数据库

```bash
# 连接到 MySQL
mysql -u root -p

# 执行初始化脚本
source src/main/resources/db/init.sql

# 验证表创建成功
USE aiagent;
SHOW TABLES;
# 应该看到：users, audit_log, qa_history
```

### 步骤 2: 配置应用

编辑 `src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/aiagent?useUnicode=true&characterEncoding=UTF-8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
    username: root
    password: YOUR_MYSQL_PASSWORD  # ⚠️ 修改为你的密码
  
  data:
    redis:
      host: localhost
      port: 6379
      # password: YOUR_REDIS_PASSWORD  # 如果有密码请设置
```

### 步骤 3: 启动应用

```bash
cd D:\java\project\aiAgent\aiAgent
mvn clean spring-boot:run
```

看到以下输出表示启动成功：

```
========================================
   Java AI Agent 启动成功！
   访问地址：http://localhost:8080
========================================
```

### 步骤 4: 注册第一个用户

打开新终端，执行：

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "admin123",
    "email": "admin@example.com"
  }'
```

响应：
```json
{
  "message": "注册成功",
  "userId": 1,
  "username": "admin"
}
```

### 步骤 5: 登录获取 Token

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "admin123"
  }'
```

响应：
```json
{
  "message": "登录成功",
  "token": "abc123xyz...",
  "username": "admin"
}
```

**复制返回的 token，后续请求需要使用！**

### 步骤 6: 体验 AI 问答

```bash
# ⚠️ 将 YOUR_TOKEN 替换为实际 token
TOKEN="YOUR_TOKEN_HERE"

curl -X POST http://localhost:8080/api/java-agent/ask \
  -H "Authorization: $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "question": "Java 中如何创建单例模式？"
  }'
```

### 步骤 7: 查看审计日志

```bash
# 连接 MySQL
mysql -u root -p

# 查询审计日志
USE aiagent;
SELECT id, user_id, action, method, url, status, created_at 
FROM audit_log 
ORDER BY created_at DESC 
LIMIT 10;
```

## 📋 验证清单

完成上述步骤后，检查以下内容：

- [ ] 数据库表创建成功（users, audit_log, qa_history）
- [ ] 应用启动无报错
- [ ] 能够成功注册用户
- [ ] 能够成功登录并获取 token
- [ ] 携带 token 可以正常提问
- [ ] 未携带 token 的请求返回 401
- [ ] 审计日志表中有记录

## 🔧 常见问题

### Q1: 注册时提示"用户名已存在"
A: 更换一个唯一用户名，或者删除测试数据：
```sql
DELETE FROM users WHERE username = 'testuser';
```

### Q2: 登录后 token 无效
A: Token 有效期 24 小时，如果失效请重新登录。

### Q3: 请求返回 429
A: 触发限流了，等待 1 秒后再试。生产环境可调整限流阈值。

### Q4: 数据库连接失败
A: 检查 MySQL 是否启动，密码是否正确。

### Q5: 审计日志没有记录
A: 检查日志级别配置，确保 DEBUG 级别开启。

## 🎯 下一步

### 基础功能
- [ ] 实现完整的登录/注册页面（前端）
- [ ] 在聊天界面集成认证
- [ ] 添加 Token 自动刷新机制

### 进阶功能
- [ ] WebSocket 实时推送
- [ ] JWT Token 支持
- [ ] 角色权限管理
- [ ] OAuth2 第三方登录

### 监控运维
- [ ] Prometheus + Grafana 监控
- [ ] 链路追踪集成
- [ ] 告警通知机制

## 📖 更多文档

- [ARCHITECTURE_UPGRADE.md](./ARCHITECTURE_UPGRADE.md) - 完整架构升级说明
- [src/test/java/lzc/agent/example/ArchitectureUpgradeExamples.java](./src/test/java/lzc/agent/example/ArchitectureUpgradeExamples.java) - 使用示例代码
- [src/main/resources/db/upgrade_v2.sql](./src/main/resources/db/upgrade_v2.sql) - 数据库升级脚本

## 💡 最佳实践

### 1. 密码安全
```java
// 生产环境建议使用更强的密码策略
// 最小长度：8 位
// 包含大小写字母、数字、特殊字符
String strongPassword = "MyP@ssw0rd123";
```

### 2. Token 管理
```javascript
// 前端应安全存储 token
localStorage.setItem('auth_token', token);

// 定期刷新 token（建议每 23 小时）
setInterval(() => {
  refreshToken();
}, 23 * 60 * 60 * 1000);
```

### 3. 错误处理
```java
try {
    apiCall();
} catch (HttpClientErrorException.Unauthorized e) {
    // Token 失效，清除并跳转登录
    auth.clearToken();
    redirectToLogin();
} catch (HttpClientErrorException.TooManyRequests e) {
    // 限流，显示友好提示
    showMessage("请求过于频繁，请稍后再试");
}
```

### 4. 性能优化
```yaml
# 生产环境配置建议
logging:
  level:
    lzc.agent: INFO  # 关闭 DEBUG 日志
    
spring:
  jpa:
    show-sql: false  # 关闭 SQL 日志
```

## 🎉 恭喜！

您已经成功完成了技术架构升级的核心功能部署！

现在您拥有了：
- ✅ 完整的用户认证系统
- ✅ API 限流保护机制
- ✅ 全量审计日志记录
- ✅ WebSocket 基础设施
- ✅ 定时任务支持

祝您使用愉快！🚀
