<template>
  <div class="chat-container">
    <!-- 头部 -->
    <header class="chat-header">
      <div class="header-content">
        <h1 class="header-title">🤖 Java AI Agent</h1>
        <p class="header-subtitle">你的 Java 编程助手</p>
        <div class="header-actions">
          <!-- 模型选择器 -->
          <div class="model-selector">
            <select v-model="currentModel" @change="switchModel" class="model-select">
              <option value="spark">✨ 讯飞星火</option>
              <option value="openai">🌐 OpenAI</option>
              <option value="deepseek">💡 DeepSeek</option>
              <option value="zhipu">🧠 智谱 AI</option>
            </select>
          </div>
          
          <!-- 监控仪表盘入口 -->
          <button @click="goToMonitor" class="monitor-link-btn">
            📊 监控仪表盘
          </button>
          
          <!-- 缓存管理入口 -->
          <button @click="goToCacheManagement" class="cache-link-btn">
            ⚡ 缓存管理
          </button>
          
          <!-- 审计日志入口 -->
          <button @click="goToAuditLog" class="audit-link-btn">
            📊 审计日志
          </button>
          
          <!-- 用户信息区域 -->
          <div v-if="isLoggedIn" class="user-info">
            <span class="username">👤 {{ username }}</span>
            <button @click="showLogoutModal = true" class="logout-btn">退出</button>
          </div>
          <!-- 登录/注册按钮 -->
          <div v-else class="auth-buttons">
            <button @click="showLoginModal = true" class="login-btn">登录</button>
            <button @click="showRegisterModal = true" class="register-btn">注册</button>
          </div>
          
          <button @click="showHistory = !showHistory" class="history-btn" :class="{ active: showHistory }">
            📜 历史记录
          </button>
          <button @click="createNewSession" class="new-chat-btn">
            ➕ 新建对话
          </button>
        </div>
      </div>
    </header>

    <div class="main-content" :class="{ 'with-sidebar': showHistory }">
      <!-- 聊天消息区域 -->
    <div class="messages-container" ref="messagesContainer">
      <div v-if="messages.length === 0" class="welcome-message">
        <div class="welcome-icon">💡</div>
        <h2>你好！我是 Java AI 助手</h2>
        <p>我可以帮你：</p>
        <ul class="welcome-features">
          <li>解答 Java 编程问题</li>
          <li>提供代码示例和最佳实践</li>
          <li>调试和排查错误</li>
          <li>代码优化建议</li>
        </ul>
        <p class="welcome-tip">试试问我："如何创建一个 Java 单例模式？"</p>
      </div>

      <div v-else class="messages-list">
        <div
          v-for="(message, index) in messages"
          :key="index"
          :class="['message', message.role]"
        >
          <div class="message-avatar">
            <span v-if="message.role === 'user'">👤</span>
            <span v-else>🤖</span>
          </div>
          <div class="message-content">
            <div class="message-text" v-html="renderMarkdown(message.content)"></div>
            <!-- 复制按钮（仅 AI 回答显示） -->
            <button 
              v-if="message.role === 'assistant' && !message.loading" 
              @click="copyMessage(message.content)" 
              class="copy-btn"
              :title="'复制内容'"
            >
              📋 复制
            </button>
            <!-- 复制按钮（用户问题也显示） -->
            <button 
              v-if="message.role === 'user'" 
              @click="copyMessage(message.content)" 
              class="copy-btn user-copy-btn"
              :title="'复制问题'"
            >
              📋 复制
            </button>
            <div v-if="message.loading" class="loading-indicator">
              <span></span>
              <span></span>
              <span></span>
            </div>
          </div>
        </div>
      </div>
    </div>

      <!-- 历史记录侧边栏 -->
      <div v-if="showHistory" class="history-sidebar">
        <div class="history-header">
          <h3>💬 最近记录</h3>
          <button @click="loadRecentHistory" class="refresh-btn">🔄</button>
        </div>
        
        <div class="history-list">
          <div 
            v-for="item in recentHistory" 
            :key="item.id"
            :class="['history-item', { active: currentSessionId === item.sessionId }]"
            @click="loadSession(item.sessionId)"
          >
            <div class="history-question">{{ item.question }}</div>
            <div class="history-meta">
              <span class="history-time">{{ formatTime(item.createdAt) }}</span>
              <span v-if="item.isSuccess" class="status-success">✅</span>
              <span v-else class="status-error">❌</span>
            </div>
          </div>
          
          <div v-if="recentHistory.length === 0" class="empty-history">
            暂无历史记录
          </div>
        </div>

        <div class="history-stats" v-if="statistics.total > 0">
          <div class="stat-item">
            <div class="stat-value">{{ statistics.total }}</div>
            <div class="stat-label">总提问数</div>
          </div>
          <div class="stat-item">
            <div class="stat-value">{{ (statistics.successRate * 100).toFixed(1) }}%</div>
            <div class="stat-label">成功率</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 输入区域 -->
    <div class="input-container">
      <!-- 未登录提示 -->
      <div v-if="!isLoggedIn" class="login-reminder">
        ⚠️ 请先登录以使用 AI 问答功能
      </div>
      
      <div class="input-wrapper">
        <textarea
          v-model="inputMessage"
          @keydown.enter.exact.prevent="sendMessage"
          placeholder="输入你的 Java 问题... (Shift+Enter 换行)"
          :disabled="isLoading || !isLoggedIn"
          rows="1"
          ref="textarea"
          @input="autoResize"
        ></textarea>
        <button
          @click="sendMessage"
          :disabled="!inputMessage.trim() || isLoading"
          :class="['send-btn', { disabled: !inputMessage.trim() || isLoading }]"
        >
          <span v-if="!isLoading">发送</span>
          <span v-else>
            <svg class="loading-spinner" viewBox="0 0 24 24">
              <circle class="spinner-circle" cx="12" cy="12" r="10" fill="none" stroke-width="3"></circle>
            </svg>
          </span>
        </button>
      </div>
      <div class="input-footer">
        <p class="input-tip">AI 生成的代码仅供参考，请仔细甄别</p>
        <p v-if="currentSessionId" class="session-info">会话 ID: {{ currentSessionId.substring(0, 8) }}...</p>
      </div>
    </div>
  </div>
  
  <!-- 登录弹窗 -->
  <div v-if="showLoginModal" class="modal-overlay" @click="showLoginModal = false">
    <div class="modal-content" @click.stop>
      <h2>🔐 用户登录</h2>
      <form @submit.prevent="handleLogin">
        <div class="form-group">
          <label>用户名</label>
          <input 
            v-model="loginForm.username" 
            type="text" 
            placeholder="请输入用户名"
            required
            :disabled="authLoading"
          />
        </div>
        <div class="form-group">
          <label>密码</label>
          <input 
            v-model="loginForm.password" 
            type="password" 
            placeholder="请输入密码"
            required
            :disabled="authLoading"
          />
        </div>
        <div v-if="authError" class="error-message">{{ authError }}</div>
        <div class="form-actions">
          <button type="button" @click="showLoginModal = false" class="cancel-btn" :disabled="authLoading">
            取消
          </button>
          <button type="submit" class="submit-btn" :disabled="authLoading">
            {{ authLoading ? '登录中...' : '登录' }}
          </button>
        </div>
      </form>
      <div class="modal-footer">
        还没有账号？<a href="#" @click.prevent="showLoginModal = false; showRegisterModal = true">立即注册</a>
      </div>
    </div>
  </div>
  
  <!-- 注册弹窗 -->
  <div v-if="showRegisterModal" class="modal-overlay" @click="showRegisterModal = false">
    <div class="modal-content" @click.stop>
      <h2>📝 用户注册</h2>
      <form @submit.prevent="handleRegister">
        <div class="form-group">
          <label>用户名</label>
          <input 
            v-model="registerForm.username" 
            type="text" 
            placeholder="请输入用户名（至少 3 位）"
            required
            minlength="3"
            :disabled="authLoading"
          />
        </div>
        <div class="form-group">
          <label>邮箱（可选）</label>
          <input 
            v-model="registerForm.email" 
            type="email" 
            placeholder="请输入邮箱"
            :disabled="authLoading"
          />
        </div>
        <div class="form-group">
          <label>密码</label>
          <input 
            v-model="registerForm.password" 
            type="password" 
            placeholder="请输入密码（至少 6 位）"
            required
            minlength="6"
            :disabled="authLoading"
          />
        </div>
        <div v-if="authError" class="error-message">{{ authError }}</div>
        <div class="form-actions">
          <button type="button" @click="showRegisterModal = false" class="cancel-btn" :disabled="authLoading">
            取消
          </button>
          <button type="submit" class="submit-btn" :disabled="authLoading">
            {{ authLoading ? '注册中...' : '注册' }}
          </button>
        </div>
      </form>
      <div class="modal-footer">
        已有账号？<a href="#" @click.prevent="showRegisterModal = false; showLoginModal = true">立即登录</a>
      </div>
    </div>
  </div>
  
  <!-- 登出确认弹窗 -->
  <div v-if="showLogoutModal" class="modal-overlay" @click="showLogoutModal = false">
    <div class="modal-content modal-small" @click.stop>
      <h2>⚠️ 确认退出</h2>
      <p>确定要退出登录吗？</p>
      <div class="form-actions">
        <button type="button" @click="showLogoutModal = false" class="cancel-btn">
          取消
        </button>
        <button type="button" @click="handleLogout" class="logout-confirm-btn">
          确定退出
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted, computed } from 'vue'
import axios from 'axios'
import { marked } from 'marked'
import { useRouter } from 'vue-router'

const router = useRouter()
const goToAuditLog = () => {
  router.push('/audit')
}
const goToCacheManagement = () => {
  router.push('/cache')
}
const goToMonitor = () => {
  router.push('/monitor')
}

const messages = ref([])
const inputMessage = ref('')
const isLoading = ref(false)
const messagesContainer = ref(null)
const textarea = ref(null)
const showHistory = ref(false)
const currentSessionId = ref(null)
const recentHistory = ref([])
const statistics = ref({})
const loadingMessage = ref(null)

// 认证相关状态
const isLoggedIn = ref(false)
const username = ref('')
const authToken = ref('')
const showLoginModal = ref(false)
const showRegisterModal = ref(false)
const showLogoutModal = ref(false)
const loginForm = ref({ username: '', password: '' })
const registerForm = ref({ username: '', password: '', email: '' })
const authError = ref('')
const authLoading = ref(false)

// 模型相关状态
const currentModel = ref('spark')

// 自动调整文本框高度
const autoResize = () => {
  const el = textarea.value
  if (el) {
    el.style.height = 'auto'
    el.style.height = Math.min(el.scrollHeight, 200) + 'px'
  }
}

// 渲染 Markdown
const renderMarkdown = (text) => {
  return marked(text, {
    breaks: true,
    gfm: true
  })
}

// 复制消息内容
const copyMessage = async (content) => {
  try {
    // 移除 Markdown 标记，提取纯文本
    const tempDiv = document.createElement('div')
    tempDiv.innerHTML = renderMarkdown(content)
    const plainText = tempDiv.textContent || tempDiv.innerText || content
    
    await navigator.clipboard.writeText(plainText)
    
    // 显示复制成功提示
    const toast = document.createElement('div')
    toast.className = 'copy-toast'
    toast.textContent = '✅ 已复制到剪贴板'
    document.body.appendChild(toast)
    
    setTimeout(() => {
      toast.remove()
    }, 2000)
  } catch (err) {
    console.error('复制失败:', err)
    alert('复制失败，请手动选择内容复制')
  }
}

// 发送消息
const sendMessage = async () => {
  if (!inputMessage.value.trim() || isLoading.value) return

  const question = inputMessage.value.trim()
  
  // 添加用户消息
  messages.value.push({
    role: 'user',
    content: question
  })

  // 清空输入框
  inputMessage.value = ''
  if (textarea.value) {
    textarea.value.style.height = 'auto'
  }

  // 创建一个新的消息对象用于 AI 回答
  const newMessage = {
    role: 'assistant',
    content: '',
    loading: true
  }
  
  // 添加消息到数组
  messages.value.push(newMessage)
  const loadingIndex = messages.value.length - 1

  isLoading.value = true
  await scrollToBottom()

  try {
    const headers = {}
    if (currentSessionId.value) {
      headers['X-Session-ID'] = currentSessionId.value
    }
    // 添加认证 Token
    if (authToken.value) {
      headers['Authorization'] = authToken.value
    }
    
    // 使用流式响应
    const response = await fetch(`/api/java-agent/stream?question=${encodeURIComponent(question)}`, {
      method: 'GET',
      headers,
      signal: AbortSignal.timeout(300000) // 5 分钟超时
    })
    
    if (!response.ok) {
      if (response.status === 401) {
        throw new Error('未授权，请先登录')
      }
      if (response.status === 429) {
        throw new Error('请求过于频繁，请稍后再试')
      }
      throw new Error(`HTTP error! status: ${response.status}`)
    }
    
    if (!response.body) {
      throw new Error('响应体为空')
    }
    
    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let fullContent = '' // 累积完整内容
    let chunkCount = 0 // 计数接收到的数据块
    let currentEvent = null // 当前事件类型
    
    while (true) {
      const { done, value } = await reader.read()
      if (done) {
        break
      }
      
      const chunk = decoder.decode(value, { stream: true })
      buffer += chunk
      
      // 解析 SSE 格式
      const lines = buffer.split('\n')
      buffer = lines.pop() || '' // 保留不完整的一行
      
      for (const line of lines) {
        const trimmedLine = line.trim()
        
        // 处理 event 行
        if (trimmedLine.startsWith('event:')) {
          currentEvent = trimmedLine.substring(6).trim()
          continue
        }
        
        // 处理 data 行
        if (trimmedLine.startsWith('data:')) {
          const data = trimmedLine.substring(5)
          
          // 特殊处理 [DONE] 标记
          if (data === '[DONE]') {
            currentEvent = null
            continue
          }
          
          try {
            const parsed = JSON.parse(data)
            
            // 处理 ping 响应
            if (parsed === 'connected') {
              continue
            }
            
            // 处理会话 ID
            if (parsed.sessionId) {
              currentSessionId.value = parsed.sessionId
              localStorage.setItem('currentSessionId', currentSessionId.value)
            }
            
            // 处理消息内容（检查多种可能的字段名）
            const content = parsed.content || parsed.text || parsed.message || parsed.data
            if (content) {
              fullContent += content
              chunkCount++
              // 直接修改并使用 nextTick 确保更新
              const msg = messages.value[loadingIndex]
              msg.content = fullContent
              messages.value.splice(loadingIndex, 1, msg)
              await scrollToBottom()
            }
            
            // 处理错误
            if (parsed.error) {
              throw new Error(parsed.error)
            }
          } catch (e) {
            // 如果不是 JSON 格式，直接显示原始数据
            fullContent += data
            chunkCount++
            const msg = messages.value[loadingIndex]
            msg.content = fullContent
            messages.value.splice(loadingIndex, 1, msg)
          }
          
          // 重置事件类型
          currentEvent = null
        }
      }
    }
    
    // 移除 loading 状态
    messages.value[loadingIndex].loading = false
    
    // 刷新历史记录
    loadRecentHistory()
    loadStatistics()
  } catch (error) {
    messages.value[loadingIndex] = {
      role: 'assistant',
      content: `❌ 请求失败：${error.message}`,
      loading: false
    }
    
    // 如果是 401 错误，清除登录状态
    if (error.message.includes('未授权')) {
      handleLogout()
    }
  } finally {
    isLoading.value = false
    await scrollToBottom()
  }
}

// 创建新会话
const createNewSession = () => {
  currentSessionId.value = null
  messages.value = []
  localStorage.removeItem('currentSessionId')
}

// 加载最近历史记录
const loadRecentHistory = async () => {
  try {
    const response = await axios.get('/api/history/recent?limit=20')
    recentHistory.value = response.data
  } catch (error) {
    console.error('加载历史记录失败:', error)
    // 如果后端未启动，显示友好提示
    if (error.code === 'ERR_NETWORK') {
      console.warn('后端服务未启动，请检查服务器')
    }
  }
}

// 加载会话详情
const loadSession = async (sessionId) => {
  try {
    const response = await axios.get(`/api/history/session/${sessionId}`)
    const historyList = response.data
    
    if (historyList.length > 0) {
      currentSessionId.value = sessionId
      messages.value = []
      
      // 交替显示用户问题和 AI 回答
      historyList.forEach(h => {
        messages.value.push({
          role: 'user',
          content: h.question
        })
        if (h.answer) {
          messages.value.push({
            role: 'assistant',
            content: h.answer,
            loading: false
          })
        }
      })
      
      showHistory.value = false
      await scrollToBottom()
    }
  } catch (error) {
    console.error('加载会话失败:', error)
    alert('加载会话失败：' + error.message)
  }
}

// 加载统计信息
const loadStatistics = async () => {
  try {
    const response = await axios.get('/api/history/statistics')
    statistics.value = response.data
  } catch (error) {
    console.error('加载统计失败:', error)
  }
}

// 格式化时间
const formatTime = (dateTimeStr) => {
  const date = new Date(dateTimeStr)
  const now = new Date()
  const diff = now - date
  
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  
  return date.toLocaleDateString('zh-CN', {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// 滚动到底部
const scrollToBottom = async () => {
  await nextTick()
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

// ==================== 认证相关方法 ====================

// 登录
const handleLogin = async () => {
  authError.value = ''
  authLoading.value = true
  
  try {
    const response = await axios.post('/api/auth/login', loginForm.value)
    authToken.value = response.data.token
    username.value = response.data.username
    isLoggedIn.value = true
    
    // 保存到 localStorage
    localStorage.setItem('auth_token', authToken.value)
    localStorage.setItem('username', username.value)
    
    // 关闭弹窗
    showLoginModal.value = false
    loginForm.value = { username: '', password: '' }
    
    alert('登录成功！')
  } catch (error) {
    authError.value = error.response?.data?.error || '登录失败，请检查用户名和密码'
  } finally {
    authLoading.value = false
  }
}

// 注册
const handleRegister = async () => {
  authError.value = ''
  authLoading.value = true
  
  try {
    // 简单验证
    if (registerForm.value.password.length < 6) {
      throw new Error('密码至少需要 6 位')
    }
    
    await axios.post('/api/auth/register', registerForm.value)
    
    // 注册成功后自动登录
    const loginResponse = await axios.post('/api/auth/login', {
      username: registerForm.value.username,
      password: registerForm.value.password
    })
    
    authToken.value = loginResponse.data.token
    username.value = loginResponse.data.username
    isLoggedIn.value = true
    
    // 保存
    localStorage.setItem('auth_token', authToken.value)
    localStorage.setItem('username', username.value)
    
    // 关闭弹窗
    showRegisterModal.value = false
    registerForm.value = { username: '', password: '', email: '' }
    
    alert('注册并登录成功！')
  } catch (error) {
    authError.value = error.response?.data?.error || error.message || '注册失败'
  } finally {
    authLoading.value = false
  }
}

// 登出
const handleLogout = () => {
  authToken.value = ''
  username.value = ''
  isLoggedIn.value = false
  
  // 清除本地存储
  localStorage.removeItem('auth_token')
  localStorage.removeItem('username')
  
  showLogoutModal.value = false
  
  alert('已退出登录')
}

// 检查登录状态
const checkAuthStatus = () => {
  const savedToken = localStorage.getItem('auth_token')
  const savedUsername = localStorage.getItem('username')
  
  if (savedToken && savedUsername) {
    authToken.value = savedToken
    username.value = savedUsername
    isLoggedIn.value = true
  }
}

// 切换模型
const switchModel = async () => {
  try {
    await axios.post('/api/model/switch', { model: currentModel.value })
    console.log('模型已切换:', currentModel.value)
    // 保存用户偏好
    localStorage.setItem('preferred_model', currentModel.value)
  } catch (error) {
    console.error('切换模型失败:', error)
    alert('切换模型失败：' + error.message)
  }
}

// 加载当前模型
const loadCurrentModel = async () => {
  try {
    const response = await axios.get('/api/model/current')
    currentModel.value = response.data.currentModel
  } catch (error) {
    console.error('加载模型信息失败:', error)
  }
}

// 初始化：恢复上次的会话 ID
onMounted(() => {
  const savedSessionId = localStorage.getItem('currentSessionId')
  if (savedSessionId) {
    currentSessionId.value = savedSessionId
  }
  
  // 检查登录状态
  checkAuthStatus()
  
  // 加载当前模型
  loadCurrentModel()
  
  // 加载历史记录和统计
  loadRecentHistory()
  loadStatistics()
})
</script>

<style scoped>
.chat-container {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #fff;
}

/* 头部样式 */
.chat-header {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 20px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
}

.main-content {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.main-content.with-sidebar {
  margin-right: 300px;
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}

.model-selector {
  margin-right: 12px;
}

.model-select {
  padding: 8px 16px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
  background: rgba(255, 255, 255, 0.2);
  color: white;
  outline: none;
  appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='12' height='12' viewBox='0 0 12 12'%3E%3Cpath fill='white' d='M6 9L1 4h10z'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 12px center;
  padding-right: 32px;
}

.model-select:hover {
  background-color: rgba(255, 255, 255, 0.3);
}

.model-select:focus {
  background-color: rgba(255, 255, 255, 0.3);
  box-shadow: 0 0 0 2px rgba(255, 255, 255, 0.3);
}

.model-select option {
  background: #667eea;
  color: white;
}

.cache-link-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
  background: rgba(255, 255, 255, 0.2);
  color: white;
  margin-right: 12px;
}

.cache-link-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: translateY(-2px);
}

.monitor-link-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
  background: rgba(255, 255, 255, 0.2);
  color: white;
  margin-right: 12px;
}

.monitor-link-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: translateY(-2px);
}

.audit-link-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
  background: rgba(255, 255, 255, 0.2);
  color: white;
}

.audit-link-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: translateY(-2px);
}

.history-btn, .new-chat-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
  background: rgba(255, 255, 255, 0.2);
  color: white;
}

.history-btn:hover, .new-chat-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: translateY(-2px);
}

.history-btn.active {
  background: rgba(255, 255, 255, 0.4);
}

.header-title {
  font-size: 24px;
  font-weight: 600;
  margin-bottom: 4px;
}

.header-subtitle {
  font-size: 14px;
  opacity: 0.9;
}

/* 消息区域 */
.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: #f8f9fa;
}

/* 历史记录侧边栏 */
.history-sidebar {
  position: fixed;
  right: 0;
  top: 73px;
  width: 300px;
  height: calc(100vh - 73px);
  background: white;
  border-left: 1px solid #e0e0e0;
  display: flex;
  flex-direction: column;
  box-shadow: -2px 0 8px rgba(0, 0, 0, 0.05);
}

.history-header {
  padding: 16px;
  border-bottom: 1px solid #e0e0e0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.history-header h3 {
  margin: 0;
  font-size: 16px;
  color: #333;
}

.refresh-btn {
  background: none;
  border: none;
  font-size: 20px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
  transition: all 0.3s;
}

.refresh-btn:hover {
  background: #f0f2f5;
  transform: rotate(90deg);
}

.history-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.history-item {
  padding: 12px;
  margin-bottom: 8px;
  background: #f8f9fa;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  border-left: 3px solid transparent;
}

.history-item:hover {
  background: #e9ecef;
  transform: translateX(-4px);
  border-left-color: #667eea;
}

.history-item.active {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-left-color: #fff;
}

.history-question {
  font-size: 14px;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.history-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
}

.history-time {
  opacity: 0.7;
}

.status-success, .status-error {
  font-size: 14px;
}

.empty-history {
  text-align: center;
  padding: 40px 20px;
  color: #999;
  font-size: 14px;
}

.history-stats {
  padding: 16px;
  border-top: 1px solid #e0e0e0;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  background: #f8f9fa;
}

.stat-item {
  text-align: center;
}

.stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #667eea;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 12px;
  color: #666;
}

.welcome-message {
  max-width: 800px;
  margin: 60px auto;
  text-align: center;
  padding: 40px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
}

.welcome-icon {
  font-size: 64px;
  margin-bottom: 20px;
}

.welcome-message h2 {
  color: #333;
  font-size: 28px;
  margin-bottom: 16px;
}

.welcome-message p {
  color: #666;
  font-size: 16px;
  margin-bottom: 12px;
}

.welcome-features {
  list-style: none;
  padding: 0;
  margin: 20px 0;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 12px;
}

.welcome-features li {
  background: #f0f2f5;
  padding: 12px 16px;
  border-radius: 8px;
  color: #555;
  font-size: 14px;
}

.welcome-tip {
  margin-top: 24px;
  color: #999;
  font-size: 14px;
  font-style: italic;
}

/* 消息列表 */
.messages-list {
  max-width: 900px;
  margin: 0 auto;
}

.message {
  display: flex;
  gap: 16px;
  margin-bottom: 24px;
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.message.user {
  flex-direction: row-reverse;
}

.message-avatar {
  font-size: 32px;
  flex-shrink: 0;
}

.message-content {
  max-width: 80%;
  background: white;
  padding: 16px 20px;
  border-radius: 12px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
  word-wrap: break-word;
  overflow-wrap: break-word;
  position: relative;
}

.message.user .message-content {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

/* 复制按钮 */
.copy-btn {
  position: absolute;
  top: 8px;
  right: 8px;
  padding: 6px 12px;
  background: rgba(102, 126, 234, 0.1);
  border: none;
  border-radius: 6px;
  color: #667eea;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.3s;
  opacity: 0;
  transform: translateY(-4px);
}

.message-content:hover .copy-btn {
  opacity: 1;
  transform: translateY(0);
}

.copy-btn:hover {
  background: rgba(102, 126, 234, 0.2);
  transform: translateY(0) scale(1.05);
}

.copy-btn:active {
  transform: translateY(0) scale(0.98);
}

.message.user .message-content .copy-btn {
  background: rgba(255, 255, 255, 0.2);
  color: white;
}

.message.user .message-content .copy-btn:hover {
  background: rgba(255, 255, 255, 0.3);
}

/* 用户问题的复制按钮 */
.user-copy-btn {
  top: auto;
  bottom: 8px;
}

.message-text {
  line-height: 1.6;
  font-size: 15px;
  white-space: pre-wrap;
  word-wrap: break-word;
  overflow-wrap: break-word;
  max-width: 100%;
}

.message-text :deep(p) {
  margin-bottom: 12px;
}

.message-text :deep(p:last-child) {
  margin-bottom: 0;
}

.message-text :deep(pre) {
  background: #282c34;
  color: #abb2bf;
  padding: 16px;
  border-radius: 6px;
  overflow-x: auto;
  margin: 12px 0;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.5;
  white-space: pre;
  word-wrap: normal;
  max-width: 100%;
}

.message-text :deep(code) {
  background: rgba(0, 0, 0, 0.05);
  padding: 2px 6px;
  border-radius: 4px;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 13px;
}

.message.user .message-text :deep(code) {
  background: rgba(255, 255, 255, 0.2);
}

.message-text :deep(pre code) {
  background: transparent;
  padding: 0;
}

.message-text :deep(h3) {
  font-size: 18px;
  margin: 16px 0 12px;
  color: #333;
}

.message.user .message-text :deep(h3) {
  color: white;
}

/* 加载动画 */
.loading-indicator {
  display: flex;
  gap: 4px;
  margin-top: 8px;
}

.loading-indicator span {
  width: 8px;
  height: 8px;
  background: #667eea;
  border-radius: 50%;
  animation: bounce 1.4s infinite ease-in-out both;
}

.loading-indicator span:nth-child(1) {
  animation-delay: -0.32s;
}

.loading-indicator span:nth-child(2) {
  animation-delay: -0.16s;
}

@keyframes bounce {
  0%, 80%, 100% {
    transform: scale(0);
  }
  40% {
    transform: scale(1);
  }
}

/* 输入区域 */
.input-container {
  background: white;
  padding: 20px;
  border-top: 1px solid #e0e0e0;
}

.input-footer {
  max-width: 900px;
  margin: 8px auto 0;
  text-align: center;
}

.session-info {
  color: #999;
  font-size: 11px;
  margin-top: 4px;
}

.input-wrapper {
  max-width: 900px;
  margin: 0 auto;
  display: flex;
  gap: 12px;
  align-items: flex-end;
}

textarea {
  flex: 1;
  padding: 12px 16px;
  border: 1px solid #ddd;
  border-radius: 12px;
  resize: none;
  font-size: 15px;
  font-family: inherit;
  line-height: 1.5;
  transition: all 0.3s;
  max-height: 200px;
}

textarea:focus {
  outline: none;
  border-color: #667eea;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.1);
}

.send-btn {
  padding: 12px 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 12px;
  font-size: 15px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s;
  min-width: 80px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.send-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.send-btn:active:not(:disabled) {
  transform: translateY(0);
}

.send-btn.disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.loading-spinner {
  width: 20px;
  height: 20px;
  animation: spin 1s linear infinite;
}

.spinner-circle {
  stroke: white;
  stroke-dasharray: 60;
  stroke-dashoffset: 40;
}

@keyframes spin {
  100% {
    transform: rotate(360deg);
  }
}

.input-tip {
  color: #999;
  font-size: 12px;
}

/* 滚动条美化 */
.messages-container::-webkit-scrollbar {
  width: 8px;
}

.messages-container::-webkit-scrollbar-track {
  background: #f1f1f1;
}

.messages-container::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 4px;
}

.messages-container::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}

/* ==================== 认证相关样式 ==================== */

/* 头部用户信息区域 */
.user-info, .auth-buttons {
  display: flex;
  gap: 12px;
  align-items: center;
}

.username {
  color: white;
  font-size: 14px;
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.2);
  border-radius: 8px;
}

.logout-btn, .login-btn, .register-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
  background: rgba(255, 255, 255, 0.2);
  color: white;
}

.logout-btn:hover, .login-btn:hover, .register-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: translateY(-2px);
}

/* 未登录提示 */
.login-reminder {
  background: linear-gradient(135deg, #ff6b6b 0%, #ee5a6f 100%);
  color: white;
  text-align: center;
  padding: 12px;
  font-size: 14px;
  font-weight: 500;
  animation: slideDown 0.3s ease;
}

@keyframes slideDown {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 模态框 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 1000;
  animation: fadeIn 0.3s ease;
}

.modal-content {
  background: white;
  border-radius: 16px;
  padding: 32px;
  width: 90%;
  max-width: 420px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
  animation: slideUp 0.3s ease;
}

.modal-content.modal-small {
  max-width: 360px;
}

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.modal-content h2 {
  margin: 0 0 24px 0;
  font-size: 24px;
  color: #333;
  text-align: center;
}

.form-group {
  margin-bottom: 20px;
}

.form-group label {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
  color: #555;
  font-weight: 500;
}

.form-group input {
  width: 100%;
  padding: 12px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  font-size: 14px;
  transition: all 0.3s;
  box-sizing: border-box;
}

.form-group input:focus {
  outline: none;
  border-color: #667eea;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.1);
}

.form-group input:disabled {
  background: #f5f5f5;
  cursor: not-allowed;
}

.error-message {
  background: #fff2f2;
  color: #d32f2f;
  padding: 12px;
  border-radius: 8px;
  font-size: 14px;
  margin-bottom: 20px;
  border-left: 4px solid #d32f2f;
}

.form-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}

.cancel-btn, .submit-btn, .logout-confirm-btn {
  padding: 12px 24px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s;
}

.cancel-btn {
  background: #f0f0f0;
  color: #666;
}

.cancel-btn:hover:not(:disabled) {
  background: #e0e0e0;
}

.submit-btn, .logout-confirm-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.submit-btn:hover:not(:disabled), .logout-confirm-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.submit-btn:active:not(:disabled), .logout-confirm-btn:active {
  transform: translateY(0);
}

.submit-btn:disabled, .cancel-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.modal-footer {
  margin-top: 24px;
  text-align: center;
  font-size: 14px;
  color: #666;
}

.modal-footer a {
  color: #667eea;
  text-decoration: none;
  font-weight: 500;
}

.modal-footer a:hover {
  text-decoration: underline;
}

/* 复制成功提示 */
.copy-toast {
  position: fixed;
  top: 80px;
  left: 50%;
  transform: translateX(-50%);
  background: rgba(40, 44, 52, 0.95);
  color: white;
  padding: 12px 24px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
  z-index: 10000;
  animation: slideDown 0.3s ease;
}

@keyframes slideDown {
  from {
    opacity: 0;
    transform: translateX(-50%) translateY(-20px);
  }
  to {
    opacity: 1;
    transform: translateX(-50%) translateY(0);
  }
}
</style>
