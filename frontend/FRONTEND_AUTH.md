# 前端认证功能集成说明

## ✅ 已完成的功能

### 1. **用户认证界面**
- ✅ 登录弹窗（支持用户名密码登录）
- ✅ 注册弹窗（支持用户名、邮箱、密码注册）
- ✅ 登出确认弹窗
- ✅ 用户信息显示区域

### 2. **认证流程**
- ✅ 自动检查本地存储的 Token
- ✅ 登录成功后保存 Token 到 localStorage
- ✅ 注册成功后自动登录
- ✅ 所有 API 请求自动携带 Authorization Header
- ✅ Token 失效时自动清除并提示

### 3. **UI/UX 优化**
- ✅ 未登录时显示友好提示
- ✅ 输入框禁用状态管理
- ✅ 加载状态显示（按钮文字变化）
- ✅ 错误信息红色提示
- ✅ 流畅的动画效果

### 4. **安全特性**
- ✅ 密码最少 6 位验证
- ✅ 用户名最少 3 位验证
- ✅ 邮箱格式验证
- ✅ 401 错误自动处理
- ✅ 429 限流错误提示

## 🎨 界面展示

### 头部导航栏
- **未登录状态**: 显示"登录"和"注册"按钮
- **已登录状态**: 显示用户名和"退出"按钮

### 输入区域
- **未登录**: 显示红色警告条"⚠️ 请先登录以使用 AI 问答功能"
- **已登录**: 正常显示输入框

### 模态框
1. **登录弹窗**: 🔐 用户登录
   - 用户名输入框
   - 密码输入框
   - 错误提示
   - 取消/登录按钮
   - 注册链接

2. **注册弹窗**: 📝 用户注册
   - 用户名输入框（最少 3 位）
   - 邮箱输入框（可选）
   - 密码输入框（最少 6 位）
   - 错误提示
   - 取消/注册按钮
   - 登录链接

3. **登出确认**: ⚠️ 确认退出
   - 确认文字
   - 取消/确定退出按钮

## 🚀 使用流程

### 1. 首次使用
```
打开页面 → 点击"注册" → 填写信息 → 注册成功 → 自动登录 → 开始提问
```

### 2. 日常使用
```
打开页面 → 自动登录（Token 有效）→ 直接提问
```

### 3. Token 过期
```
提问时收到 401 错误 → 自动清除 Token → 提示重新登录
```

## 📋 测试场景

### 场景 1: 注册新用户
1. 点击"注册"按钮
2. 输入用户名（至少 3 位）
3. 输入邮箱（可选）
4. 输入密码（至少 6 位）
5. 点击"注册"
6. ✅ 预期：注册成功并自动登录，显示用户名

### 场景 2: 登录
1. 点击"登录"按钮
2. 输入用户名
3. 输入密码
4. 点击"登录"
5. ✅ 预期：登录成功，显示用户名

### 场景 3: 提问（已登录）
1. 确保已登录
2. 输入问题
3. 点击"发送"
4. ✅ 预期：AI 正常回答

### 场景 4: 提问（未登录）
1. 退出登录
2. 看到红色警告条
3. 输入框被禁用
4. ✅ 预期：无法发送消息

### 场景 5: Token 失效
1. 手动删除 localStorage 中的 auth_token
2. 刷新页面
3. ✅ 预期：显示未登录状态

### 场景 6: 限流测试
1. 快速连续发送多个请求
2. ✅ 预期：收到"请求过于频繁"提示

## 🔧 技术实现

### 状态管理
```javascript
const isLoggedIn = ref(false)        // 是否已登录
const username = ref('')             // 用户名
const authToken = ref('')            // 认证 Token
const showLoginModal = ref(false)    // 显示登录弹窗
const showRegisterModal = ref(false) // 显示注册弹窗
const showLogoutModal = ref(false)   // 显示登出弹窗
```

### API 调用
```javascript
// 添加认证头
const headers = {}
if (authToken.value) {
  headers['Authorization'] = authToken.value
}

// 发送请求
const response = await fetch('/api/java-agent/stream?question=xxx', {
  method: 'GET',
  headers,
  signal: AbortSignal.timeout(300000)
})

// 处理 401 和 429 错误
if (!response.ok) {
  if (response.status === 401) {
    throw new Error('未授权，请先登录')
  }
  if (response.status === 429) {
    throw new Error('请求过于频繁，请稍后再试')
  }
}
```

### 本地存储
```javascript
// 保存
localStorage.setItem('auth_token', token)
localStorage.setItem('username', username)

// 读取
const savedToken = localStorage.getItem('auth_token')
const savedUsername = localStorage.getItem('username')

// 清除
localStorage.removeItem('auth_token')
localStorage.removeItem('username')
```

## ⚠️ 注意事项

### 1. Token 安全
- ⚠️ 当前 Token 存储在 localStorage（易受 XSS 攻击）
- 💡 生产环境建议使用 HttpOnly Cookie
- 💡 或使用 sessionStorage（标签页关闭即清除）

### 2. 密码强度
- ✅ 当前仅验证长度（最少 6 位）
- 💡 建议增加：大小写字母 + 数字 + 特殊字符

### 3. 用户体验
- ✅ 注册后自动登录
- ✅ Token 持久化（24 小时有效期）
- ✅ 友好的错误提示

### 4. 错误处理
- ✅ 网络错误：显示友好提示
- ✅ 401 错误：自动清除 Token
- ✅ 429 错误：提示稍后再试
- ✅ 表单验证：实时反馈

## 🎯 后续优化建议

### 短期优化
1. [ ] 记住我功能（延长 Token 有效期）
2. [ ] 忘记密码功能
3. [ ] 邮箱验证
4. [ ] 修改密码

### 中期优化
1. [ ] JWT Token 支持
2. [ ] Token 自动刷新机制
3. [ ] 多设备登录管理
4. [ ] 登录历史记录

### 长期优化
1. [ ] OAuth2 第三方登录（GitHub、微信等）
2. [ ] 双因素认证（2FA）
3. [ ] 账号注销功能
4. [ ] 隐私政策页面

## 📖 相关文档

- 后端接口文档：`/api/auth/*`
- 数据库表结构：`users` 表
- 审计日志：`audit_log` 表
- 限流配置：每秒 2 个请求

## ✨ 总结

前端认证功能已完整集成，包含：
- ✅ 完整的登录/注册/登出流程
- ✅ Token 管理和自动携带
- ✅ 错误处理和用户提示
- ✅ 美观的 UI 设计
- ✅ 流畅的用户体验

可以直接投入使用！🎉
