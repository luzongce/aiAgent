# 前端功能使用说明

## 🚀 启动步骤

### 1. 启动后端
```bash
cd D:\java\project\aiAgent\aiAgent
mvn spring-boot:run
```

确保：
- MySQL 已启动并创建了 `aiagent` 数据库
- Redis 已启动（可选，用于缓存）

### 2. 启动前端
```bash
cd D:\java\project\aiAgent\aiAgent\frontend
npm install  # 首次运行需要
npm run dev
```

访问：http://localhost:3000

---

## ✨ 已实现的前端功能

### 1. **智能对话** ✅
- ✅ 发送 Java 相关问题
- ✅ Markdown 渲染（代码高亮、表格、列表等）
- ✅ 加载动画显示
- ✅ 自动滚动到最新消息
- ✅ Shift+Enter 换行，Enter 发送

### 2. **会话管理** ✅
- ✅ 每个对话有独立的 Session ID
- ✅ 自动保存当前会话到 localStorage
- ✅ 新建对话按钮（清空当前聊天）
- ✅ 会话 ID 显示在输入框下方

### 3. **历史记录侧边栏** ✅
- ✅ 点击"📜 历史记录"按钮展开/收起
- ✅ 显示最近 20 条问答记录
- ✅ 点击历史记录可加载完整会话
- ✅ 刷新按钮手动刷新历史
- ✅ 空状态提示

### 4. **统计信息** ✅
- ✅ 总提问数统计
- ✅ 成功率计算（成功/总数）
- ✅ 实时数据更新

### 5. **用户体验优化** ✅
- ✅ 响应式设计
- ✅ 流畅的动画效果
- ✅ 历史记录悬停效果
- ✅ 活动会话高亮显示
- ✅ 时间格式化（刚刚、5 分钟前、1 小时前等）

---

## 🎯 API 接口调用说明

### 主要接口

#### 1. 提问接口
```javascript
POST /api/java-agent/ask
Headers: { "X-Session-ID": "会话 ID" } // 可选
Body: { "question": "你的问题" }

Response: {
  "answer": "AI 回答内容",
  "sessionId": "新生成的会话 ID"
}
```

#### 2. 获取最近历史
```javascript
GET /api/history/recent?limit=20

Response: Array[{
  "id": 1,
  "sessionId": "xxx",
  "question": "问题",
  "answer": "回答",
  "isSuccess": true,
  "createdAt": "2026-03-30T10:00:00"
}]
```

#### 3. 获取会话详情
```javascript
GET /api/history/session/{sessionId}

Response: Array[问答记录]
```

#### 4. 获取统计数据
```javascript
GET /api/history/statistics

Response: {
  "total": 100,
  "success": 95,
  "failure": 5,
  "successRate": 0.95,
  "modelUsage": {
    "spark": 80,
    "openai": 20
  }
}
```

#### 5. 删除会话
```javascript
DELETE /api/history/session/{sessionId}
```

#### 6. 清理旧数据
```javascript
POST /api/history/cleanup
```

#### 7. 清空缓存
```javascript
POST /api/history/cache/clear
```

---

## 🔧 配置说明

### 后端配置 (application.yml)
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/aiagent?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: your_password  # 修改为你的密码
  
  data:
    redis:
      host: localhost
      port: 6379
```

### 前端代理配置 (vite.config.js)
```javascript
proxy: {
  '/api': {
    target: 'http://localhost:8080',  // 后端地址
    changeOrigin: true
  }
}
```

---

## 📊 数据库表结构

### qa_history 表
```sql
CREATE TABLE qa_history (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  session_id VARCHAR(255) NOT NULL,      -- 会话 ID
  question TEXT NOT NULL,                 -- 问题
  answer TEXT,                            -- 回答
  ai_model VARCHAR(50),                   -- 使用的 AI 模型
  processing_time_ms BIGINT,              -- 处理耗时
  is_success BIT DEFAULT 1,               -- 是否成功
  error_message TEXT,                     -- 错误信息
  created_at DATETIME NOT NULL,           -- 创建时间
  ip_address VARCHAR(50)                  -- IP 地址
);
```

---

## 🎨 UI 特性

1. **渐变色主题** - 紫色渐变 (#667eea → #764ba2)
2. **圆角设计** - 所有元素使用圆角
3. **阴影效果** - 轻微的阴影增加层次感
4. **流畅动画** - 0.3s 过渡动画
5. **响应式布局** - 适配不同屏幕尺寸

---

## ⚡ 性能优化

1. **Redis 缓存** - 常见问题答案缓存 24 小时
2. **本地存储** - Session ID 保存到 localStorage
3. **按需加载** - 历史记录仅在需要时加载
4. **防抖处理** - 文本框高度自动调整

---

## 🐛 常见问题

### Q: 历史记录不显示？
A: 检查后端是否正常启动，数据库连接是否正确

### Q: 发送消息后没有回答？
A: 查看浏览器控制台网络请求，确认 API 调用是否成功

### Q: 样式错乱？
A: 清除浏览器缓存，重新加载页面

### Q: Session ID 为空？
A: 首次访问会生成新的 Session ID，发送消息后会自动保存

---

## 📝 使用示例

1. **开始新对话**
   - 打开页面 → 自动创建新会话
   - 输入问题："如何创建单例模式？"
   - 按 Enter 发送

2. **查看历史**
   - 点击右上角"📜 历史记录"
   - 浏览最近的问答记录
   - 点击任意记录查看详情

3. **切换会话**
   - 在历史记录中选择不同的会话
   - 或点击"➕ 新建对话"开始新会话

4. **查看统计**
   - 展开历史记录侧边栏
   - 底部显示总提问数和成功率

---

## 🚀 下一步扩展建议

1. WebSocket 流式输出（打字机效果）
2. 代码一键复制功能
3. 代码对比 Diff 视图
4. 文件上传分析
5. 深色模式切换
6. 导出聊天记录
