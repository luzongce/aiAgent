<template>
  <div class="audit-container">
    <!-- 头部 -->
    <header class="audit-header">
      <h1>📊 审计日志</h1>
      <p>查看系统操作记录和 API 调用日志</p>
      <button @click="goBack" class="back-btn">← 返回聊天</button>
    </header>

    <!-- 筛选区域 -->
    <div class="filter-section">
      <div class="filter-row">
        <div class="filter-item">
          <label>用户 ID</label>
          <input v-model="filters.userId" type="text" placeholder="输入用户 ID" />
        </div>
        <div class="filter-item">
          <label>操作类型</label>
          <select v-model="filters.action">
            <option value="">全部</option>
            <option value="LOGIN">登录</option>
            <option value="REGISTER">注册</option>
            <option value="LOGOUT">登出</option>
            <option value="ASK_QUESTION">提问</option>
            <option value="STREAM_QUESTION">流式提问</option>
            <option value="HISTORY_OPERATION">历史操作</option>
          </select>
        </div>
        <div class="filter-item">
          <label>状态</label>
          <select v-model="filters.status">
            <option value="">全部</option>
            <option value="SUCCESS">成功</option>
            <option value="FAILURE">失败</option>
          </select>
        </div>
        <div class="filter-item">
          <label>时间范围</label>
          <select v-model="filters.timeRange">
            <option value="all">全部</option>
            <option value="today">今天</option>
            <option value="week">最近 7 天</option>
            <option value="month">最近 30 天</option>
          </select>
        </div>
        <div class="filter-actions">
          <button @click="loadAuditLogs" class="search-btn">🔍 查询</button>
          <button @click="resetFilters" class="reset-btn">🔄 重置</button>
        </div>
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="stats-grid" v-if="statistics.total > 0">
      <div class="stat-card">
        <div class="stat-icon total">📈</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.total }}</div>
          <div class="stat-label">总记录数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon success">✅</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.success }}</div>
          <div class="stat-label">成功</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon failure">❌</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.failure }}</div>
          <div class="stat-label">失败</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon avg">⏱️</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.avgTime }}ms</div>
          <div class="stat-label">平均耗时</div>
        </div>
      </div>
    </div>

    <!-- 表格区域 -->
    <div class="table-container">
      <table class="audit-table">
        <thead>
          <tr>
            <th>ID</th>
            <th>用户 ID</th>
            <th>操作</th>
            <th>方法</th>
            <th>URL</th>
            <th>IP 地址</th>
            <th>状态码</th>
            <th>状态</th>
            <th>耗时 (ms)</th>
            <th>时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="log in auditLogs" :key="log.id" :class="['log-row', log.status.toLowerCase()]">
            <td>{{ log.id }}</td>
            <td>{{ log.userId }}</td>
            <td><span class="action-badge">{{ log.action }}</span></td>
            <td>
              <span :class="['method-badge', log.method.toLowerCase()]">
                {{ log.method }}
              </span>
            </td>
            <td class="url-cell" :title="log.url">{{ truncate(log.url, 40) }}</td>
            <td>{{ log.ipAddress || '-' }}</td>
            <td>
              <span :class="['status-code', getStatusColor(log.statusCode)]">
                {{ log.statusCode }}
              </span>
            </td>
            <td>
              <span :class="['status-badge', log.status.toLowerCase()]">
                {{ log.status === 'SUCCESS' ? '✅ 成功' : '❌ 失败' }}
              </span>
            </td>
            <td>{{ log.processingTimeMs || '-' }}</td>
            <td>{{ formatTime(log.createdAt) }}</td>
            <td>
              <button @click="viewDetail(log)" class="detail-btn">👁️ 详情</button>
            </td>
          </tr>
          <tr v-if="auditLogs.length === 0">
            <td colspan="11" class="empty-state">暂无审计记录</td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 分页 -->
    <div class="pagination" v-if="totalPages > 1">
      <button @click="changePage(page - 1)" :disabled="page <= 1" class="page-btn">上一页</button>
      <span class="page-info">第 {{ page }} / {{ totalPages }} 页</span>
      <button @click="changePage(page + 1)" :disabled="page >= totalPages" class="page-btn">下一页</button>
    </div>

    <!-- 详情弹窗 -->
    <div v-if="showDetailModal" class="modal-overlay" @click="closeDetail">
      <div class="modal-content modal-large" @click.stop>
        <h2>📋 审计日志详情</h2>
        <div class="detail-grid">
          <div class="detail-item">
            <label>ID</label>
            <div>{{ selectedLog.id }}</div>
          </div>
          <div class="detail-item">
            <label>用户 ID</label>
            <div>{{ selectedLog.userId }}</div>
          </div>
          <div class="detail-item">
            <label>操作</label>
            <div>{{ selectedLog.action }}</div>
          </div>
          <div class="detail-item">
            <label>请求方法</label>
            <div :class="['method-badge', selectedLog.method.toLowerCase()]">
              {{ selectedLog.method }}
            </div>
          </div>
          <div class="detail-item full-width">
            <label>请求 URL</label>
            <div class="url-full">{{ selectedLog.url }}</div>
          </div>
          <div class="detail-item">
            <label>IP 地址</label>
            <div>{{ selectedLog.ipAddress || '-' }}</div>
          </div>
          <div class="detail-item">
            <label>User-Agent</label>
            <div class="user-agent">{{ selectedLog.userAgent || '-' }}</div>
          </div>
          <div class="detail-item">
            <label>状态码</label>
            <div :class="['status-code', getStatusColor(selectedLog.statusCode)]">
              {{ selectedLog.statusCode }}
            </div>
          </div>
          <div class="detail-item">
            <label>状态</label>
            <div :class="['status-badge', selectedLog.status.toLowerCase()]">
              {{ selectedLog.status === 'SUCCESS' ? '✅ 成功' : '❌ 失败' }}
            </div>
          </div>
          <div class="detail-item">
            <label>处理耗时</label>
            <div>{{ selectedLog.processingTimeMs || '-' }} ms</div>
          </div>
          <div class="detail-item">
            <label>创建时间</label>
            <div>{{ formatTime(selectedLog.createdAt) }}</div>
          </div>
          <div class="detail-item full-width" v-if="selectedLog.requestBody">
            <label>请求体</label>
            <pre class="code-block">{{ formatJson(selectedLog.requestBody) }}</pre>
          </div>
          <div class="detail-item full-width" v-if="selectedLog.responseBody">
            <label>响应体</label>
            <pre class="code-block">{{ formatJson(selectedLog.responseBody) }}</pre>
          </div>
          <div class="detail-item full-width" v-if="selectedLog.errorMessage">
            <label>错误信息</label>
            <div class="error-text">{{ selectedLog.errorMessage }}</div>
          </div>
        </div>
        <div class="modal-footer">
          <button @click="closeDetail" class="close-btn">关闭</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import axios from 'axios'
import { useRouter } from 'vue-router'

const router = useRouter()

// 数据状态
const auditLogs = ref([])
const statistics = ref({ total: 0, success: 0, failure: 0, avgTime: 0 })
const page = ref(1)
const size = ref(20)
const totalPages = ref(1)
const loading = ref(false)

// 筛选条件
const filters = ref({
  userId: '',
  action: '',
  status: '',
  timeRange: 'all'
})

// 详情弹窗
const showDetailModal = ref(false)
const selectedLog = ref({})

// 返回聊天页面
const goBack = () => {
  router.push('/')
}

// 加载审计日志
const loadAuditLogs = async () => {
  loading.value = true
  try {
    const params = {
      page: page.value,
      size: size.value,
      ...filters.value
    }
    
    const response = await axios.get('/api/audit/logs', { params })
    auditLogs.value = response.data.content
    totalPages.value = response.data.totalPages
    statistics.value = response.data.statistics || { total: 0, success: 0, failure: 0, avgTime: 0 }
  } catch (error) {
    console.error('加载审计日志失败:', error)
    alert('加载失败：' + error.message)
  } finally {
    loading.value = false
  }
}

// 重置筛选
const resetFilters = () => {
  filters.value = {
    userId: '',
    action: '',
    status: '',
    timeRange: 'all'
  }
  page.value = 1
  loadAuditLogs()
}

// 切换页码
const changePage = (newPage) => {
  if (newPage < 1 || newPage > totalPages.value) return
  page.value = newPage
  loadAuditLogs()
}

// 查看详情
const viewDetail = (log) => {
  selectedLog.value = { ...log }
  showDetailModal.value = true
}

// 关闭详情
const closeDetail = () => {
  showDetailModal.value = false
  selectedLog.value = {}
}

// 截断字符串
const truncate = (str, length) => {
  if (!str) return ''
  if (str.length <= length) return str
  return str.substring(0, length) + '...'
}

// 格式化时间
const formatTime = (dateTimeStr) => {
  if (!dateTimeStr) return '-'
  const date = new Date(dateTimeStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  })
}

// 获取状态码颜色
const getStatusColor = (statusCode) => {
  if (!statusCode) return ''
  if (statusCode >= 200 && statusCode < 300) return 'success'
  if (statusCode >= 400 && statusCode < 500) return 'warning'
  if (statusCode >= 500) return 'error'
  return ''
}

// 格式化 JSON
const formatJson = (str) => {
  if (!str) return ''
  try {
    // 如果已经是 JSON 对象，直接返回
    if (typeof str === 'object') {
      return JSON.stringify(str, null, 2)
    }
    // 尝试解析字符串
    const obj = JSON.parse(str)
    return JSON.stringify(obj, null, 2)
  } catch (e) {
    return str
  }
}

// 初始化
onMounted(() => {
  loadAuditLogs()
})
</script>

<style scoped>
.audit-container {
  height: 100vh;
  overflow: auto;
  background: #f5f7fa;
  padding: 20px;
}

/* 头部 */
.audit-header {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 24px 32px;
  border-radius: 12px;
  margin-bottom: 24px;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.audit-header h1 {
  margin: 0 0 8px 0;
  font-size: 28px;
}

.audit-header p {
  margin: 0;
  opacity: 0.9;
  font-size: 14px;
}

.back-btn {
  padding: 10px 20px;
  background: rgba(255, 255, 255, 0.2);
  border: none;
  border-radius: 8px;
  color: white;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.back-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: translateY(-2px);
}

/* 筛选区域 */
.filter-section {
  background: white;
  padding: 24px;
  border-radius: 12px;
  margin-bottom: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.filter-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
  align-items: end;
}

.filter-item label {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
  color: #555;
  font-weight: 500;
}

.filter-item input,
.filter-item select {
  width: 100%;
  padding: 10px 12px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  font-size: 14px;
  transition: all 0.3s;
  box-sizing: border-box;
}

.filter-item input:focus,
.filter-item select:focus {
  outline: none;
  border-color: #667eea;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.1);
}

.filter-actions {
  display: flex;
  gap: 12px;
}

.search-btn,
.reset-btn {
  padding: 10px 24px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
  height: 42px;
}

.search-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.search-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.reset-btn {
  background: #f0f0f0;
  color: #666;
}

.reset-btn:hover {
  background: #e0e0e0;
}

/* 统计卡片 */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

.stat-card {
  background: white;
  padding: 24px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.stat-icon {
  font-size: 40px;
  width: 60px;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
}

.stat-icon.total { background: #e3f2fd; }
.stat-icon.success { background: #e8f5e9; }
.stat-icon.failure { background: #ffebee; }
.stat-icon.avg { background: #fff3e0; }

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 28px;
  font-weight: 600;
  color: #333;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  color: #666;
}

/* 表格 */
.table-container {
  background: white;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  margin-bottom: 24px;
}

.audit-table {
  width: 100%;
  border-collapse: collapse;
}

.audit-table thead {
  background: #f8f9fa;
}

.audit-table th {
  padding: 16px 12px;
  text-align: left;
  font-size: 14px;
  font-weight: 600;
  color: #555;
  border-bottom: 2px solid #e0e0e0;
}

.audit-table td {
  padding: 14px 12px;
  font-size: 14px;
  border-bottom: 1px solid #f0f0f0;
}

.log-row.success {
  background: #f1f8f4;
}

.log-row.failure {
  background: #fff5f5;
}

.action-badge,
.method-badge,
.status-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.action-badge {
  background: #e3f2fd;
  color: #1976d2;
}

.method-badge.get { background: #e8f5e9; color: #388e3c; }
.method-badge.post { background: #fff3e0; color: #f57c00; }
.method-badge.put { background: #e3f2fd; color: #1976d2; }
.method-badge.delete { background: #ffebee; color: #d32f2f; }

.status-badge.success {
  background: #e8f5e9;
  color: #388e3c;
}

.status-badge.failure {
  background: #ffebee;
  color: #d32f2f;
}

.status-code {
  font-weight: 600;
  padding: 4px 8px;
  border-radius: 4px;
}

.status-code.success { color: #388e3c; background: #e8f5e9; }
.status-code.warning { color: #f57c00; background: #fff3e0; }
.status-code.error { color: #d32f2f; background: #ffebee; }

.url-cell {
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.detail-btn {
  padding: 6px 12px;
  background: #667eea;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 13px;
  transition: all 0.3s;
}

.detail-btn:hover {
  background: #5568d3;
  transform: translateY(-2px);
}

.empty-state {
  text-align: center;
  padding: 60px 20px !important;
  color: #999;
  font-size: 16px;
}

/* 分页 */
.pagination {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 16px;
  padding: 20px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.page-btn {
  padding: 10px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.page-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.page-btn:not(:disabled):hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.page-info {
  font-size: 14px;
  color: #666;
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
  max-width: 600px;
  max-height: 80vh;
  overflow-y: auto;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.3);
  animation: slideUp 0.3s ease;
}

.modal-content.modal-large {
  max-width: 800px;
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
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.detail-item {
  margin-bottom: 12px;
}

.detail-item.full-width {
  grid-column: 1 / -1;
}

.detail-item label {
  display: block;
  font-size: 13px;
  color: #666;
  margin-bottom: 6px;
  font-weight: 500;
}

.detail-item div {
  font-size: 14px;
  color: #333;
}

.code-block {
  background: #f5f5f5;
  padding: 12px;
  border-radius: 8px;
  font-family: 'Courier New', monospace;
  font-size: 13px;
  overflow-x: auto;
  white-space: pre-wrap;
  word-wrap: break-word;
  max-height: 300px;
  overflow-y: auto;
}

.user-agent {
  font-size: 12px;
  color: #666;
  word-break: break-all;
}

.url-full {
  word-break: break-all;
  font-size: 14px;
}

.error-text {
  color: #d32f2f;
  background: #ffebee;
  padding: 12px;
  border-radius: 8px;
  border-left: 4px solid #d32f2f;
}

.modal-footer {
  margin-top: 24px;
  text-align: right;
}

.close-btn {
  padding: 10px 24px;
  background: #667eea;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.close-btn:hover {
  background: #5568d3;
  transform: translateY(-2px);
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}
</style>
