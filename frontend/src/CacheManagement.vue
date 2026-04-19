<template>
  <div class="cache-container">
    <!-- 头部 -->
    <header class="cache-header">
      <h1>⚡ 缓存管理</h1>
      <p>查看和管理系统缓存数据</p>
      <button @click="goBack" class="back-btn">← 返回聊天</button>
    </header>

    <!-- 统计卡片 -->
    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon total">📦</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.totalKeys }}</div>
          <div class="stat-label">缓存条目数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon hit">🎯</div>
        <div class="stat-content">
          <div class="stat-value">{{ hitRate }}%</div>
          <div class="stat-label">缓存命中率</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon time">⏰</div>
        <div class="stat-content">
          <div class="stat-value">24h</div>
          <div class="stat-label">默认过期时间</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon hot">🔥</div>
        <div class="stat-content">
          <div class="stat-value">72h</div>
          <div class="stat-label">热门问题过期时间</div>
        </div>
      </div>
    </div>

    <!-- 操作区域 -->
    <div class="action-section">
      <h2>🔧 缓存操作</h2>
      <div class="action-buttons">
        <button @click="refreshStats" class="action-btn refresh">
          🔄 刷新统计
        </button>
        <button @click="showClearConfirm = true" class="action-btn clear">
          🗑️ 清空缓存
        </button>
      </div>
    </div>

    <!-- 缓存信息 -->
    <div class="info-section">
      <h2>📊 缓存配置</h2>
      <div class="info-list">
        <div class="info-item">
          <label>缓存前缀</label>
          <div class="info-value">{{ statistics.prefix }}</div>
        </div>
        <div class="info-item">
          <label>缓存类型</label>
          <div class="info-value">Redis</div>
        </div>
        <div class="info-item">
          <label>Key 生成算法</label>
          <div class="info-value">SHA-256 哈希</div>
        </div>
        <div class="info-item">
          <label>缓存策略</label>
          <div class="info-value">常见问题自动缓存</div>
        </div>
      </div>
    </div>

    <!-- 缓存详情列表 -->
    <div class="details-section" v-if="cacheItems.length > 0">
      <h2>📦 缓存详情 ({{ cacheItems.length }} 条)</h2>
      <div class="cache-list">
        <div v-for="(item, index) in cacheItems" :key="index" class="cache-item">
          <div class="cache-item-header">
            <div class="cache-key">
              <span class="key-label">🔑 Key:</span>
              <span class="key-value">{{ item.key }}</span>
              <button @click="copyText(item.key)" class="copy-key-btn" title="复制 Key">📋</button>
            </div>
            <div class="cache-status" :class="{ expired: item.isExpired }">
              <span v-if="item.isExpired" class="expired-badge">❌ 已过期</span>
              <span v-else class="active-badge">✅ 有效</span>
            </div>
          </div>
          <div class="cache-item-body">
            <div class="cache-value">
              <label>📄 Value (前 200 字符):</label>
              <div class="value-content">{{ item.value }}</div>
              <div class="value-length">总长度：{{ item.valueLength }} 字符</div>
            </div>
            <div class="cache-ttl">
              <label>⏰ 过期时间:</label>
              <div class="ttl-content">
                <span class="ttl-text">{{ item.ttlFormatted }}</span>
                <span v-if="!item.isExpired" class="ttl-seconds">({{ item.ttlSeconds }} 秒)</span>
              </div>
              <div class="ttl-bar">
                <div class="ttl-progress" :style="{ width: getTTLPercentage(item.ttlSeconds) + '%' }"></div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 清空确认弹窗 -->
    <div v-if="showClearConfirm" class="modal-overlay" @click="showClearConfirm = false">
      <div class="modal-content" @click.stop>
        <h2>⚠️ 确认清空缓存</h2>
        <p>此操作将删除所有缓存的问题和答案，确定要继续吗？</p>
        <div class="modal-actions">
          <button @click="showClearConfirm = false" class="cancel-btn">取消</button>
          <button @click="clearCache" class="confirm-btn">确认清空</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'

const router = useRouter()

// 数据状态
const statistics = ref({ totalKeys: 0, prefix: '' })
const showClearConfirm = ref(false)
const cacheHits = ref(0)
const cacheMisses = ref(0)
const cacheItems = ref([])

// 计算缓存命中率
const hitRate = computed(() => {
  const total = cacheHits.value + cacheMisses.value
  if (total === 0) return 0
  return ((cacheHits.value / total) * 100).toFixed(1)
})

// 返回聊天页面
const goBack = () => {
  router.push('/')
}

// 加载缓存统计
const loadCacheStats = async () => {
  try {
    const response = await axios.get('/api/cache/stats')
    statistics.value = response.data
  } catch (error) {
    console.error('加载缓存统计失败:', error)
    alert('加载失败：' + error.message)
  }
}

// 加载缓存详情
const loadCacheDetails = async () => {
  try {
    const response = await axios.get('/api/cache/details')
    cacheItems.value = response.data.items || []
  } catch (error) {
    console.error('加载缓存详情失败:', error)
    alert('加载失败：' + error.message)
  }
}

// 刷新统计
const refreshStats = () => {
  loadCacheStats()
  loadCacheDetails()
}

// 清空缓存
const clearCache = async () => {
  try {
    await axios.post('/api/cache/clear')
    alert('✅ 缓存已清空')
    showClearConfirm.value = false
    loadCacheStats()
    loadCacheDetails()
  } catch (error) {
    console.error('清空缓存失败:', error)
    alert('清空失败：' + error.message)
  }
}

// 复制文本
const copyText = async (text) => {
  try {
    await navigator.clipboard.writeText(text)
    const toast = document.createElement('div')
    toast.className = 'copy-toast'
    toast.textContent = '✅ 已复制'
    document.body.appendChild(toast)
    setTimeout(() => toast.remove(), 2000)
  } catch (err) {
    alert('复制失败')
  }
}

// 计算 TTL 百分比
const getTTLPercentage = (ttlSeconds) => {
  if (!ttlSeconds || ttlSeconds <= 0) return 0
  const maxTTL = 72 * 3600 // 72 小时
  return Math.min(100, (ttlSeconds / maxTTL) * 100)
}

// 初始化
onMounted(() => {
  loadCacheStats()
  loadCacheDetails()
})
</script>

<style scoped>
.cache-container {
  min-height: 100vh;
  background: #f5f7fa;
  padding: 20px;
}

/* 头部 */
.cache-header {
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

.cache-header h1 {
  margin: 0 0 8px 0;
  font-size: 28px;
}

.cache-header p {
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
.stat-icon.hit { background: #e8f5e9; }
.stat-icon.time { background: #fff3e0; }
.stat-icon.hot { background: #ffebee; }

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

/* 操作区域 */
.action-section {
  background: white;
  padding: 24px;
  border-radius: 12px;
  margin-bottom: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.action-section h2 {
  margin: 0 0 16px 0;
  font-size: 20px;
  color: #333;
}

.action-buttons {
  display: flex;
  gap: 12px;
}

.action-btn {
  padding: 12px 24px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
}

.action-btn.refresh {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.action-btn.refresh:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.action-btn.clear {
  background: #f44336;
  color: white;
}

.action-btn.clear:hover {
  background: #d32f2f;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(244, 67, 54, 0.4);
}

/* 信息区域 */
.info-section {
  background: white;
  padding: 24px;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.info-section h2 {
  margin: 0 0 16px 0;
  font-size: 20px;
  color: #333;
}

.info-list {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 16px;
}

.info-item {
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
}

.info-item label {
  display: block;
  font-size: 13px;
  color: #666;
  margin-bottom: 8px;
  font-weight: 500;
}

.info-value {
  font-size: 16px;
  color: #333;
  font-weight: 600;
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
  max-width: 500px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.3);
  animation: slideUp 0.3s ease;
}

.modal-content h2 {
  margin: 0 0 16px 0;
  font-size: 24px;
  color: #333;
}

.modal-content p {
  margin: 0 0 24px 0;
  color: #666;
  font-size: 15px;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.cancel-btn, .confirm-btn {
  padding: 10px 24px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
}

.cancel-btn {
  background: #f0f0f0;
  color: #666;
}

.cancel-btn:hover {
  background: #e0e0e0;
}

.confirm-btn {
  background: #f44336;
  color: white;
}

.confirm-btn:hover {
  background: #d32f2f;
}

/* 缓存详情列表 */
.details-section {
  background: white;
  padding: 24px;
  border-radius: 12px;
  margin-top: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  overflow: auto;
}

.details-section h2 {
  margin: 0 0 20px 0;
  font-size: 20px;
  color: #333;
}

.cache-list {
  display: block;
  max-height: 150px;
  overflow-y: scroll;
}

.cache-list::-webkit-scrollbar {
  width: 12px;
  height: 12px;
}

.cache-list::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 6px;
}

.cache-list::-webkit-scrollbar-thumb {
  background: #667eea;
  border-radius: 6px;
  border: 2px solid #f1f1f1;
}

.cache-list::-webkit-scrollbar-thumb:hover {
  background: #764ba2;
}

.cache-item {
  border: 1px solid #e0e0e0;
  border-radius: 10px;
  overflow: hidden;
  transition: all 0.3s;
}

.cache-item:hover {
  border-color: #667eea;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.15);
  transform: translateY(-2px);
}

.cache-item-header {
  background: #f8f9fa;
  padding: 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid #e0e0e0;
}

.cache-key {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
  overflow: hidden;
}

.key-label {
  font-weight: 600;
  color: #666;
  font-size: 14px;
  flex-shrink: 0;
}

.key-value {
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 13px;
  color: #333;
  background: white;
  padding: 6px 10px;
  border-radius: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}

.copy-key-btn {
  padding: 6px 10px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
  border-radius: 6px;
  color: white;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
  flex-shrink: 0;
}

.copy-key-btn:hover {
  transform: scale(1.1);
  box-shadow: 0 4px 8px rgba(102, 126, 234, 0.3);
}

.cache-status {
  flex-shrink: 0;
}

.expired-badge {
  background: #ffebee;
  color: #c62828;
  padding: 6px 12px;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 500;
}

.active-badge {
  background: #e8f5e9;
  color: #2e7d32;
  padding: 6px 12px;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 500;
}

.cache-item-body {
  padding: 16px;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

.cache-value label,
.cache-ttl label {
  display: block;
  font-weight: 600;
  color: #666;
  margin-bottom: 8px;
  font-size: 14px;
}

.value-content {
  background: #f8f9fa;
  padding: 12px;
  border-radius: 6px;
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 13px;
  color: #333;
  line-height: 1.5;
  max-height: 200px;
  overflow-y: auto;
  white-space: pre-wrap;
  word-wrap: break-word;
}

.value-length {
  font-size: 12px;
  color: #999;
  margin-top: 8px;
}

.ttl-content {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.ttl-text {
  font-size: 18px;
  font-weight: 600;
  color: #667eea;
}

.ttl-seconds {
  font-size: 13px;
  color: #999;
}

.ttl-bar {
  width: 100%;
  height: 8px;
  background: #e0e0e0;
  border-radius: 4px;
  overflow: hidden;
}

.ttl-progress {
  height: 100%;
  background: linear-gradient(90deg, #667eea 0%, #764ba2 100%);
  transition: width 0.5s ease;
  border-radius: 4px;
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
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
</style>
