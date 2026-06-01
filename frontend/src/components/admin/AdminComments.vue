<template>
  <div class="admin-comments">
    <!-- 统计卡片 -->
    <div class="stats-row">
      <div class="stat-item">总计: <b>{{ stats.total || 0 }}</b></div>
      <div class="stat-item warn">待审: <b>{{ stats.pendingAudit || 0 }}</b></div>
      <div class="stat-item danger">被举报: <b>{{ stats.reported || 0 }}</b></div>
      <div class="stat-item info">置顶: <b>{{ stats.top || 0 }}</b></div>
      <div class="stat-item">隐藏: <b>{{ stats.hidden || 0 }}</b></div>
      <div class="stat-item">今日新增: <b>{{ stats.todayNew || 0 }}</b></div>
    </div>

    <!-- 筛选栏 -->
    <div class="filter-bar">
      <select v-model="filter.auditStatus">
        <option value="">全部审核状态</option>
        <option value="pending">待审</option>
        <option value="approved">已通过</option>
        <option value="rejected">已拒绝</option>
      </select>
      <select v-model="filter.status">
        <option value="">全部显示状态</option>
        <option value="active">正常</option>
        <option value="hidden">隐藏</option>
        <option value="deleted">已删除</option>
      </select>
      <input v-model="filter.keyword" placeholder="搜索评论内容..." @keyup.enter="loadComments" />
      <button @click="loadComments" class="btn-search">搜索</button>
      <button @click="loadStats" class="btn-refresh">刷新统计</button>
    </div>

    <!-- 评论列表 -->
    <table class="comment-table">
      <thead>
        <tr>
          <th style="width:50px">ID</th>
          <th style="width:60px">作品ID</th>
          <th style="width:160px">评论内容</th>
          <th style="width:100px">用户</th>
          <th style="width:70px">来源</th>
          <th style="width:70px">审核</th>
          <th style="width:70px">状态</th>
          <th style="width:80px">统计</th>
          <th style="width:130px">时间</th>
          <th style="width:200px">操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="c in comments" :key="c.id" :class="{ 'row-pending': c.auditStatus === 'pending' }">
          <td>{{ c.id }}</td>
          <td>{{ c.mediaId || '-' }}</td>
          <td class="content-cell" :title="c.content">{{ truncate(c.content, 30) }}</td>
          <td>{{ c.user?.username || c.userId || '-' }}</td>
          <td>
            <span class="source-tag" :class="c.mediaSource === 'submit_media' ? 'src-submit' : 'src-media'">
              {{ mediaSourceLabel(c.mediaSource) }}
            </span>
          </td>
          <td>
            <span :class="auditClass(c.auditStatus)">{{ auditLabel(c.auditStatus) }}</span>
          </td>
          <td>
            <span :class="c.status === 'active' ? 'text-green' : c.status === 'hidden' ? 'text-orange' : 'text-red'">
              {{ c.status === 'active' ? '正常' : c.status === 'hidden' ? '隐藏' : '已删' }}
            </span>
          </td>
          <td>
            <span>👍{{ c.likeCount || 0 }} 💬{{ c.replyCount || 0 }} 🚩{{ c.reportCount || 0 }}</span>
          </td>
          <td>{{ formatTime(c.createTime) }}</td>
          <td class="actions-cell">
            <button v-if="c.auditStatus === 'pending'" @click="audit(c.id, 'approved')" class="btn-approve">通过</button>
            <button v-if="c.auditStatus === 'pending'" @click="audit(c.id, 'rejected')" class="btn-reject">拒绝</button>
            <button @click="toggleTop(c)" class="btn-top">{{ c.isTop ? '取消置顶' : '置顶' }}</button>
            <button v-if="c.status === 'active'" @click="setStatus(c.id, 'hidden')" class="btn-hide">隐藏</button>
            <button v-if="c.status === 'hidden'" @click="setStatus(c.id, 'active')" class="btn-show">显示</button>
            <button @click="deleteComment(c.id)" class="btn-del">删除</button>
            <button v-if="c.reportCount > 0" @click="viewReports(c)" class="btn-reports">举报({{ c.reportCount }})</button>
          </td>
        </tr>
        <tr v-if="comments.length === 0">
          <td colspan="10" class="empty">暂无评论数据</td>
        </tr>
      </tbody>
    </table>

    <div class="page-bar">
      <button :disabled="page <= 1" @click="page--; loadComments()">上一页</button>
      <span>第 {{ page }} / {{ totalPages || 1 }} 页（共 {{ total }} 条）</span>
      <button :disabled="page >= totalPages" @click="page++; loadComments()">下一页</button>
    </div>

    <!-- 举报详情弹窗 -->
    <el-dialog v-model="showReports" title="举报记录" width="750px">
      <div v-if="reports.length" class="report-list">
        <div v-for="r in reports" :key="r.id" class="report-item" :class="{ 'report-pending': r.status === 'pending' }">
          <div class="report-header">
            <span class="report-id">#{{ r.id }}</span>
            <span class="report-reporter">举报人：{{ r.reporterName || r.reporterId }}</span>
            <span :class="r.status === 'pending' ? 'text-orange' : r.status === 'resolved' ? 'text-green' : 'text-red'">
              {{ r.status === 'pending' ? '待处理' : r.status === 'resolved' ? '已处理' : '已驳回' }}
            </span>
            <span class="report-time">{{ formatTime(r.createTime) }}</span>
          </div>
          <div class="report-body">
            <div class="report-reason"><b>举报原因：</b>{{ r.reason }}</div>
            <div v-if="r.commentContent" class="report-comment">
              <b>被举报评论：</b>"{{ r.commentContent }}"
              <span v-if="r.commentUserName"> — {{ r.commentUserName }}</span>
            </div>
          </div>
          <div class="report-actions" v-if="r.status === 'pending'">
            <button @click="resolveReport(r)" class="btn-approve">处理并删除评论</button>
            <button @click="dismissReport(r)" class="btn-dismiss">驳回举报</button>
          </div>
        </div>
      </div>
      <div v-else class="empty">暂无举报记录</div>
      <template #footer>
        <el-button @click="showReports = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/requests'

const comments = ref([])
const stats = ref({})
const reports = ref([])
const showReports = ref(false)
const page = ref(1)
const pageSize = 30
const total = ref(0)
const totalPages = ref(0)
const filter = ref({ auditStatus: '', status: '', keyword: '' })

const loadComments = async () => {
  try {
    const res = await request.get('/admin/comments', { params: { page: page.value, size: pageSize, ...filter.value } })
    if (res.code === 0) {
      const d = res.data || {}
      comments.value = d.comments || d.list || d.records || []
      total.value = d.total || 0
      totalPages.value = d.totalPages || 0
    }
  } catch (e) { /* ignore */ }
}

const loadStats = async () => {
  try {
    const res = await request.get('/admin/comments/statistics')
    if (res.code === 0) {
      const d = res.data || {}
      stats.value = {
        total: d.totalComments || d.total || 0,
        pendingAudit: d.pendingAudit || 0,
        reported: d.reported || 0,
        top: d.top || 0,
        hidden: d.hidden || 0,
        todayNew: d.todayNew || 0
      }
    }
  } catch (e) { /* ignore */ }
}

const audit = async (id, auditStatus, reason) => {
  if (auditStatus === 'rejected' && !reason) {
    try {
      const { value } = await ElMessageBox.prompt('请输入拒绝原因（必填）', '审核拒绝', {
        confirmButtonText: '确定', cancelButtonText: '取消',
        inputPlaceholder: '请输入拒绝原因...',
        inputValidator: (v) => v && v.trim() ? true : '拒绝原因不能为空'
      })
      reason = value.trim()
    } catch { return }
  }
  try {
    const params = { auditStatus }
    if (reason) params.auditReason = reason
    const res = await request.post(`/admin/comments/${id}/audit`, null, { params })
    if (res.code === 0) { ElMessage.success(auditStatus === 'approved' ? '已通过' : '已拒绝'); loadComments(); loadStats() }
    else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error('操作失败') }
}

const toggleTop = async (c) => {
  try {
    const newTop = !c.isTop
    const res = await request.post(`/admin/comments/${c.id}/top`, null, { params: { isTop: newTop } })
    if (res.code === 0) { c.isTop = newTop; ElMessage.success(newTop ? '已置顶' : '已取消置顶'); loadStats() }
    else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error('操作失败') }
}

const setStatus = async (id, status) => {
  try {
    const res = await request.post(`/admin/comments/${id}/status`, null, { params: { status } })
    if (res.code === 0) { ElMessage.success('操作成功'); loadComments(); loadStats() }
    else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error('操作失败') }
}

const deleteComment = async (id) => {
  try { await ElMessageBox.confirm('确定删除此评论？', '确认', { type: 'warning' }) } catch { return }
  try {
    const res = await request.delete(`/admin/comments/${id}`)
    if (res.code === 0) { ElMessage.success('已删除'); loadComments(); loadStats() }
  } catch (e) { ElMessage.error('操作失败') }
}

const viewReports = async (c) => {
  showReports.value = true
  reports.value = []
  try {
    const res = await request.get('/admin/comments/reports', { params: { targetType: 'comment', targetId: c.id } })
    if (res.code === 0) reports.value = Array.isArray(res.data) ? res.data : (res.data?.reports || res.data?.list || [])
    else reports.value = (res.data?.reports || res.data?.list || [])
  } catch (e) { /* ignore */ }
}

const resolveReport = async (r) => {
  try { await ElMessageBox.confirm('处理此举报并删除对应评论？', '确认处理', { type: 'warning' }) } catch { return }
  try {
    // 1. 删除被举报的评论
    await request.delete(`/admin/comments/${r.targetId}`)
    // 2. 标记举报为已处理
    const res = await request.post(`/admin/comments/reports/${r.id}/resolve`, null, { params: { handleResult: '评论已删除' } })
    if (res.code === 0) { ElMessage.success('举报已处理，评论已删除'); loadComments(); loadStats(); viewReportsCurrent() }
    else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error('操作失败') }
}

const dismissReport = async (r) => {
  try { await ElMessageBox.confirm('驳回此举报（不做处理）？', '确认驳回', { type: 'warning' }) } catch { return }
  try {
    const res = await request.post(`/admin/comments/reports/${r.id}/dismiss`, null, { params: { handleResult: '举报无效，已驳回' } })
    if (res.code === 0) { ElMessage.success('举报已驳回'); viewReportsCurrent() }
    else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error('操作失败') }
}

const viewReportsCurrent = () => {
  if (!showReports.value) return
  const res = request.get('/admin/comments/reports', { params: { targetType: 'comment' } })
  res.then(r => { if (r.code === 0) reports.value = Array.isArray(r.data) ? r.data : (r.data?.reports || []) }).catch(() => {})
}

const auditLabel = (s) => ({ pending: '待审', approved: '已通过', rejected: '已拒绝' }[s] || s)
const auditClass = (s) => ({ pending: 'text-orange', approved: 'text-green', rejected: 'text-red' }[s] || '')
const truncate = (s, n) => s && s.length > n ? s.substring(0, n) + '...' : (s || '')
const formatTime = (t) => t ? new Date(t).toLocaleString() : ''
const mediaSourceLabel = (s) => s === 'submit_media' ? '用户上传' : s === 'user_media' ? 'AI生成' : (s || '-')

onMounted(() => { loadComments(); loadStats() })
</script>

<style scoped>
.stats-row { display: flex; gap: 16px; flex-wrap: wrap; margin-bottom: 14px; }
.stat-item { padding: 6px 14px; border-radius: 8px; background: #f6f6f6; font-size: 13px; }
.stat-item.warn { background: #fff7e6; color: #d46b08; }
.stat-item.danger { background: #fff2f0; color: #ff4d4f; }
.stat-item.info { background: #e6f7ff; color: #1890ff; }

.filter-bar { display: flex; gap: 8px; margin-bottom: 12px; align-items: center; flex-wrap: wrap; }
.filter-bar select, .filter-bar input { padding: 6px 10px; border: 1px solid #d9d9d9; border-radius: 6px; font-size: 12px; }
.filter-bar input { width: 180px; }
.btn-search, .btn-refresh { padding: 6px 14px; border: none; border-radius: 6px; cursor: pointer; font-size: 12px; background: #1890ff; color: white; }
.btn-refresh { background: #52c41a; }

.comment-table { width: 100%; border-collapse: collapse; font-size: 12px; }
.comment-table th, .comment-table td { padding: 6px 8px; border: 1px solid #eee; text-align: center; }
.comment-table th { background: #fafafa; font-weight: 600; }
.comment-table .content-cell { text-align: left; max-width: 140px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.row-pending { background: #fffbe6; }

.actions-cell { display: flex; gap: 4px; flex-wrap: wrap; justify-content: center; }
.actions-cell button { padding: 3px 8px; border: none; border-radius: 4px; font-size: 11px; cursor: pointer; }
.btn-approve { background: #52c41a; color: white; }
.btn-reject { background: #ff4d4f; color: white; }
.btn-top { background: #722ed1; color: white; }
.btn-hide { background: #fa8c16; color: white; }
.btn-show { background: #1890ff; color: white; }
.btn-del { background: #999; color: white; }
.btn-reports { background: #ff4d4f; color: white; }

.text-green { color: #52c41a; font-weight: 600; }
.text-orange { color: #fa8c16; font-weight: 600; }
.text-red { color: #ff4d4f; font-weight: 600; }

.source-tag { padding: 1px 6px; border-radius: 4px; font-size: 11px; }
.src-media { background: #e6f7ff; color: #1890ff; }
.src-submit { background: #fff7e6; color: #d46b08; }

.page-bar { display: flex; gap: 10px; align-items: center; justify-content: center; margin-top: 14px; }
.page-bar button { padding: 6px 14px; border: 1px solid #d9d9d9; border-radius: 6px; background: white; cursor: pointer; }
.page-bar button:disabled { opacity: 0.4; cursor: not-allowed; }

.empty { text-align: center; color: #999; padding: 30px; }

/* 举报列表卡片样式 */
.report-list { max-height: 400px; overflow-y: auto; }
.report-item { border: 1px solid #eee; border-radius: 8px; padding: 12px; margin-bottom: 10px; }
.report-item.report-pending { border-color: #faad14; background: #fffbe6; }
.report-header { display: flex; gap: 16px; align-items: center; margin-bottom: 8px; font-size: 13px; }
.report-id { font-weight: 600; color: #666; }
.report-reporter { color: #1890ff; }
.report-time { color: #999; margin-left: auto; }
.report-body { font-size: 13px; line-height: 1.6; }
.report-reason { margin-bottom: 4px; }
.report-comment { padding: 6px 10px; background: #f5f5f5; border-radius: 4px; margin-top: 6px; color: #555; font-style: italic; }
.report-actions { margin-top: 10px; display: flex; gap: 8px; }
.btn-dismiss { padding: 3px 10px; border: 1px solid #d9d9d9; border-radius: 4px; background: white; color: #666; cursor: pointer; font-size: 12px; }
.btn-dismiss:hover { background: #f5f5f5; }
.text-gray { color: #999; font-size: 12px; }
</style>
