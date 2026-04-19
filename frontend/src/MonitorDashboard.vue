<template>
  <div class="monitor-container">
    <!-- 头部 -->
    <header class="monitor-header">
      <h1>📊 系统监控</h1>
      <p>实时查看系统运行状态和性能指标</p>
      <button @click="goBack" class="back-btn">← 返回聊天</button>
    </header>

    <!-- 核心指标卡片 -->
    <div class="metrics-grid">
      <div class="metric-card">
        <div class="metric-icon cpu">💻</div>
        <div class="metric-content">
          <div class="metric-value">{{ overview.cpuUsage || '0%' }}</div>
          <div class="metric-label">CPU 使用率</div>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon memory">💾</div>
        <div class="metric-content">
          <div class="metric-value">{{ overview.heapMemoryPercent || '0%' }}</div>
          <div class="metric-label">内存使用率</div>
          <div class="metric-sub" v-if="overview.heapMemoryUsed">{{ overview.heapMemoryUsed }} / {{ overview.heapMemoryMax }}</div>
          <div class="metric-sub" v-else>系统启动中...</div>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon threads">🧵</div>
        <div class="metric-content">
          <div class="metric-value">{{ overview.threadCount || 0 }}</div>
          <div class="metric-label">活跃线程</div>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon gc">♻️</div>
        <div class="metric-content">
          <div class="metric-value">{{ overview.gcCount || 0 }}</div>
          <div class="metric-label">GC 次数</div>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon requests">📡</div>
        <div class="metric-content">
          <div class="metric-value">{{ overview.totalRequests || 0 }}</div>
          <div class="metric-label">总请求数</div>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon errors">⚠️</div>
        <div class="metric-content">
          <div class="metric-value">{{ overview.totalErrors || 0 }}</div>
          <div class="metric-label">错误总数</div>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon cache">🎯</div>
        <div class="metric-content">
          <div class="metric-value">{{ overview.cacheHitRate || '0%' }}</div>
          <div class="metric-label">缓存命中率</div>
          <div class="metric-sub" v-if="overview.cacheHits !== undefined">命中：{{ overview.cacheHits }} / 未命中：{{ overview.cacheMisses }}</div>
          <div class="metric-sub" v-else>暂无缓存数据</div>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon ai">🤖</div>
        <div class="metric-content">
          <div class="metric-value">{{ overview.aiModelCalls || 0 }}</div>
          <div class="metric-label">AI 模型调用</div>
        </div>
      </div>
    </div>

    <!-- 刷新按钮 -->
    <div class="actions">
      <button @click="refreshMetrics" class="refresh-btn" :disabled="loading">
        {{ loading ? '加载中...' : '🔄 刷新数据' }}
      </button>
    </div>

    <!-- AI 模型使用统计 -->
    <div class="section">
      <h2>🤖 AI 模型使用统计</h2>
      
      <!-- 图表展示 -->
      <div class="charts-container">
        <div class="chart-row">
          <div class="chart-card">
            <ECharts :option="modelCallsChartOption" style="height: 350px;" />
          </div>
          <div class="chart-card">
            <ECharts :option="tokenUsageChartOption" style="height: 350px;" />
          </div>
        </div>
        <div class="chart-row">
          <div class="chart-card chart-card-wide">
            <ECharts :option="modelDistributionChartOption" style="height: 350px;" />
          </div>
        </div>
      </div>
      
      <!-- 详细数据 -->
      <div class="ai-stats">
        <div v-for="(calls, model) in aiUsage.modelCalls" :key="model" class="ai-stat-item">
          <div class="ai-stat-header">
            <span class="ai-stat-model">{{ get_model_name(model) }}</span>
            <span class="ai-stat-calls">{{ calls }} 次调用</span>
          </div>
          <div class="ai-stat-tokens">Token 使用：{{ aiUsage.tokenUsage[model] || 0 }}</div>
        </div>
        <div v-if="!aiUsage.modelCalls || Object.keys(aiUsage.modelCalls).length === 0" class="empty-data">
          💡 系统刚启动，暂无 AI 调用数据<br>开始提问后会自动记录
        </div>
      </div>
    </div>

    <!-- 错误统计 -->
    <div class="section">
      <h2>⚠️ 错误统计</h2>
      <div class="error-list">
        <div v-for="(error, index) in errors" :key="index" class="error-item">
          <div class="error-type">{{ error.type }}</div>
          <div class="error-message">{{ error.message }}</div>
          <div class="error-count">{{ error.count }} 次</div>
        </div>
        <div v-if="errors.length === 0" class="empty-data">
          ✅ 暂无错误记录<br>系统运行正常
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import ECharts from 'vue-echarts'
import * as echarts from 'echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import {
  TitleComponent,
  TooltipComponent,
  LegendComponent,
  GridComponent
} from 'echarts/components'

// 注册 ECharts 组件
use([
  CanvasRenderer,
  BarChart,
  LineChart,
  PieChart,
  TitleComponent,
  TooltipComponent,
  LegendComponent,
  GridComponent
])

const router = useRouter()

const loading = ref(false)
const overview = ref({})
const aiUsage = ref({ modelCalls: {}, tokenUsage: {} })
const errors = ref([])

// 图表数据
const modelCallsChartOption = computed(() => {
  const models = Object.keys(aiUsage.value.modelCalls)
  const calls = Object.values(aiUsage.value.modelCalls)
  
  return {
    title: { text: '模型调用次数统计（最近 7 天）', left: 'center' },
    tooltip: { trigger: 'axis' },
    legend: { data: ['调用次数'], top: '30px' },
    xAxis: {
      type: 'category',
      data: models.map(m => get_model_name(m))
    },
    yAxis: {
      type: 'value',
      name: '调用次数'
    },
    series: [{
      name: '调用次数',
      type: 'bar',
      data: calls,
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#83bff6' },
          { offset: 1, color: '#188df0' }
        ])
      }
    }]
  }
})

const tokenUsageChartOption = computed(() => {
  const models = Object.keys(aiUsage.value.tokenUsage)
  const tokens = Object.values(aiUsage.value.tokenUsage)
  
  return {
    title: { text: 'Token 使用量统计（最近 7 天）', left: 'center' },
    tooltip: { trigger: 'axis' },
    legend: { data: ['Token 使用量'], top: '30px' },
    xAxis: {
      type: 'category',
      data: models.map(m => get_model_name(m))
    },
    yAxis: {
      type: 'value',
      name: 'Token 数量'
    },
    series: [{
      name: 'Token 使用量',
      type: 'bar',
      data: tokens,
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#a8e6cf' },
          { offset: 1, color: '#38b586' }
        ])
      }
    }]
  }
})

const modelDistributionChartOption = computed(() => {
  const models = Object.keys(aiUsage.value.modelCalls)
  const calls = Object.values(aiUsage.value.modelCalls)
  
  return {
    title: { text: '模型调用分布', left: 'center' },
    tooltip: { trigger: 'item' },
    legend: { orient: 'vertical', left: 'left' },
    series: [{
      type: 'pie',
      radius: '50%',
      data: models.map((m, i) => ({
        value: calls[i],
        name: get_model_name(m)
      })),
      emphasis: {
        itemStyle: {
          shadowBlur: 10,
          shadowOffsetX: 0,
          shadowColor: 'rgba(0, 0, 0, 0.5)'
        }
      }
    }]
  }
})

const goBack = () => {
  router.push('/')
}

const loadOverviewMetrics = async () => {
  try {
    const response = await axios.get('/api/metrics/overview')
    overview.value = response.data
  } catch (error) {
    console.error('加载概览指标失败:', error)
  }
}

const loadAIUsage = async () => {
  try {
    const response = await axios.get('/api/metrics/ai-usage')
    aiUsage.value = response.data
  } catch (error) {
    console.error('加载 AI 使用统计失败:', error)
  }
}

const loadErrors = async () => {
  try {
    const response = await axios.get('/api/metrics/errors')
    errors.value = response.data
  } catch (error) {
    console.error('加载错误统计失败:', error)
  }
}

const refreshMetrics = async () => {
  loading.value = true
  try {
    await Promise.all([
      loadOverviewMetrics(),
      loadAIUsage(),
      loadErrors()
    ])
  } catch (error) {
    console.error('刷新指标失败:', error)
    alert('刷新失败：' + error.message)
  } finally {
    loading.value = false
  }
}

const get_model_name = (modelCode) => {
  const modelMap = {
    'spark': '讯飞星火',
    'openai': 'OpenAI',
    'deepseek': 'DeepSeek',
    'zhipu': '智谱 AI'
  }
  return modelMap[modelCode] || modelCode
}

onMounted(() => {
  refreshMetrics()
})
</script>

<style scoped>
.monitor-container {
  height: 100vh;
  overflow-y: auto;
  overflow-x: hidden;
  background: #f5f7fa;
  padding: 20px;
}

/* 自定义滚动条样式 */
.monitor-container::-webkit-scrollbar {
  width: 8px;
}

.monitor-container::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 4px;
}

.monitor-container::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 4px;
}

.monitor-container::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}

/* 头部 */
.monitor-header {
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

.monitor-header h1 {
  margin: 0 0 8px 0;
  font-size: 28px;
}

.monitor-header p {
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

/* 指标卡片 */
.metrics-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

.metric-card {
  background: white;
  padding: 24px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.metric-icon {
  font-size: 40px;
  width: 60px;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
}

.metric-icon.cpu { background: #e3f2fd; }
.metric-icon.memory { background: #fff3e0; }
.metric-icon.threads { background: #f3e5f5; }
.metric-icon.gc { background: #e8f5e9; }
.metric-icon.requests { background: #fff8e1; }
.metric-icon.errors { background: #ffebee; }
.metric-icon.cache { background: #e0f2f1; }
.metric-icon.ai { background: #ede7f6; }

.metric-content {
  flex: 1;
}

.metric-value {
  font-size: 28px;
  font-weight: 600;
  color: #333;
  margin-bottom: 4px;
}

.metric-label {
  font-size: 14px;
  color: #666;
}

.metric-sub {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

/* 图表样式 */
.charts-container {
  margin-bottom: 24px;
}

.chart-row {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
  margin-bottom: 20px;
}

.chart-card {
  background: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.chart-card-wide {
  grid-column: 1 / -1;
}

@media (max-width: 968px) {
  .chart-row {
    grid-template-columns: 1fr;
  }
}

/* 操作按钮 */
.actions {
  text-align: center;
  margin-bottom: 24px;
}

.refresh-btn {
  padding: 12px 32px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
  border-radius: 8px;
  color: white;
  font-size: 15px;
  cursor: pointer;
  transition: all 0.3s;
}

.refresh-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.refresh-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* 分区 */
.section {
  background: white;
  padding: 24px;
  border-radius: 12px;
  margin-bottom: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.section h2 {
  margin: 0 0 20px 0;
  font-size: 20px;
  color: #333;
}

/* AI 统计 */
.ai-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
}

.ai-stat-item {
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
}

.ai-stat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.ai-stat-model {
  font-weight: 600;
  color: #333;
  font-size: 15px;
}

.ai-stat-calls {
  color: #667eea;
  font-weight: 500;
  font-size: 14px;
}

.ai-stat-tokens {
  font-size: 13px;
  color: #666;
}

/* 错误列表 */
.error-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.error-item {
  padding: 16px;
  background: #ffebee;
  border-left: 4px solid #f44336;
  border-radius: 6px;
}

.error-type {
  font-weight: 600;
  color: #c62828;
  margin-bottom: 8px;
  font-size: 14px;
}

.error-message {
  font-size: 13px;
  color: #666;
  margin-bottom: 8px;
  font-family: monospace;
}

.error-count {
  font-size: 12px;
  color: #999;
  font-weight: 500;
}

.empty-data {
  text-align: center;
  padding: 40px;
  color: #999;
  font-size: 14px;
}
</style>
