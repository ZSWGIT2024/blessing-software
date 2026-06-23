<template>
  <div class="chat-mgmt">
    <!-- 统计卡片 -->
    <div class="stats-row">
      <div class="stat-card" v-for="s in statsCards" :key="s.label">
        <div class="stat-value">{{ s.value }}</div>
        <div class="stat-label">{{ s.label }}</div>
      </div>
    </div>

    <!-- Tab 切换 -->
    <div class="tab-bar">
      <button v-for="t in tabs" :key="t.key" :class="{ active: activeTab === t.key }" @click="switchTab(t.key)">
        {{ t.label }}
      </button>
    </div>

    <!-- 筛选栏 -->
    <div class="filter-bar">
      <select v-model="filter.contentType">
        <option value="">全部类型</option>
        <option value="text">文本</option>
        <option value="image">图片</option>
        <option value="video">视频</option>
        <option value="file">文件</option>
        <option value="audio">音频</option>
      </select>
      <select v-if="activeTab === 'private'" v-model="filter.chatType">
        <option value="">全部会话类型</option>
        <option value="friend">好友</option>
        <option value="stranger">陌生人</option>
      </select>
      <input v-if="activeTab === 'group'" v-model="filter.groupId" placeholder="群ID筛选" class="filter-input" />
      <select v-model="filter.isDeleted">
        <option :value="null">全部状态</option>
        <option :value="false">正常</option>
        <option :value="true">已删除</option>
      </select>
      <input v-model="filter.keyword" placeholder="搜索内容关键词" class="filter-input" @keyup.enter="search" />
      <input type="date" v-model="filter.startDate" class="filter-date" title="开始日期" />
      <span class="date-sep">-</span>
      <input type="date" v-model="filter.endDate" class="filter-date" title="结束日期" />
      <button @click="search" class="btn-search">搜索</button>
      <button @click="resetFilter" class="btn-reset">重置</button>
    </div>

    <!-- 数据表格 -->
    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th style="width:60px">ID</th>
            <th style="width:80px">发送者</th>
            <th v-if="activeTab === 'private'" style="width:80px">接收者</th>
            <th v-if="activeTab === 'group'" style="width:120px">群ID</th>
            <th style="width:70px">类型</th>
            <th>内容</th>
            <th style="width:110px">时间</th>
            <th style="width:70px">状态</th>
            <th style="width:130px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in list" :key="row.messageId" :class="{ deleted: row.isDeleted }">
            <td>{{ row.id }}</td>
            <td>
              <div class="user-cell">
                <img v-if="row.senderAvatar" :src="row.senderAvatar" class="avatar-sm" />
                <span class="user-name" :title="'点击复制: ' + (row.senderName || row.senderId)" @click="copyText(row.senderName || row.senderId)">{{ row.senderName || row.senderId }}</span>
              </div>
            </td>
            <td v-if="activeTab === 'private'">
              <div class="user-cell">
                <img v-if="row.receiverAvatar" :src="row.receiverAvatar" class="avatar-sm" />
                <span class="user-name" :title="'点击复制: ' + (row.receiverName || row.receiverId)" @click="copyText(row.receiverName || row.receiverId)">{{ row.receiverName || row.receiverId }}</span>
              </div>
            </td>
            <td v-if="activeTab === 'group'" class="mono">{{ row.groupId }}</td>
            <td>
              <span :class="'type-badge type-' + row.contentType">{{ contentTypeLabel(row.contentType) }}</span>
            </td>
            <td>
              <div class="content-cell">
                <span class="text-content">
                  {{ truncate(row.content, 60) }}
                </span>
                <span v-if="row.isFiltered" class="filtered-badge">已过滤</span>
              </div>
            </td>
            <td class="time-cell">{{ formatTime(row.createTime) }}</td>
            <td>
              <span :class="row.isDeleted ? 'status-deleted' : 'status-normal'">
                {{ row.isDeleted ? '已删除' : '正常' }}
              </span>
            </td>
            <td class="actions-cell">
              <button v-if="isMediaType(row.contentType)" @click="previewMedia(row)" class="btn-action btn-preview">预览</button>
              <button v-if="isDownloadable(row)" @click="downloadFile(row)" class="btn-action btn-download">下载</button>
              <button v-if="!row.isDeleted" @click="deleteMessage(row)" class="btn-action btn-delete">删除</button>
            </td>
          </tr>
          <tr v-if="list.length === 0">
            <td :colspan="activeTab === 'private' ? 9 : activeTab === 'group' ? 9 : 8" class="empty-row">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 分页 -->
    <div class="page-bar">
      <button :disabled="page <= 1" @click="page--; loadData()">上一页</button>
      <span>第 {{ page }} / {{ totalPages || 1 }} 页（共 {{ total }} 条）</span>
      <button :disabled="page >= totalPages" @click="page++; loadData()">下一页</button>
    </div>

    <!-- 预览弹窗 -->
    <div v-if="previewVisible" class="preview-overlay" @click.self="previewVisible = false">
      <div class="preview-dialog">
        <div class="preview-header">
          <span>媒体预览</span>
          <button @click="previewVisible = false" class="btn-close">&times;</button>
        </div>
        <div class="preview-body">
          <img v-if="previewData.contentType === 'image'" :src="previewSrc" class="preview-img" />
          <video v-else-if="previewData.contentType === 'video'" :src="previewSrc" controls class="preview-video"></video>
          <div v-else class="preview-file-info">
            <p><strong>文件名：</strong>{{ previewFileName }}</p>
            <p><strong>大小：</strong>{{ formatFileSize(previewData.fileSize) }}</p>
            <p><strong>类型：</strong>{{ previewData.fileType || previewData.contentType }}</p>
            <a :href="previewSrc" target="_blank" class="btn-download-link">下载文件</a>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getWorldMessagesService, deleteWorldMessageService,
  getPrivateMessagesService, deletePrivateMessageService,
  getGroupMessagesService, deleteGroupMessageService,
  getChatStatisticsService
} from '@/api/adminChat'

const activeTab = ref('world')
const tabs = [
  { key: 'world', label: '世界聊天' },
  { key: 'private', label: '私信聊天' },
  { key: 'group', label: '群组聊天' }
]

const list = ref([])
const page = ref(1)
const pageSize = 30
const total = ref(0)
const totalPages = ref(0)
const stats = ref({ world: {}, private: {}, group: {} })

const filter = ref({
  contentType: '',
  keyword: '',
  isDeleted: null,
  startDate: '',
  endDate: '',
  chatType: '',
  groupId: ''
})

const statsCards = computed(() => {
  const s = stats.value[activeTab.value] || {}
  return [
    { label: '总消息数', value: s.total ?? '-' },
    { label: '正常消息', value: s.active ?? '-' },
    { label: '已删除', value: s.deleted ?? '-' }
  ]
})

const previewVisible = ref(false)
const previewData = ref({})

// 尝试从 extraData JSON 中提取媒体文件 URL（表情包的 imageUrl / 收藏的 url / 上传的 fileUrl）
function parseExtraDataUrl(row) {
  if (!row.extraData) return ''
  try {
    const ed = typeof row.extraData === 'string' ? JSON.parse(row.extraData) : row.extraData
    return ed.fileUrl || ed.imageUrl || ed.url || ed.file_path || ed.filePath || ''
  } catch { return '' }
}

const previewSrc = computed(() => {
  const d = previewData.value
  if (activeTab.value === 'world') return d.fileUrl || parseExtraDataUrl(d)
  return d.filePath || d.fileUrl || parseExtraDataUrl(d)
})

const previewFileName = computed(() => {
  const d = previewData.value
  return d.fileName || (d.filePath || d.fileUrl || parseExtraDataUrl(d) || '').split('/').pop() || '未知文件'
})

function contentTypeLabel(type) {
  const map = { text: '文本', image: '图片', video: '视频', file: '文件', audio: '音频', system: '系统' }
  return map[type] || type || '-'
}

function isMediaType(type) {
  return type === 'image' || type === 'video' || type === 'file' || type === 'audio'
}

function isDownloadable(row) {
  if (row.contentType === 'text' || row.contentType === 'system') return false
  if (activeTab.value === 'world') return !!(row.fileUrl || parseExtraDataUrl(row))
  return !!(row.filePath || parseExtraDataUrl(row))
}

function getDownloadUrl(row) {
  if (activeTab.value === 'world') return row.fileUrl || parseExtraDataUrl(row)
  return row.filePath || row.fileUrl || parseExtraDataUrl(row)
}

function formatTime(t) {
  return t ? new Date(t).toLocaleString() : '-'
}

function truncate(s, n) {
  return s && s.length > n ? s.substring(0, n) + '...' : (s || '')
}

function formatFileSize(bytes) {
  if (!bytes) return '-'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(2) + ' MB'
}

async function loadData() {
  const params = {
    page: page.value,
    size: pageSize,
    ...filter.value
  }
  // 清理空值
  Object.keys(params).forEach(k => {
    if (params[k] === '' || params[k] === null || params[k] === undefined) delete params[k]
  })

  try {
    let res
    if (activeTab.value === 'world') res = await getWorldMessagesService(params)
    else if (activeTab.value === 'private') res = await getPrivateMessagesService(params)
    else res = await getGroupMessagesService(params)

    if (res.code === 0) {
      const d = res.data || {}
      list.value = d.items || d.list || d.records || []
      total.value = d.total || 0
      totalPages.value = d.pages || Math.ceil(total.value / pageSize) || 1
    }
  } catch (e) { /* handled by interceptor */ }
}

async function loadStats() {
  try {
    const res = await getChatStatisticsService()
    if (res.code === 0) stats.value = res.data || {}
  } catch (e) { /* ignore */ }
}

function search() {
  page.value = 1
  loadData()
}

function resetFilter() {
  filter.value = {
    contentType: '',
    keyword: '',
    isDeleted: null,
    startDate: '',
    endDate: '',
    chatType: '',
    groupId: ''
  }
  page.value = 1
  loadData()
}

function switchTab(key) {
  activeTab.value = key
  page.value = 1
  // 清除该 tab 不相关的筛选
  filter.value.chatType = ''
  filter.value.groupId = ''
  loadData()
}

async function deleteMessage(row) {
  try {
    await ElMessageBox.confirm(`确定删除消息 ${row.messageId} 吗？此操作仅软删除。`, '确认删除', { type: 'warning' })
  } catch { return }

  try {
    let res
    if (activeTab.value === 'world') res = await deleteWorldMessageService(row.messageId)
    else if (activeTab.value === 'private') res = await deletePrivateMessageService(row.messageId)
    else res = await deleteGroupMessageService(row.messageId)

    if (res.code === 0) {
      ElMessage.success('已删除')
      loadData()
      loadStats()
    } else {
      ElMessage.error(res.msg || '删除失败')
    }
  } catch (e) { ElMessage.error('操作失败') }
}

function previewMedia(row) {
  previewData.value = row
  previewVisible.value = true
}

function downloadFile(row) {
  const url = getDownloadUrl(row)
  if (url) window.open(url, '_blank')
}

function copyText(text) {
  if (!text) return
  navigator.clipboard?.writeText(String(text)).then(() => {
    ElMessage.success('已复制: ' + text)
  }).catch(() => {
    ElMessage.error('复制失败')
  })
}

onMounted(() => {
  loadData()
  loadStats()
})
</script>

<style scoped>
.chat-mgmt { font-size: 14px; }

/* 统计卡片 */
.stats-row { display: flex; gap: 16px; margin-bottom: 16px; }
.stat-card {
  flex: 1; background: #f5f7fa; border-radius: 8px; padding: 16px; text-align: center;
  border: 1px solid #e4e7ed;
}
.stat-value { font-size: 24px; font-weight: 700; color: #303133; }
.stat-label { font-size: 13px; color: #909399; margin-top: 4px; }

/* Tab */
.tab-bar { display: flex; gap: 0; margin-bottom: 12px; border-bottom: 2px solid #e4e7ed; }
.tab-bar button {
  padding: 8px 20px; border: none; background: none; cursor: pointer;
  font-size: 14px; color: #606266; border-bottom: 2px solid transparent; margin-bottom: -2px;
  transition: all 0.2s;
}
.tab-bar button:hover { color: #409eff; }
.tab-bar button.active { color: #409eff; border-bottom-color: #409eff; font-weight: 600; }

/* 筛选栏 */
.filter-bar {
  display: flex; gap: 8px; align-items: center; flex-wrap: wrap;
  margin-bottom: 12px; padding: 10px; background: #fafafa; border-radius: 6px;
}
.filter-bar select, .filter-input {
  padding: 6px 10px; border: 1px solid #dcdfe6; border-radius: 4px; font-size: 13px;
  background: #fff;
}
.filter-input { width: 160px; }
.filter-date { padding: 6px 8px; border: 1px solid #dcdfe6; border-radius: 4px; font-size: 13px; width: 130px; }
.date-sep { color: #909399; font-size: 13px; }
.btn-search, .btn-reset {
  padding: 6px 14px; border: none; border-radius: 4px; cursor: pointer; font-size: 13px;
}
.btn-search { background: #409eff; color: #fff; }
.btn-search:hover { background: #337ecc; }
.btn-reset { background: #f0f0f0; color: #606266; }
.btn-reset:hover { background: #e0e0e0; }

/* 表格 */
.table-wrap { overflow-x: auto; margin-bottom: 12px; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 8px 10px; border-bottom: 1px solid #ebeef5; text-align: left; font-size: 13px; }
th { background: #f5f7fa; color: #606266; font-weight: 600; white-space: nowrap; }
tr:hover td { background: #f5f7fa; }
tr.deleted td { opacity: 0.5; }
.empty-row { text-align: center; color: #c0c4cc; padding: 40px; }

.user-cell { display: flex; align-items: center; gap: 6px; }
.avatar-sm { width: 28px; height: 28px; border-radius: 50%; object-fit: cover; flex-shrink: 0; }
.user-name { white-space: nowrap; cursor: pointer; color: #409eff; transition: color 0.15s; }
.user-name:hover { color: #337ecc; text-decoration: underline; }
.mono { font-family: monospace; font-size: 12px; }
.time-cell { white-space: nowrap; font-size: 12px; color: #909399; }

.type-badge { display: inline-block; padding: 2px 8px; border-radius: 3px; font-size: 12px; }
.type-text { background: #e8f4fd; color: #409eff; }
.type-image { background: #fdf2e8; color: #e6a23c; }
.type-video { background: #fde8f0; color: #d63384; }
.type-file { background: #e8fde8; color: #67c23a; }
.type-audio { background: #f5e8fd; color: #9333ea; }
.type-system { background: #e8e8e8; color: #909399; }

.content-cell { display: flex; align-items: center; gap: 6px; }
.text-content { max-width: 200px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; display: inline-block; }
.media-tag { font-size: 12px; padding: 1px 6px; border-radius: 3px; }
.img-tag { background: #fdf2e8; color: #e6a23c; }
.video-tag { background: #fde8f0; color: #d63384; }
.file-tag { background: #e8fde8; color: #67c23a; }
.audio-tag { background: #f5e8fd; color: #9333ea; }
.filtered-badge { font-size: 11px; background: #f56c6c; color: #fff; padding: 1px 5px; border-radius: 3px; }

.status-normal { color: #67c23a; font-size: 12px; }
.status-deleted { color: #f56c6c; font-size: 12px; }

.actions-cell { display: flex; gap: 4px; flex-wrap: wrap; }
.btn-action {
  padding: 3px 9px; border: none; border-radius: 3px; cursor: pointer; font-size: 12px;
}
.btn-preview { background: #e8f4fd; color: #409eff; }
.btn-preview:hover { background: #d4e9fc; }
.btn-download { background: #e8fde8; color: #67c23a; }
.btn-download:hover { background: #d4fcd4; }
.btn-delete { background: #fef0f0; color: #f56c6c; }
.btn-delete:hover { background: #fcd4d4; }

/* 分页 */
.page-bar {
  display: flex; justify-content: center; align-items: center; gap: 16px;
  padding: 12px 0; color: #606266; font-size: 13px;
}
.page-bar button {
  padding: 6px 16px; border: 1px solid #dcdfe6; border-radius: 4px;
  background: #fff; cursor: pointer; font-size: 13px;
}
.page-bar button:hover:not(:disabled) { color: #409eff; border-color: #409eff; }
.page-bar button:disabled { opacity: 0.4; cursor: not-allowed; }

/* 预览弹窗 */
.preview-overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.7); z-index: 2000;
  display: flex; align-items: center; justify-content: center;
}
.preview-dialog {
  background: #fff; border-radius: 10px; max-width: 95vw; max-height: 95vh; overflow: auto;
  min-width: 500px; width: auto;
}
.preview-header {
  display: flex; justify-content: space-between; align-items: center;
  padding: 14px 20px; border-bottom: 1px solid #ebeef5; font-weight: 600; font-size: 16px;
}
.btn-close {
  background: none; border: none; font-size: 24px; cursor: pointer; color: #909399;
}
.btn-close:hover { color: #f56c6c; }
.preview-body { padding: 20px; text-align: center; }
.preview-img { max-width: 90vw; max-height: 85vh; object-fit: contain; }
.preview-video { width: 100%; max-width: 1200px; max-height: 80vh; min-height: 400px; background: #000; }
.preview-file-info { text-align: left; }
.preview-file-info p { margin: 8px 0; }
.btn-download-link {
  display: inline-block; margin-top: 12px; padding: 8px 20px;
  background: #409eff; color: #fff; border-radius: 4px; text-decoration: none;
}
</style>
