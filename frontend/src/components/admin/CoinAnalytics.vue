<template>
  <div class="coin-analytics">
    <!-- 统计概览卡片 -->
    <div class="stats-cards">
      <div class="stat-card earn">
        <div class="stat-icon">⚡️</div>
        <div class="stat-body">
          <div class="stat-label">总赚取电力</div>
          <div class="stat-value">{{ summary.totalEarned?.toLocaleString() || 0 }}</div>
        </div>
      </div>
      <div class="stat-card spend">
        <div class="stat-icon">💸</div>
        <div class="stat-body">
          <div class="stat-label">总消费电力</div>
          <div class="stat-value">{{ summary.totalSpent?.toLocaleString() || 0 }}</div>
        </div>
      </div>
      <div class="stat-card net">
        <div class="stat-icon">📊</div>
        <div class="stat-body">
          <div class="stat-label">净增电力</div>
          <div class="stat-value">{{ netBalance.toLocaleString() }}</div>
        </div>
      </div>
      <div class="stat-card download">
        <div class="stat-icon">⬇️</div>
        <div class="stat-body">
          <div class="stat-label">总下载次数</div>
          <div class="stat-value">{{ downloadTotal.toLocaleString() }}</div>
        </div>
      </div>
    </div>

    <!-- 日期筛选 -->
    <div class="filter-bar">
      <label>统计天数：</label>
      <select v-model="days" @change="refreshAll">
        <option :value="7">最近7天</option>
        <option :value="30">最近30天</option>
        <option :value="90">最近90天</option>
        <option :value="365">最近1年</option>
      </select>
    </div>

    <!-- 每日趋势图（简易表格） -->
    <el-card class="chart-card">
      <template #header><h3>📈 每日积分趋势</h3></template>
      <table class="data-table">
        <thead>
          <tr>
            <th>日期</th>
            <th>交易总数</th>
            <th>赚取(⚡️)</th>
            <th>消费(⚡️)</th>
            <th>净增(⚡️)</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in dailySummary" :key="row.date">
            <td>{{ row.date }}</td>
            <td>{{ row.totalCount }}</td>
            <td class="earn-color">+{{ (row.totalEarned || 0).toLocaleString() }}</td>
            <td class="spend-color">-{{ (row.totalSpent || 0).toLocaleString() }}</td>
            <td :class="(row.totalEarned - row.totalSpent) >= 0 ? 'earn-color' : 'spend-color'">
              {{ ((row.totalEarned || 0) - (row.totalSpent || 0)).toLocaleString() }}
            </td>
          </tr>
        </tbody>
      </table>
    </el-card>

    <!-- 下载方式分布 -->
    <el-card class="chart-card">
      <template #header><h3>📥 下载方式分布</h3></template>
      <table class="data-table" v-if="downloadStats.length">
        <thead>
          <tr>
            <th>下载类型</th>
            <th>次数</th>
            <th>占比</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in downloadStats" :key="row.downloadType">
            <td>{{ downloadTypeLabel(row.downloadType) }}</td>
            <td>{{ row.cnt }}</td>
            <td>
              <div class="percent-bar">
                <div class="percent-fill" :style="{ width: percentOf(row.cnt, downloadTotal) + '%' }"></div>
                <span>{{ percentOf(row.cnt, downloadTotal) }}%</span>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-else class="empty-state">暂无下载数据</div>
    </el-card>

    <!-- 最近交易记录 -->
    <el-card class="chart-card">
      <template #header><h3>📋 最近交易记录</h3></template>
      <table class="data-table">
        <thead>
          <tr>
            <th>ID</th>
            <th>用户</th>
            <th>类型</th>
            <th>金额</th>
            <th>业务类型</th>
            <th>描述</th>
            <th>时间</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="tx in transactions" :key="tx.id">
            <td>{{ tx.id }}</td>
            <td>{{ tx.username || tx.user_id }}</td>
            <td>
              <span class="type-tag" :class="'type-' + tx.transaction_type">
                {{ txTypeLabel(tx.transaction_type) }}
              </span>
            </td>
            <td :class="tx.amount >= 0 ? 'earn-color' : 'spend-color'">
              {{ tx.amount >= 0 ? '+' : '' }}{{ tx.amount }}
            </td>
            <td>{{ tx.business_type }}</td>
            <td>{{ tx.description }}</td>
            <td>{{ tx.create_time }}</td>
          </tr>
        </tbody>
      </table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@/utils/requests'

const days = ref(30)
const dailySummary = ref([])
const downloadStats = ref([])
const transactions = ref([])

const summary = computed(() => {
  let totalEarned = 0, totalSpent = 0
  for (const row of dailySummary.value) {
    totalEarned += row.totalEarned || 0
    totalSpent += row.totalSpent || 0
  }
  return { totalEarned, totalSpent }
})

const netBalance = computed(() => summary.value.totalEarned - summary.value.totalSpent)

const downloadTotal = computed(() => {
  return downloadStats.value.reduce((s, r) => s + (r.cnt || 0), 0)
})

const txTypeLabel = (t) => ({ earn: '赚取', spend: '消费', reward: '奖励' }[t] || t)
const downloadTypeLabel = (t) => ({ free: '免费下载', coin: '积分下载', vip: 'VIP下载' }[t] || t)

const percentOf = (val, total) => total > 0 ? Math.round(val * 100 / total) : 0

const fetchDailySummary = async () => {
  try {
    const res = await request.get('/user/points/admin/daily-summary', { params: { days: days.value } })
    if (res.code === 0) dailySummary.value = res.data || []
  } catch (e) { /* ignore */ }
}

const fetchDownloadStats = async () => {
  try {
    const res = await request.get('/user/points/admin/download-stats', { params: { days: days.value } })
    if (res.code === 0) downloadStats.value = res.data || []
  } catch (e) { /* ignore */ }
}

const fetchTransactions = async () => {
  try {
    const res = await request.get('/user/points/admin/transactions', { params: { page: 1, size: 100 } })
    if (res.code === 0) transactions.value = res.data || []
  } catch (e) { /* ignore */ }
}

const refreshAll = () => {
  fetchDailySummary()
  fetchDownloadStats()
}

onMounted(() => {
  refreshAll()
  fetchTransactions()
})
</script>

<style scoped>
.coin-analytics { padding: 0; }

.stats-cards { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 16px; margin-bottom: 20px; }
.stat-card { display: flex; align-items: center; gap: 14px; padding: 20px; border-radius: 12px; color: white; }
.stat-card.earn { background: linear-gradient(135deg, #52c41a, #73d13d); }
.stat-card.spend { background: linear-gradient(135deg, #ff4d4f, #ff7875); }
.stat-card.net { background: linear-gradient(135deg, #1890ff, #40a9ff); }
.stat-card.download { background: linear-gradient(135deg, #722ed1, #9254de); }
.stat-icon { font-size: 32px; }
.stat-label { font-size: 13px; opacity: 0.9; margin-bottom: 4px; }
.stat-value { font-size: 24px; font-weight: bold; }

.filter-bar { display: flex; align-items: center; gap: 10px; margin-bottom: 16px; }
.filter-bar select { padding: 6px 12px; border: 1px solid #d9d9d9; border-radius: 6px; font-size: 13px; }

.chart-card { margin-bottom: 16px; }
.chart-card h3 { margin: 0; font-size: 15px; color: #333; }

.data-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.data-table th { background: #fafafa; padding: 10px 12px; text-align: left; border-bottom: 2px solid #e8e8e8; font-weight: 600; }
.data-table td { padding: 8px 12px; border-bottom: 1px solid #f0f0f0; }
.data-table tbody tr:hover { background: #f5f5ff; }

.earn-color { color: #52c41a; font-weight: 600; }
.spend-color { color: #ff4d4f; font-weight: 600; }

.type-tag { display: inline-block; padding: 2px 8px; border-radius: 10px; font-size: 11px; font-weight: 600; }
.type-earn { background: #f6ffed; color: #52c41a; border: 1px solid #b7eb8f; }
.type-spend { background: #fff2f0; color: #ff4d4f; border: 1px solid #ffccc7; }
.type-reward { background: #fff7e6; color: #fa8c16; border: 1px solid #ffd591; }

.percent-bar { display: flex; align-items: center; gap: 8px; }
.percent-fill { height: 8px; background: linear-gradient(90deg, #722ed1, #b37feb); border-radius: 4px; min-width: 2px; }

.empty-state { text-align: center; color: #999; padding: 40px; }
</style>
