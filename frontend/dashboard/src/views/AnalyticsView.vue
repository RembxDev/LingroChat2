<template>
  <div class="analytics-view">
    <MeshBackground :opacity="0.5" color="#6366f1" :interactive="false" />
    <header class="analytics-header">
      <div class="header-content">
        <h1>📊 Analityka i Raporty</h1>
        <p class="subtitle">Kompleksowy przegląd statystyk komunikacji</p>
      </div>
      <div class="period-selector">
        <label>Okres analizy:</label>
        <select v-model="selectedPeriod" @change="loadAnalytics">
          <option :value="7">Ostatnie 7 dni</option>
          <option :value="14">Ostatnie 14 dni</option>
          <option :value="30">Ostatnie 30 dni</option>
          <option :value="90">Ostatnie 90 dni</option>
        </select>
        <button class="refresh-btn" @click="loadAnalytics" :disabled="loading">
          <span v-if="loading">⏳</span>
          <span v-else>🔄</span>
          Odśwież
        </button>
      </div>
    </header>

    <!-- Loader -->
    <div v-if="loading" class="loading-overlay">
      <div class="spinner"></div>
      <p>Ładowanie danych analitycznych...</p>
    </div>

    <!-- Error state -->
    <div v-else-if="error" class="error-state">
      <span class="error-icon">⚠️</span>
      <p>{{ error }}</p>
      <button @click="loadAnalytics" class="retry-btn">Spróbuj ponownie</button>
    </div>

    <template v-else-if="analytics">
      <!-- KPI Cards -->
      <section class="kpi-section">
        <div class="kpi-grid">
          <div class="kpi-card conversations">
            <div class="kpi-icon">💬</div>
            <div class="kpi-content">
              <h3>Rozmowy</h3>
              <div class="kpi-value">{{ analytics.totalConversations }}</div>
              <div class="kpi-change" :class="changeClass(analytics.conversationsChange)">
                {{ formatChange(analytics.conversationsChange) }}
                <span class="change-label">vs poprzedni okres</span>
              </div>
            </div>
          </div>

          <div class="kpi-card messages">
            <div class="kpi-icon">📨</div>
            <div class="kpi-content">
              <h3>Wiadomości</h3>
              <div class="kpi-value">{{ analytics.totalMessages }}</div>
              <div class="kpi-change" :class="changeClass(analytics.messagesChange)">
                {{ formatChange(analytics.messagesChange) }}
                <span class="change-label">vs poprzedni okres</span>
              </div>
            </div>
          </div>

          <div class="kpi-card response-time">
            <div class="kpi-icon">⏱️</div>
            <div class="kpi-content">
              <h3>Śr. czas odpowiedzi</h3>
              <div class="kpi-value">{{ formatTime(analytics.averageResponseTime) }}</div>
              <div class="kpi-change" :class="changeClass(-analytics.responseTimeChange)">
                {{ formatChange(-analytics.responseTimeChange) }}
                <span class="change-label">vs poprzedni okres</span>
              </div>
            </div>
          </div>

          <div class="kpi-card satisfaction">
            <div class="kpi-icon">⭐</div>
            <div class="kpi-content">
              <h3>Satysfakcja klientów</h3>
              <div class="kpi-value">{{ analytics.customerSatisfactionScore.toFixed(1) }}/5</div>
              <div class="kpi-change" :class="changeClass(analytics.satisfactionChange)">
                {{ analytics.satisfactionChange >= 0 ? '+' : '' }}{{ analytics.satisfactionChange.toFixed(2) }}
                <span class="change-label">vs poprzedni okres</span>
              </div>
            </div>
          </div>

          <div class="kpi-card resolution">
            <div class="kpi-icon">✅</div>
            <div class="kpi-content">
              <h3>Wskaźnik rozwiązań</h3>
              <div class="kpi-value">{{ analytics.resolutionRate.toFixed(1) }}%</div>
              <div class="kpi-subtext">zamkniętych rozmów</div>
            </div>
          </div>
        </div>
      </section>

      <!-- Charts Row 1 -->
      <section class="charts-section">
        <div class="charts-grid">
          <!-- Daily Stats Chart -->
          <div class="chart-card large">
            <h3>📈 Aktywność dzienna</h3>
            <div class="chart-container">
              <canvas ref="dailyChartRef"></canvas>
            </div>
          </div>

          <!-- Hourly Distribution -->
          <div class="chart-card medium">
            <h3>🕐 Rozkład godzinowy</h3>
            <div class="chart-container">
              <canvas ref="hourlyChartRef"></canvas>
            </div>
          </div>
        </div>
      </section>

      <!-- Charts Row 2 -->
      <section class="charts-section">
        <div class="charts-grid">
          <!-- Response Time Stats -->
          <div class="chart-card medium">
            <h3>⏱️ Statystyki czasu odpowiedzi</h3>
            <div class="response-time-stats">
              <div class="stat-item">
                <span class="stat-label">Średni</span>
                <span class="stat-value">{{ formatTime(analytics.responseTimeStats.average) }}</span>
              </div>
              <div class="stat-item">
                <span class="stat-label">Mediana</span>
                <span class="stat-value">{{ formatTime(analytics.responseTimeStats.median) }}</span>
              </div>
              <div class="stat-item">
                <span class="stat-label">90. percentyl</span>
                <span class="stat-value">{{ formatTime(analytics.responseTimeStats.percentile90) }}</span>
              </div>
              <div class="stat-item">
                <span class="stat-label">Minimum</span>
                <span class="stat-value">{{ formatTime(analytics.responseTimeStats.min) }}</span>
              </div>
              <div class="stat-item">
                <span class="stat-label">Maksimum</span>
                <span class="stat-value">{{ formatTime(analytics.responseTimeStats.max) }}</span>
              </div>
            </div>
            <div class="chart-container small">
              <canvas ref="responseTimeChartRef"></canvas>
            </div>
          </div>

          <!-- Channels Chart -->
          <div class="chart-card small">
            <h3>📊 Kanały komunikacji</h3>
            <div class="chart-container">
              <canvas ref="channelsChartRef"></canvas>
            </div>
          </div>

          <!-- Topics -->
          <div class="chart-card small">
            <h3>🏷️ Popularne tematy</h3>
            <div class="topics-list">
              <div v-for="topic in analytics.topTopics" :key="topic.topic" class="topic-item">
                <div class="topic-info">
                  <span class="topic-name">{{ topic.topic }}</span>
                  <span class="topic-count">{{ topic.count }}</span>
                </div>
                <div class="topic-bar">
                  <div class="topic-fill" :style="{ width: topic.percentage + '%' }"></div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- Agent Performance -->
      <section class="agents-section">
        <h2>👥 Wydajność agentów</h2>
        <div class="agents-table-container">
          <table class="agents-table">
            <thead>
              <tr>
                <th>Agent</th>
                <th>Obsłużone chaty</th>
                <th>Wysłane wiadomości</th>
                <th>Śr. czas odpowiedzi</th>
                <th>Satysfakcja</th>
                <th>Wydajność</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="agent in analytics.agentPerformance" :key="agent.agentId">
                <td class="agent-cell">
                  <div class="agent-avatar">
                    {{ getInitials(agent.agentName) }}
                  </div>
                  <span class="agent-name">{{ agent.agentName }}</span>
                </td>
                <td>{{ agent.handledChats }}</td>
                <td>{{ agent.totalMessages }}</td>
                <td>{{ formatTime(agent.avgResponseTime) }}</td>
                <td>
                  <div class="rating-display">
                    <span class="rating-stars">{{ getStars(agent.satisfactionScore) }}</span>
                    <span class="rating-value">{{ agent.satisfactionScore.toFixed(1) }}</span>
                  </div>
                </td>
                <td>
                  <div class="performance-badge" :class="getPerformanceClass(agent)">
                    {{ getPerformanceLabel(agent) }}
                  </div>
                </td>
              </tr>
              <tr v-if="analytics.agentPerformance.length === 0">
                <td colspan="6" class="empty-row">Brak danych o agentach w wybranym okresie</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <!-- Export Section -->
      <section class="export-section">
        <h2>📥 Eksport danych</h2>
        <div class="export-buttons">
          <button @click="exportCSV" class="export-btn csv">
            📄 Eksportuj CSV
          </button>
          <button @click="exportJSON" class="export-btn json">
            📋 Eksportuj JSON
          </button>
          <button @click="printReport" class="export-btn print">
            🖨️ Drukuj raport
          </button>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch, nextTick } from 'vue'
import { Chart, registerables } from 'chart.js'
import { api, type AnalyticsResponse } from '../services/api'
import MeshBackground from '../components/MeshBackground.vue'

Chart.register(...registerables)

const selectedPeriod = ref(30)
const loading = ref(false)
const error = ref<string | null>(null)
const analytics = ref<AnalyticsResponse | null>(null)

// Chart refs
const dailyChartRef = ref<HTMLCanvasElement | null>(null)
const hourlyChartRef = ref<HTMLCanvasElement | null>(null)
const responseTimeChartRef = ref<HTMLCanvasElement | null>(null)
const channelsChartRef = ref<HTMLCanvasElement | null>(null)

// Chart instances
let dailyChart: Chart | null = null
let hourlyChart: Chart | null = null
let responseTimeChart: Chart | null = null
let channelsChart: Chart | null = null

async function loadAnalytics() {
  loading.value = true
  error.value = null

  try {
    analytics.value = await api.getAnalytics(selectedPeriod.value)

    await nextTick()
    setTimeout(() => {
      renderCharts()
    }, 100)
  } catch (err: any) {
    error.value = err.message || 'Nie udało się załadować danych analitycznych'
    console.error('Analytics load error:', err)
  } finally {
    loading.value = false
  }
}

function renderCharts() {
  if (!analytics.value) {
    console.warn('No analytics data to render')
    return
  }

  renderDailyChart()
  renderHourlyChart()
  renderResponseTimeChart()
  renderChannelsChart()
}

function renderDailyChart() {
  if (!dailyChartRef.value) {
    console.warn('Daily chart canvas not available')
    return
  }
  if (!analytics.value || !analytics.value.dailyStats) {
    console.warn('No daily stats data')
    return
  }

  if (dailyChart) dailyChart.destroy()

  const data = analytics.value.dailyStats

  if (data.length === 0) {
    console.warn('Daily stats is empty array')
    return
  }

  const labels = data.map(d => {
    const date = new Date(d.date)
    return date.toLocaleDateString('pl-PL', { day: '2-digit', month: '2-digit' })
  })

  dailyChart = new Chart(dailyChartRef.value, {
    type: 'line',
    data: {
      labels,
      datasets: [
        {
          label: 'Rozmowy',
          data: data.map(d => d.conversations),
          borderColor: '#6366f1',
          backgroundColor: 'rgba(99, 102, 241, 0.1)',
          fill: true,
          tension: 0.4
        },
        {
          label: 'Wiadomości',
          data: data.map(d => d.messages),
          borderColor: '#10b981',
          backgroundColor: 'rgba(16, 185, 129, 0.1)',
          fill: true,
          tension: 0.4
        },
        {
          label: 'Rozwiązane',
          data: data.map(d => d.resolvedChats),
          borderColor: '#f59e0b',
          backgroundColor: 'rgba(245, 158, 11, 0.1)',
          fill: true,
          tension: 0.4
        }
      ]
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      animation: {
        duration: 1500,
        easing: 'easeOutQuart'
      },
      plugins: {
        legend: {
          position: 'top'
        }
      },
      scales: {
        y: {
          beginAtZero: true
        }
      }
    }
  })
}

function renderHourlyChart() {

  if (!hourlyChartRef.value) {
    console.warn('Hourly chart canvas not available')
    return
  }
  if (!analytics.value || !analytics.value.hourlyStats) {
    console.warn('No hourly stats data')
    return
  }

  if (hourlyChart) hourlyChart.destroy()

  const data = analytics.value.hourlyStats

  if (data.length === 0) {
    console.warn('Hourly stats is empty array')
    return
  }

  hourlyChart = new Chart(hourlyChartRef.value, {
    type: 'bar',
    data: {
      labels: data.map(d => `${d.hour}:00`),
      datasets: [
        {
          label: 'Rozmowy',
          data: data.map(d => d.conversations),
          backgroundColor: 'rgba(99, 102, 241, 0.7)',
          borderColor: '#6366f1',
          borderWidth: 1
        }
      ]
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      animation: {
        duration: 1000,
        easing: 'easeOutQuart'
      },
      plugins: {
        legend: {
          display: false
        }
      },
      scales: {
        y: {
          beginAtZero: true
        }
      }
    }
  })
}

function renderResponseTimeChart() {
  if (!responseTimeChartRef.value || !analytics.value) return

  if (responseTimeChart) responseTimeChart.destroy()

  const stats = analytics.value.responseTimeStats

  responseTimeChart = new Chart(responseTimeChartRef.value, {
    type: 'bar',
    data: {
      labels: ['Średni', 'Mediana', '90 perc.', 'Min', 'Max'],
      datasets: [
        {
          data: [stats.average, stats.median, stats.percentile90, stats.min, stats.max],
          backgroundColor: [
            'rgba(99, 102, 241, 0.7)',
            'rgba(16, 185, 129, 0.7)',
            'rgba(245, 158, 11, 0.7)',
            'rgba(34, 197, 94, 0.7)',
            'rgba(239, 68, 68, 0.7)'
          ],
          borderWidth: 0
        }
      ]
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      indexAxis: 'y',
      animation: {
        duration: 1200,
        easing: 'easeOutQuart'
      },
      plugins: {
        legend: {
          display: false
        }
      }
    }
  })
}

function renderChannelsChart() {
  if (!channelsChartRef.value || !analytics.value) return

  if (channelsChart) channelsChart.destroy()

  const channelData = analytics.value.conversationsByChannel
  const labels = Object.keys(channelData)
  const values = Object.values(channelData)

  channelsChart = new Chart(channelsChartRef.value, {
    type: 'doughnut',
    data: {
      labels: labels.map(l => l.charAt(0).toUpperCase() + l.slice(1)),
      datasets: [
        {
          data: values,
          backgroundColor: [
            '#6366f1',
            '#10b981',
            '#f59e0b',
            '#ef4444',
            '#8b5cf6'
          ]
        }
      ]
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      animation: {
        duration: 1000,
        easing: 'easeOutQuart',
        animateRotate: true,
        animateScale: true
      },
      plugins: {
        legend: {
          position: 'bottom'
        }
      }
    }
  })
}

// Helper functions
function formatTime(seconds: number): string {
  if (seconds < 60) return `${Math.round(seconds)}s`
  if (seconds < 3600) return `${Math.round(seconds / 60)}m`
  return `${Math.round(seconds / 3600)}h ${Math.round((seconds % 3600) / 60)}m`
}

function formatChange(change: number): string {
  const sign = change >= 0 ? '+' : ''
  return `${sign}${change.toFixed(1)}%`
}

function changeClass(change: number): string {
  if (change > 0) return 'positive'
  if (change < 0) return 'negative'
  return 'neutral'
}

function getInitials(name: string): string {
  return name.split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase()
}

function getStars(score: number): string {
  const fullStars = Math.floor(score)
  const halfStar = score % 1 >= 0.5 ? 1 : 0
  return '⭐'.repeat(fullStars) + (halfStar ? '✨' : '')
}

function getPerformanceClass(agent: any): string {
  if (agent.handledChats === 0) return 'no-data'
  if (agent.satisfactionScore >= 4 && agent.avgResponseTime < 120) return 'excellent'
  if (agent.satisfactionScore >= 3) return 'good'
  return 'needs-improvement'
}

function getPerformanceLabel(agent: any): string {
  if (agent.handledChats === 0) return 'Brak danych'
  if (agent.satisfactionScore >= 4 && agent.avgResponseTime < 120) return 'Doskonała'
  if (agent.satisfactionScore >= 3) return 'Dobra'
  return 'Do poprawy'
}

// Export functions
function exportCSV() {
  if (!analytics.value) return

  const headers = ['Metryka', 'Wartość']
  const rows = [
    ['Rozmowy', analytics.value.totalConversations],
    ['Wiadomości', analytics.value.totalMessages],
    ['Śr. czas odpowiedzi (s)', analytics.value.averageResponseTime],
    ['Satysfakcja', analytics.value.customerSatisfactionScore],
    ['Wskaźnik rozwiązań (%)', analytics.value.resolutionRate]
  ]

  let csv = headers.join(',') + '\n'
  rows.forEach(row => {
    csv += row.join(',') + '\n'
  })

  // Daily stats
  csv += '\nStatystyki dzienne\n'
  csv += 'Data,Rozmowy,Wiadomości,Rozwiązane,Śr. czas odpowiedzi\n'
  analytics.value.dailyStats.forEach(d => {
    csv += `${d.date},${d.conversations},${d.messages},${d.resolvedChats},${d.avgResponseTime}\n`
  })

  downloadFile(csv, 'analytics-report.csv', 'text/csv')
}

function exportJSON() {
  if (!analytics.value) return
  const json = JSON.stringify(analytics.value, null, 2)
  downloadFile(json, 'analytics-report.json', 'application/json')
}

function downloadFile(content: string, filename: string, type: string) {
  const blob = new Blob([content], { type })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  URL.revokeObjectURL(url)
}

function printReport() {
  window.print()
}

onMounted(() => {
  loadAnalytics()
})

watch(selectedPeriod, () => {
  loadAnalytics()
})
</script>

<style scoped>
.analytics-view {
  position: relative;
  padding: 24px;
  padding-bottom: 60px;
  max-width: 100%;
  min-height: 100%;
  overflow: hidden;
}

.analytics-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 32px;
  flex-wrap: wrap;
  gap: 16px;
}

.analytics-header h1 {
  margin: 0;
  font-size: 28px;
  color: var(--text-primary, #1f2937);
}

.subtitle {
  margin: 4px 0 0;
  color: var(--text-secondary, #6b7280);
  font-size: 14px;
}

.period-selector {
  display: flex;
  align-items: center;
  gap: 12px;
}

.period-selector label {
  font-weight: 500;
  color: var(--text-primary, #374151);
}

.period-selector select {
  padding: 8px 12px;
  border: 1px solid var(--border-color, #d1d5db);
  border-radius: 8px;
  font-size: 14px;
  background: var(--card-bg, white);
  color: var(--text-primary, #1f2937);
  cursor: pointer;
}

.refresh-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  background: var(--primary-color, #6366f1);
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.2s;
}

.refresh-btn:hover:not(:disabled) {
  background: var(--primary-hover, #4f46e5);
}

.refresh-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* Loading & Error */
.loading-overlay {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 20px;
  color: var(--text-secondary, #6b7280);
}

.spinner {
  width: 48px;
  height: 48px;
  border: 4px solid var(--border-color, #e5e7eb);
  border-top-color: var(--primary-color, #6366f1);
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.error-state {
  text-align: center;
  padding: 60px 20px;
  color: var(--text-secondary, #6b7280);
}

.error-icon {
  font-size: 48px;
}

.retry-btn {
  margin-top: 16px;
  padding: 10px 24px;
  background: var(--primary-color, #6366f1);
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
}

/* KPI Section */
.kpi-section {
  margin-bottom: 32px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 20px;
}

.kpi-card {
  background: var(--card-bg, white);
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
  display: flex;
  gap: 16px;
  align-items: flex-start;
  transition: transform 0.2s, box-shadow 0.2s;
}

.kpi-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.kpi-icon {
  font-size: 32px;
  padding: 12px;
  background: var(--bg-color, #f3f4f6);
  border-radius: 12px;
}

.kpi-card.conversations .kpi-icon { background: rgba(139, 92, 246, 0.2); }
.kpi-card.messages .kpi-icon { background: rgba(16, 185, 129, 0.2); }
.kpi-card.response-time .kpi-icon { background: rgba(245, 158, 11, 0.2); }
.kpi-card.satisfaction .kpi-icon { background: rgba(236, 72, 153, 0.2); }
.kpi-card.resolution .kpi-icon { background: rgba(59, 130, 246, 0.2); }

.kpi-content h3 {
  margin: 0;
  font-size: 14px;
  color: var(--text-secondary, #6b7280);
  font-weight: 500;
}

.kpi-value {
  font-size: 32px;
  font-weight: 700;
  color: var(--text-primary, #1f2937);
  margin: 4px 0;
}

.kpi-change {
  font-size: 13px;
  font-weight: 500;
}

.kpi-change.positive { color: #10b981; }
.kpi-change.negative { color: #ef4444; }
.kpi-change.neutral { color: var(--text-secondary, #6b7280); }

.change-label {
  display: block;
  font-size: 11px;
  color: var(--text-secondary, #9ca3af);
  font-weight: 400;
}

.kpi-subtext {
  font-size: 12px;
  color: var(--text-secondary, #9ca3af);
}

/* Charts Section */
.charts-section {
  margin-bottom: 32px;
}

.charts-grid {
  display: grid;
  grid-template-columns: repeat(12, 1fr);
  gap: 20px;
}

.chart-card {
  background: var(--card-bg, white);
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.chart-card h3 {
  margin: 0 0 20px;
  font-size: 16px;
  color: var(--text-primary, #1f2937);
}

.chart-card.large {
  grid-column: span 8;
}

.chart-card.medium {
  grid-column: span 4;
}

.chart-card.small {
  grid-column: span 4;
}

.chart-container {
  height: 300px;
  width: 100%;
  position: relative;
}

.chart-container canvas {
  width: 100% !important;
  height: 100% !important;
}

.chart-container.small {
  height: 150px;
}

/* Response Time Stats */
.response-time-stats {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 12px;
  margin-bottom: 20px;
}

.stat-item {
  text-align: center;
  padding: 12px 8px;
  background: var(--bg-color, #f9fafb);
  border-radius: 8px;
}

.stat-label {
  display: block;
  font-size: 11px;
  color: var(--text-secondary, #6b7280);
  margin-bottom: 4px;
}

.stat-value {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary, #1f2937);
}

/* Topics */
.topics-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.topic-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.topic-info {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
}

.topic-name {
  color: var(--text-primary, #374151);
}

.topic-count {
  color: var(--text-secondary, #6b7280);
  font-weight: 500;
}

.topic-bar {
  height: 6px;
  background: var(--border-color, #e5e7eb);
  border-radius: 3px;
  overflow: hidden;
}

.topic-fill {
  height: 100%;
  background: linear-gradient(90deg, #6366f1, #8b5cf6);
  border-radius: 3px;
  transition: width 0.3s ease;
}

/* Agents Section */
.agents-section {
  margin-bottom: 32px;
}

.agents-section h2 {
  margin: 0 0 20px;
  font-size: 20px;
  color: var(--text-primary, #1f2937);
}

.agents-table-container {
  background: var(--card-bg, white);
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.agents-table {
  width: 100%;
  border-collapse: collapse;
}

.agents-table th,
.agents-table td {
  padding: 16px;
  text-align: left;
  border-bottom: 1px solid var(--border-color, #e5e7eb);
}

.agents-table th {
  background: var(--bg-color, #f9fafb);
  font-weight: 600;
  color: var(--text-primary, #374151);
  font-size: 13px;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.agents-table td {
  color: var(--text-primary, #1f2937);
  font-size: 14px;
}

.agent-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.agent-avatar {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: white;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  font-size: 14px;
}

.agent-name {
  font-weight: 500;
}

.rating-display {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rating-value {
  color: var(--text-secondary, #6b7280);
  font-size: 13px;
}

.performance-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
}

.performance-badge.excellent {
  background: #d1fae5;
  color: #059669;
}

.performance-badge.good {
  background: #dbeafe;
  color: #2563eb;
}

.performance-badge.needs-improvement {
  background: #fef3c7;
  color: #d97706;
}

.performance-badge.no-data {
  background: var(--bg-color, #f3f4f6);
  color: var(--text-secondary, #6b7280);
}

.empty-row {
  text-align: center;
  color: var(--text-secondary, #9ca3af);
  font-style: italic;
}

/* Export Section */
.export-section {
  background: var(--card-bg, white);
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.export-section h2 {
  margin: 0 0 20px;
  font-size: 18px;
  color: var(--text-primary, #1f2937);
}

.export-buttons {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.export-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 24px;
  border: 2px solid;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.export-btn.csv {
  background: var(--card-bg, white);
  border-color: #10b981;
  color: #10b981;
}

.export-btn.csv:hover {
  background: #10b981;
  color: white;
}

.export-btn.json {
  background: var(--card-bg, white);
  border-color: #6366f1;
  color: #6366f1;
}

.export-btn.json:hover {
  background: #6366f1;
  color: white;
}

.export-btn.print {
  background: white;
  border-color: #6b7280;
  color: #6b7280;
}

.export-btn.print:hover {
  background: #6b7280;
  color: white;
}

/* Responsive */
@media (max-width: 1200px) {
  .chart-card.large,
  .chart-card.medium,
  .chart-card.small {
    grid-column: span 12;
  }
}

@media (max-width: 768px) {
  .analytics-header {
    flex-direction: column;
  }

  .period-selector {
    flex-wrap: wrap;
  }

  .kpi-grid {
    grid-template-columns: 1fr;
  }

  .response-time-stats {
    grid-template-columns: repeat(2, 1fr);
  }

  .agents-table {
    font-size: 12px;
  }

  .agents-table th,
  .agents-table td {
    padding: 12px 8px;
  }
}

/* Print styles */
@media print {
  .period-selector,
  .export-section,
  .refresh-btn {
    display: none !important;
  }

  .analytics-view {
    padding: 0;
  }

  .kpi-card,
  .chart-card,
  .agents-table-container {
    box-shadow: none;
    border: 1px solid #e5e7eb;
  }
}

/* ============ ANIMACJE ============ */

/* Header wejście */
.analytics-header {
  animation: fadeInDown 0.4s ease;
}

@keyframes fadeInDown {
  from {
    opacity: 0;
    transform: translateY(-20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* KPI Cards - staggered animation */
.kpi-card {
  animation: kpiCardIn 0.5s ease forwards;
  opacity: 0;
}

.kpi-card:nth-child(1) { animation-delay: 0.1s; }
.kpi-card:nth-child(2) { animation-delay: 0.2s; }
.kpi-card:nth-child(3) { animation-delay: 0.3s; }
.kpi-card:nth-child(4) { animation-delay: 0.4s; }

@keyframes kpiCardIn {
  from {
    opacity: 0;
    transform: translateY(30px) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

/* KPI card hover */
.kpi-card {
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.kpi-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.15);
}

/* KPI icon bounce */
.kpi-icon {
  transition: transform 0.2s ease;
}

.kpi-card:hover .kpi-icon {
  animation: iconBounce 0.5s ease;
}

@keyframes iconBounce {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.2); }
}

/* KPI value count animation */
.kpi-value {
  animation: countUp 0.8s ease forwards;
}

@keyframes countUp {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Chart cards */
.chart-card {
  animation: chartCardIn 0.6s ease forwards;
  opacity: 0;
}

@keyframes chartCardIn {
  from {
    opacity: 0;
    transform: scale(0.95);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

/* Spinner animation */
.spinner {
  animation: spinRotate 1s linear infinite;
}

@keyframes spinRotate {
  to { transform: rotate(360deg); }
}

/* Refresh button */
.refresh-btn {
  transition: all 0.2s ease;
}

.refresh-btn:hover:not(:disabled) {
  transform: scale(1.05);
}

.refresh-btn:active:not(:disabled) {
  transform: scale(0.95);
}

/* Table rows */
.agents-table tbody tr {
  animation: tableRowIn 0.3s ease forwards;
  opacity: 0;
}

.agents-table tbody tr:nth-child(1) { animation-delay: 0.1s; }
.agents-table tbody tr:nth-child(2) { animation-delay: 0.15s; }
.agents-table tbody tr:nth-child(3) { animation-delay: 0.2s; }
.agents-table tbody tr:nth-child(4) { animation-delay: 0.25s; }
.agents-table tbody tr:nth-child(5) { animation-delay: 0.3s; }

@keyframes tableRowIn {
  from {
    opacity: 0;
    transform: translateX(-20px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.agents-table tbody tr {
  transition: background-color 0.2s ease, transform 0.2s ease;
}

.agents-table tbody tr:hover {
  transform: scale(1.01);
}

/* Export buttons */
.export-btn {
  transition: all 0.2s ease;
}

.export-btn:hover {
  transform: translateY(-2px);
}

.export-btn:active {
  transform: translateY(0);
}

/* Change indicators animation */
.kpi-change.positive {
  animation: changeFlash 0.5s ease;
}

.kpi-change.negative {
  animation: changeFlash 0.5s ease;
}

@keyframes changeFlash {
  0% { opacity: 0; transform: scale(0.8); }
  50% { transform: scale(1.1); }
  100% { opacity: 1; transform: scale(1); }
}
</style>

