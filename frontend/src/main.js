import { createApp } from 'vue'
import { createRouter, createWebHistory } from 'vue-router'
import './style.css'
import Home from './Home.vue'
import App from './App.vue'
import AuditLog from './AuditLog.vue'
import CacheManagement from './CacheManagement.vue'
import MonitorDashboard from './MonitorDashboard.vue'

const routes = [
  { path: '/', component: App },
  { path: '/audit', component: AuditLog },
  { path: '/cache', component: CacheManagement },
  { path: '/monitor', component: MonitorDashboard }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

const app = createApp(Home)
app.use(router)
app.mount('#app')
