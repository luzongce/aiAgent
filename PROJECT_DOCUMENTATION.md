# Java AI Agent 项目文档

## 项目简介

Java AI Agent 是一个基于 Spring Boot 3.2.0 的 AI 编程助手项目，集成了多个大语言模型（星火、OpenAI、DeepSeek、智谱），提供智能问答、代码生成、代码优化等功能。

## 技术架构

### 核心技术栈

- **后端框架**: Spring Boot 3.2.0
- **JDK 版本**: Java 21
- **数据库**: MySQL 8.0+
- **缓存**: Redis
- **搜索引擎**: Elasticsearch 8.11.1
- **ORM**: Spring Data JPA
- **多数据源**: Dynamic-Datasource 4.3.1

### 主要依赖

```xml
<!-- Spring Boot Web -->
spring-boot-starter-web

<!-- 数据库 -->
spring-boot-starter-data-jpa
mysql-connector-j

<!-- 缓存 -->
spring-boot-starter-cache
spring-boot-starter-data-redis

<!-- 搜索引擎 -->
spring-boot-starter-data-elasticsearch
elasticsearch-java (8.11.1)

<!-- 多数据源 -->
dynamic-datasource-spring-boot3-starter

<!-- AI 模型调用 -->
OkHttp 4.12.0
Jackson

<!-- 其他工具 -->
Lombok
JWT (jjwt)
Guava
Spring Security Crypto
```

## 项目结构

```
aiAgent/
├── src/main/java/lzc/agent/
│   ├── config/                 # 配置类
│   │   ├── ElasticsearchConfig.java    # ES 配置
│   │   ├── RedisConfig.java            # Redis 配置
│   │   ├── WebConfig.java              # Web 配置
│   │   └── WebSocketConfig.java        # WebSocket 配置
│   ├── controller/             # 控制器层
│   │   ├── AuthController.java         # 认证接口
│   │   ├── CacheController.java        # 缓存管理
│   │   ├── HistoryController.java      # 历史问答
│   │   ├── JavaAIAgentController.java  # AI 对话接口
│   │   ├── MetricsController.java      # 监控指标
│   │   ├── ModelController.java        # 模型管理
│   │   └── SearchController.java       # ES 搜索接口
│   ├── service/                # 服务层
│   │   ├── ESService.java              # ES 搜索服务
│   │   ├── CacheService.java           # 缓存服务
│   │   ├── JavaAIAgentService.java     # AI 核心服务
│   │   ├── MetricsService.java         # 指标统计
│   │   ├── QaHistoryService.java       # 问答历史服务
│   │   └── UserService.java            # 用户服务
│   ├── repository/             # 数据访问层
│   │   ├── AuditLogRepository.java
│   │   ├── QaHistoryESRepository.java  # ES 仓库
│   │   ├── QaHistoryRepository.java    # MySQL 仓库
│   │   └── UserRepository.java
│   ├── entity/                 # 实体类
│   │   ├── AuditLog.java
│   │   ├── QaHistory.java              # 问答历史实体
│   │   ├── QaHistoryES.java            # ES 文档实体
│   │   └── User.java
│   ├── dto/                    # 数据传输对象
│   ├── enums/                  # 枚举类
│   ├── util/                   # 工具类
│   │   └── JwtUtil.java
│   └── JavaAiAgentApplication.java     # 启动类
├── src/main/resources/
│   ├── db/
│   │   ├── init.sql                    # 初始化 SQL
│   │   ├── upgrade_v2.sql
│   │   ├── upgrade_v3.sql              # Token 统计升级
│   │   └── upgrade_v4.sql              # 索引优化
│   ├── application.yml                 # 配置文件
│   └── logback-spring.xml              # 日志配置
├── frontend/                   # Vue 前端项目
└── pom.xml
```

## 核心功能

### 1. AI 对话功能

**支持的模型**:
- 星火大模型 (默认)
- OpenAI GPT
- DeepSeek
- 智谱 GLM

**特性**:
- ✅ 流式输出 (SSE)
- ✅ Token 使用统计
- ✅ 会话管理
- ✅ 历史记录持久化

**接口**:
```
POST /api/ai/chat          # 普通对话
POST /api/ai/chat/stream   # 流式对话
```

### 2. 问答历史管理

**功能**:
- ✅ 会话级别的消息管理
- ✅ Token 使用统计
- ✅ 成功率统计
- ✅ 响应时间监控

**数据库表**: `qa_history`

**字段**:
- `id`: 主键
- `session_id`: 会话 ID
- `question`: 问题
- `answer`: 回答
- `ai_model`: AI 模型
- `token_count`: Token 数量
- `is_success`: 是否成功
- `processing_time_ms`: 处理时间
- `created_at`: 创建时间

### 3. Elasticsearch 全文搜索

**功能**:
- ✅ 实时同步问答记录到 ES
- ✅ 全文搜索（问题 + 答案）
- ✅ 按会话搜索
- ✅ 按模型和时间范围搜索

**索引**: `qa_history`

**分词器**: standard (标准分词器)

**接口**:
```
GET /api/search/fulltext?keyword=xxx           # 全文搜索
GET /api/search/session/{sessionId}            # 按会话搜索
GET /api/search/model/{model}?startTime=xxx&endTime=xxx  # 按模型搜索
POST /api/search/rebuild                       # 重建索引
```

### 4. 读写分离

**实现方式**: Dynamic-Datasource

**配置**:
```yaml
spring:
  datasource:
    dynamic:
      primary: master    # 主库（写）
      slave: slave       # 从库（读）
```

**使用示例**:
```java
@DS("slave")  // 读从库
public List<QaHistory> getSessionHistory(String sessionId) {
    return qaHistoryRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
}

@Transactional
public QaHistory saveHistory(QaHistory history) {
    // 写主库
    return qaHistoryRepository.save(history);
}
```

### 5. 缓存管理

**缓存类型**: Redis

**缓存内容**:
- AI 回答缓存
- 用户会话缓存
- 监控指标缓存

**接口**:
```
GET /api/cache/stats         # 缓存统计
DELETE /api/cache/clear      # 清空缓存
```

### 6. 用户认证

**认证方式**: JWT Token

**流程**:
1. 用户登录获取 Token
2. 后续请求携带 Token (Header: Authorization)
3. 服务端验证 Token 有效性

**接口**:
```
POST /api/auth/login         # 登录
POST /api/auth/register      # 注册
```

### 7. 监控指标

**监控内容**:
- ✅ API 调用次数
- ✅ Token 使用统计
- ✅ 响应时间统计
- ✅ 成功率统计
- ✅ 数据库连接池
- ✅ Redis 连接状态

**接口**:
```
GET /actuator/metrics        # Prometheus 指标
GET /api/metrics/statistics  # 业务统计
```

## 数据库设计

### 主要表结构

#### 1. qa_history (问答历史表)

```sql
CREATE TABLE qa_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id VARCHAR(64) NOT NULL,
    question TEXT NOT NULL,
    answer TEXT NOT NULL,
    ai_model VARCHAR(32) NOT NULL,
    token_count INT DEFAULT 0,
    is_success BOOLEAN DEFAULT TRUE,
    processing_time_ms BIGINT,
    ip_address VARCHAR(45),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_session_id (session_id),
    INDEX idx_created_at (created_at),
    INDEX idx_ai_model (ai_model),
    INDEX idx_token_count (token_count),
    INDEX idx_session_created (session_id, created_at)
);
```

#### 2. user (用户表)

```sql
CREATE TABLE user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

#### 3. audit_log (审计日志表)

```sql
CREATE TABLE audit_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT,
    operation VARCHAR(100),
    uri VARCHAR(255),
    method VARCHAR(10),
    ip_address VARCHAR(45),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

## 配置文件说明

### application.yml 关键配置

```yaml
# 数据库配置
spring:
  datasource:
    dynamic:
      primary: master
      datasource:
        master:
          url: jdbc:mysql://localhost:3306/aiagent
          username: root
          password: xxx
        slave:
          url: jdbc:mysql://localhost:3306/aiagent
          username: root
          password: xxx

  # Elasticsearch 配置
  elasticsearch:
    uris: http://localhost:9200

  # Redis 配置
  data:
    redis:
      host: localhost
      port: 6379

# AI 模型配置
ai:
  current-model: spark
  spark:
    api-secret: xxx
    base-url: https://spark-api-open.xf-yun.com/x2/
    model: spark-x
    max-tokens: 4096

# 服务器配置
server:
  port: 8080

# JWT 配置
jwt:
  secret: xxx
  expiration: 86400000
```

## 部署说明

### 环境要求

- JDK 21+
- MySQL 8.0+
- Redis 6.0+
- Elasticsearch 8.11.1
- Maven 3.6+

### 启动步骤

1. **启动数据库**
```bash
mysql -u root -p < src/main/resources/db/init.sql
mysql -u root -p < src/main/resources/db/upgrade_v4.sql
```

2. **启动 Redis**
```bash
redis-server
```

3. **启动 Elasticsearch**
```bash
cd elasticsearch-8.11.1
bin\elasticsearch.bat
```

4. **启动应用**
```bash
mvn clean install
mvn spring-boot:run
```

### Docker 部署

```bash
docker-compose up -d
```

## API 接口文档

### 认证接口

#### 登录
```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "123456"
}

Response:
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "expiresIn": 86400000
}
```

### AI 对话接口

#### 流式对话
```http
POST /api/ai/chat/stream
Content-Type: application/json
Authorization: Bearer {token}

{
  "prompt": "如何学习 Java？",
  "sessionId": "uuid-xxx"
}

Response: SSE 流式输出
data: {"content": "学", "finished": false}
data: {"content": "习", "finished": false}
data: {"content": "J", "finished": false}
...
data: {"content": "", "finished": true}
```

### 历史问答接口

#### 获取会话历史
```http
GET /api/history/session/{sessionId}
Authorization: Bearer {token}

Response:
[
  {
    "id": 1,
    "question": "如何学习 Java？",
    "answer": "...",
    "aiModel": "spark",
    "tokenCount": 120,
    "createdAt": "2024-04-01T10:00:00"
  }
]
```

### ES 搜索接口

#### 全文搜索
```http
GET /api/search/fulltext?keyword=Java&size=10
Authorization: Bearer {token}

Response:
{
  "success": true,
  "data": [...],
  "total": 5,
  "keyword": "Java"
}
```

## 性能优化

### 已实施的优化

1. **数据库索引优化**
   - 会话 ID 索引
   - 创建时间索引
   - 模型类型索引
   - 组合索引

2. **读写分离**
   - 主库写操作
   - 从库读操作
   - 减轻主库压力

3. **缓存策略**
   - Redis 缓存热点数据
   - 缓存过期时间 1 小时

4. **ES 全文搜索**
   - 实时同步数据
   - 支持全文检索
   - 减轻数据库压力

### 监控指标

- API 响应时间
- 数据库查询性能
- ES 搜索性能
- Redis 命中率
- Token 使用量

## 常见问题

### 1. ES 连接失败

**问题**: `Connection refused: getsockopt`

**解决**: 
- 检查 ES 是否启动
- 检查配置 `spring.elasticsearch.uris`
- 检查防火墙设置

### 2. Token 统计为 0

**问题**: 流式调用 token_count 始终为 0

**解决**: 
- 检查 AI API 返回的 usage 字段
- 确保解析了最后一个数据块
- 查看日志中的 Token 使用记录

### 3. 中文搜索效果差

**问题**: ES 搜索中文时分词不准确

**解决**: 
- 安装 IK 分词器插件
- 修改 analyzer 配置为 `ik_max_word` 和 `ik_smart`
- 重启 ES

## 开发规范

### 代码规范

- 使用 Lombok 简化代码
- 遵循阿里巴巴 Java 开发手册
- 使用 Google Java Format 格式化代码

### Git 规范

```
feat: 新功能
fix: 修复 bug
docs: 文档更新
style: 代码格式调整
refactor: 重构
test: 测试
chore: 构建/工具变动
```

### 数据库升级

- 使用 upgrade_vN.sql 脚本
- 禁止直接修改表结构
- 记录变更日志

## 后续规划

### 功能扩展

- [ ] 支持更多 AI 模型
- [ ] 代码智能补全
- [ ] 单元测试生成
- [ ] 代码审查功能
- [ ] 文档自动生成

### 性能优化

- [ ] ES IK 分词器集成
- [ ] Redis 集群支持
- [ ] 数据库连接池优化
- [ ] 接口限流降级
- [ ] 分布式锁

### 架构升级

- [ ] 微服务拆分
- [ ] 消息队列集成
- [ ] 分布式任务调度
- [ ] 容器化部署
- [ ] CI/CD 流水线

## 附录

### 相关文档

- [QUICKSTART.md](QUICKSTART.md) - 快速开始指南
- [ARCHITECTURE_UPGRADE.md](ARCHITECTURE_UPGRADE.md) - 架构升级方案
- [FRONTEND_AUTH.md](frontend/FRONTEND_AUTH.md) - 前端认证说明

### 联系方式

- 项目地址：`lzc.agent`
- 技术支持：查看项目源码

---

**文档版本**: v1.0  
**最后更新**: 2024-04-03  
**维护者**: Java AI Agent Team
