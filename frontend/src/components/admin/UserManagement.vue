<template>
  <div class="user-management">
    <!-- 管理标签页 -->
    <div class="management-tabs">
      <button :class="['tab-btn', { active: activeTab === 'users' }]" @click="activeTab = 'users'; resetFilters()">用户管理</button>
      <button :class="['tab-btn', { active: activeTab === 'groups' }]" @click="activeTab = 'groups'; resetGroupFilters()">群组管理</button>
    </div>

    <!-- ==================== 用户管理 ==================== -->
    <template v-if="activeTab === 'users'">

    <!-- 搜索和筛选区域 -->
    <div class="filter-bar">
      <div class="search-section">
        <input 
          type="text" 
          placeholder="搜索用户名、用户昵称或手机号和邮箱..." 
          v-model="searchParams.keyword"
          @keyup.enter="loadUsers"
        >
        <button @click="loadUsers" :disabled="loading">搜索</button>
        <button @click="resetFilters" class="secondary">重置</button>
      </div>
      
      <!-- 高级筛选 -->
      <div class="advanced-filters" v-if="showAdvancedFilters">
        <div class="filter-row">
          <div class="filter-group">
            <label>状态：</label>
            <select v-model="searchParams.status">
              <option value="">全部</option>
              <option value="active">正常</option>
              <option value="muted">禁言</option>
              <option value="banned">封禁</option>
              <option value="deleted">已注销</option>
            </select>
          </div>
          
          <div class="filter-group">
            <label>VIP类型：</label>
            <select v-model="searchParams.vipType">
              <option value="">全部</option>
              <option value="0">非VIP</option>
              <option value="1">月度VIP</option>
              <option value="2">季度VIP</option>
              <option value="3">年度VIP</option>
              <option value="4">终身VIP</option>
            </select>
          </div>
          
          <div class="filter-group">
            <label>等级范围：</label>
            <input type="number" v-model="searchParams.minLevel" placeholder="最小" min="1">
            <span> - </span>
            <input type="number" v-model="searchParams.maxLevel" placeholder="最大">
          </div>
        </div>
      </div>
      
      <button @click="showAdvancedFilters = !showAdvancedFilters" class="toggle-filters">
        {{ showAdvancedFilters ? '收起筛选' : '高级筛选' }}
      </button>
    </div>
    
    <!-- 用户表格 -->
    <div class="table-container">
      <table class="user-table">
        <thead>
          <tr>
            <th>ID</th>
            <th>用户名</th>
            <th>手机号</th>
            <th>VIP类型</th>
            <th>等级</th>
            <th>电力</th>
            <th>状态</th>
            <th>注册时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="user in userList" :key="user.id">
            <td>{{ user.id }}</td>
            <td>
              <span class="copyable" @click="copyText(user.username)" title="点击复制">
                {{ user.username }}
              </span>
            </td>
            <td>{{ user.phone }}</td>
            <td>
              <span :class="`vip-badge vip-${user.vipType}`">
                {{ getVipTypeName(user.vipType) }}
              </span>
              <span v-if="user.vipExpireTime" class="expire-time">
                {{ formatDate(user.vipExpireTime) }}
              </span>
            </td>
            <td>
              <span class="level-badge">Lv.{{ user.level }}</span>
              <span class="exp-info">{{ user.exp }}/{{ user.nextLevelExp }}</span>
            </td>
            <td>{{ user.coinBalance }}</td>
            <td>
              <span :class="`status-badge status-${user.status}`">
                {{ getStatusName(user.status) }}
              </span>
            </td>
            <td>{{ formatDate(user.createTime) }}</td>
            <td>
              <div class="action-buttons">
                <button @click="viewDetails(user.id)" class="btn-detail">详情</button>
                <template v-if="user.status !== 'deleted'">
                  <button v-if="user.status === 'muted'" @click="releaseMute(user)" class="btn-status btn-unmute">解除禁言</button>
                  <button v-else @click="openPenaltyDialog(user, 'mute')" class="btn-status btn-mute">禁言</button>
                  <button v-if="user.status === 'banned'" @click="releaseBan(user)" class="btn-status btn-unban">解除封禁</button>
                  <button v-else @click="openPenaltyDialog(user, 'ban')" class="btn-status btn-ban">封禁</button>
                </template>
                <div class="dropdown">
                  <button class="btn-more">更多</button>
                  <div class="dropdown-content">
                    <a @click="editVip(user)">修改VIP</a>
                    <a @click="adjustCoins(user)">调整电力</a>
                    <a @click="editLevel(user)">修改等级</a>
                  </div>
                </div>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      
      <!-- 加载状态 -->
      <div v-if="loading" class="loading-overlay">
        <div class="spinner"></div>
        <p>加载中...</p>
      </div>
      
      <!-- 空状态 -->
      <div v-if="!loading && userList.length === 0" class="empty-state">
        <p>暂无用户数据</p>
      </div>
    </div>
    
    <!-- 分页组件 -->
    <div class="pagination" v-if="pagination.total > 0">
      <button 
        :disabled="pagination.page === 1" 
        @click="changePage(pagination.page - 1)"
      >
        上一页
      </button>
      
      <span class="page-info">
        第 {{ pagination.page }} 页 / 共 {{ pagination.totalPages }} 页
        ({{ pagination.total }} 条记录)
      </span>
      
      <button 
        :disabled="pagination.page >= pagination.totalPages" 
        @click="changePage(pagination.page + 1)"
      >
        下一页
      </button>
      
      <div class="page-size">
        <label>每页显示：</label>
        <select v-model="pageSize" @change="changePageSize">
          <option value="10">10</option>
          <option value="20">20</option>
          <option value="50">50</option>
          <option value="100">100</option>
        </select>
      </div>
    </div>
    
    <!-- 用户详情模态框 -->
    <div v-if="showDetailModal" class="modal-overlay">
      <div class="modal-content">
        <div class="modal-header">
          <h3>用户详情</h3>
          <button @click="closeDetailModal" class="close-btn">×</button>
        </div>
        <div class="modal-body" v-if="currentUser">
          <div class="user-info-grid">
            <div class="info-item">
              <label>用户名：</label>
              <span>{{ currentUser.username || '未设置' }}</span>
            </div>
            <div class="info-item">
              <label>手机号：</label>
              <span>{{ currentUser.phone || '未绑定' }}</span>
            </div>
            <div class="info-item">
              <label>用户昵称：</label>
              <span>{{ currentUser.nickname }}</span>
            </div>
            <div class="info-item">
              <label>上传作品数：</label>
              <span>{{ currentUser.uploadCount }}</span>
            </div>
            <div class="info-item">
              <label>获得点赞数：</label>
              <span>{{ currentUser.likedCount }}</span>
            </div>
            <div class="info-item">
              <label>邮箱：</label>
              <span>{{ currentUser.email || '未绑定' }}</span>
            </div>
            <div class="info-item">
              <label>粉丝数：</label>
              <span :class="`vip-status vip-${currentUser.vipType}`">
                {{ currentUser.followerCount }}
              </span>
            </div>
            <div class="info-item">
              <label>最后登录时间：</label>
              <span>{{ currentUser.lastLoginTime ? formatDate(currentUser.lastLoginTime) : '从未登录' }}</span>
            </div>
            <div class="info-item">
              <label>登录总天数：</label>
              <span>{{ currentUser.totalLoginDays }}</span>
            </div>
            <div class="info-item">
              <label>注册地：</label>
              <span :class="`status-badge status-${currentUser.status}`">
                {{ cl(currentUser.registerLocation) || '未绑定' }}
              </span>
            </div>
            <div class="info-item">
              <label>最后登录地：</label>
              <span>{{ cl(currentUser.lastLoginLocation) || '未登录' }}</span>
            </div>
            <div class="info-item">
              <label>注册源：</label>
              <span>{{ currentUser.registerSource || '未绑定' }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <!-- VIP设置模态框 -->
    <div v-if="showVipModal" class="modal-overlay">
      <div class="modal-content">
        <div class="modal-header">
          <h3>设置VIP - {{ vipUser?.username }}</h3>
          <button @click="closeVipModal" class="close-btn">×</button>
        </div>
        <div class="modal-body">
          <div class="form-group">
            <label>VIP类型：</label>
            <select v-model="vipForm.vipType" @change="onVipTypeChange">
              <option value="0">非VIP</option>
              <option value="1">月度VIP</option>
              <option value="2">季度VIP</option>
              <option value="3">年度VIP</option>
              <option value="4">终身VIP</option>
            </select>
          </div>

          <div class="form-group" v-if="vipForm.vipType > 0 && vipForm.vipType < 4">
            <label>有效期（天）：</label>
            <input
              type="number"
              v-model="vipForm.days"
              min="1"
              max="3650"
              placeholder="留空使用默认时长"
            >
            <small>提示：月度VIP默认30天，季度VIP90天，年度VIP365天</small>
          </div>

          <div class="modal-footer">
            <button @click="saveVip" :disabled="saving">确认设置</button>
            <button @click="closeVipModal" class="secondary">取消</button>
          </div>
        </div>
      </div>
    </div>

    <!-- 禁言/封禁弹窗 -->
    <div v-if="showPenaltyModal" class="modal-overlay">
      <div class="modal-content penalty-modal">
        <div class="modal-header">
          <h3>{{ penaltyMode === 'mute' ? '禁言用户' : '封禁用户' }} - {{ penaltyUser?.username }}</h3>
          <button @click="closePenaltyModal" class="close-btn">×</button>
        </div>
        <div class="modal-body">
          <div class="form-group">
            <label>{{ penaltyMode === 'mute' ? '禁言' : '封禁' }}原因：</label>
            <textarea
              v-model="penaltyForm.reason"
              rows="3"
              :placeholder="penaltyMode === 'mute' ? '请输入禁言原因（如：发布违规内容）' : '请输入封禁原因（如：严重违规）'"
            ></textarea>
          </div>
          <div class="form-group">
            <label>时长（小时）：</label>
            <input
              type="number"
              v-model="penaltyForm.durationHours"
              min="1"
              max="8760"
              placeholder="小时数"
            >
            <small>{{ penaltyMode === 'ban' ? '输入 0 表示永久封禁。' : '' }}常用：1小时、24小时、72小时（3天）、168小时（7天）、720小时（30天）</small>
          </div>
          <div class="modal-footer">
            <button @click="confirmPenalty" :disabled="saving" class="btn-danger">
              {{ saving ? '处理中...' : (penaltyMode === 'mute' ? '确认禁言' : '确认封禁') }}
            </button>
            <button @click="closePenaltyModal" class="secondary">取消</button>
          </div>
        </div>
      </div>
    </div>

    </template>

    <!-- ==================== 群组管理 ==================== -->
    <template v-if="activeTab === 'groups'">
      <div class="filter-bar">
        <div class="search-section">
          <input type="text" placeholder="搜索群名、群ID或群主用户名..." v-model="groupSearchParams.keyword" @keyup.enter="loadGroups">
          <button @click="loadGroups" :disabled="groupLoading">搜索</button>
          <button @click="resetGroupFilters" class="secondary">重置</button>
        </div>
        <div class="advanced-filters" v-if="showGroupFilters">
          <div class="filter-row">
            <div class="filter-group">
              <label>状态：</label>
              <select v-model="groupSearchParams.status">
                <option value="">全部</option>
                <option value="active">正常</option>
                <option value="dissolved">已解散</option>
              </select>
            </div>
            <div class="filter-group">
              <label>加入方式：</label>
              <select v-model="groupSearchParams.joinPermission">
                <option value="">全部</option>
                <option value="anyone">自由加入</option>
                <option value="approval">需审核</option>
                <option value="invite">仅邀请</option>
              </select>
            </div>
          </div>
        </div>
        <button @click="showGroupFilters = !showGroupFilters" class="toggle-filters">
          {{ showGroupFilters ? '收起筛选' : '高级筛选' }}
        </button>
      </div>

      <div class="table-container">
        <table class="user-table">
          <thead>
            <tr>
              <th>群ID</th>
              <th>群名称</th>
              <th>群主ID</th>
              <th>成员数</th>
              <th>上限</th>
              <th>加入方式</th>
              <th>状态</th>
              <th>创建时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="group in groupList" :key="group.groupId">
              <td>
                <span class="copyable" @click="copyText(group.groupId)" title="点击复制群ID">{{ group.groupId.substring(0, 8) }}...</span>
              </td>
              <td>
                <span class="copyable" @click="copyText(group.name)" title="点击复制群名">{{ group.name }}</span>
              </td>
              <td>{{ group.ownerId }}</td>
              <td>{{ group.currentMembers }}</td>
              <td>{{ group.maxMembers }}</td>
              <td>{{ joinPermLabel(group.joinPermission) }}</td>
              <td>
                <span :class="['status-badge', group.isDissolved ? 'status-banned' : 'status-active']">
                  {{ group.isDissolved ? '已解散' : '正常' }}
                </span>
              </td>
              <td>{{ formatDate(group.createTime) }}</td>
              <td>
                <div class="action-buttons">
                  <button @click="viewGroupDetail(group.groupId)" class="btn-detail">详情</button>
                  <button @click="openGroupEdit(group)" class="btn-status btn-mute" v-if="!group.isDissolved">编辑</button>
                  <button @click="confirmDissolveGroup(group)" class="btn-status btn-ban" v-if="!group.isDissolved">解散</button>
                  <button @click="confirmRestoreGroup(group)" class="btn-status btn-unmute" v-if="group.isDissolved">恢复</button>
                  <button @click="confirmDeleteGroupPermanent(group)" class="btn-status btn-ban" v-if="group.isDissolved">删除</button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>

        <div v-if="groupLoading" class="loading-overlay">
          <div class="spinner"></div>
          <p>加载中...</p>
        </div>
        <div v-if="!groupLoading && groupList.length === 0" class="empty-state">
          <p>暂无群组数据</p>
        </div>
      </div>

      <div class="pagination" v-if="groupPagination.total > 0">
        <button :disabled="groupPagination.page === 1" @click="changeGroupPage(groupPagination.page - 1)">上一页</button>
        <span class="page-info">第 {{ groupPagination.page }} 页 / 共 {{ groupPagination.totalPages }} 页 ({{ groupPagination.total }} 条记录)</span>
        <button :disabled="groupPagination.page >= groupPagination.totalPages" @click="changeGroupPage(groupPagination.page + 1)">下一页</button>
        <div class="page-size">
          <label>每页显示：</label>
          <select v-model="groupPageSize" @change="changeGroupPageSize">
            <option value="10">10</option>
            <option value="20">20</option>
            <option value="50">50</option>
            <option value="100">100</option>
          </select>
        </div>
      </div>

      <!-- 群组详情模态框 -->
      <div v-if="showGroupDetailModal" class="modal-overlay">
        <div class="modal-content">
          <div class="modal-header">
            <h3>群组详情</h3>
            <button @click="showGroupDetailModal = false" class="close-btn">×</button>
          </div>
          <div class="modal-body" v-if="currentGroupDetail">
            <div class="user-info-grid">
              <div class="info-item"><label>群ID：</label><span class="copyable" @click="copyText(currentGroupDetail.groupId)">{{ currentGroupDetail.groupId }}</span></div>
              <div class="info-item"><label>群名称：</label><span class="copyable" @click="copyText(currentGroupDetail.name)">{{ currentGroupDetail.name }}</span></div>
              <div class="info-item"><label>群主ID：</label><span>{{ currentGroupDetail.ownerId }}</span></div>
              <div class="info-item"><label>成员数：</label><span>{{ currentGroupDetail.currentMembers }} / {{ currentGroupDetail.maxMembers }}</span></div>
              <div class="info-item"><label>加入方式：</label><span>{{ joinPermLabel(currentGroupDetail.joinPermission) }}</span></div>
              <div class="info-item"><label>状态：</label><span :class="['status-badge', currentGroupDetail.isDissolved ? 'status-banned' : 'status-active']">{{ currentGroupDetail.isDissolved ? '已解散' : '正常' }}</span></div>
              <div class="info-item"><label>全员禁言：</label><span>{{ currentGroupDetail.isMutedAll ? '是' : '否' }}</span></div>
              <div class="info-item"><label>描述：</label><span>{{ currentGroupDetail.description || '无' }}</span></div>
              <div class="info-item"><label>创建时间：</label><span>{{ formatDate(currentGroupDetail.createTime) }}</span></div>
            </div>
          </div>
        </div>
      </div>

      <!-- 群组编辑模态框 -->
      <div v-if="showGroupEditModal" class="modal-overlay">
        <div class="modal-content">
          <div class="modal-header">
            <h3>编辑群组 - {{ editingGroup?.name }}</h3>
            <button @click="showGroupEditModal = false" class="close-btn">×</button>
          </div>
          <div class="modal-body">
            <div class="form-group">
              <label>群名称：</label>
              <input v-model="groupEditForm.name" maxlength="50">
            </div>
            <div class="form-group">
              <label>描述：</label>
              <textarea v-model="groupEditForm.description" rows="3" maxlength="500"></textarea>
            </div>
            <div class="form-group">
              <label>最大成员数：</label>
              <input type="number" v-model.number="groupEditForm.maxMembers" min="1" max="500">
            </div>
            <div class="form-group">
              <label>加入方式：</label>
              <select v-model="groupEditForm.joinPermission">
                <option value="anyone">自由加入</option>
                <option value="approval">需审核</option>
                <option value="invite">仅邀请</option>
              </select>
            </div>
            <div class="form-group">
              <label>全员禁言：</label>
              <select v-model="groupEditForm.isMutedAll">
                <option :value="false">否</option>
                <option :value="true">是</option>
              </select>
            </div>
            <div class="modal-footer">
              <button @click="saveGroupEdit" :disabled="groupSaving">{{ groupSaving ? '保存中...' : '保存' }}</button>
              <button @click="showGroupEditModal = false" class="secondary">取消</button>
            </div>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive, computed, watch } from 'vue'
import {
  getUserListService,
  getUserDetailService,
  updateUserStatusService,
  updateUserVipService,
  updateUserCoinsService,
  updateUserLevelService,
  getAdminGroupListService,
  getAdminGroupDetailService,
  updateAdminGroupService,
  deleteAdminGroupService,
  restoreAdminGroupService,
  deleteAdminGroupPermanentService
} from '@/api/adminUser'
import { searchUserByEs } from '@/api/esSearch'
import {
  adminSetMute,
  adminSetBan,
  adminReleaseMute,
  adminReleaseBan
} from '@/api/userSetting'
import { toChineseLocation } from '@/utils/locationMap'
import { ElMessage, ElMessageBox } from 'element-plus'

const cl = (loc) => toChineseLocation(loc)

// 管理标签页
const activeTab = ref('users')

// 一键复制
const copyText = async (text) => {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制: ' + text)
  } catch {
    // fallback
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.style.position = 'fixed'; textarea.style.opacity = '0'
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
    ElMessage.success('已复制: ' + text)
  }
}

// 响应式数据
const userList = ref([]) // 用户列表数据
const loading = ref(false) // 加载状态
const showAdvancedFilters = ref(false) // 是否显示高级筛选
const showDetailModal = ref(false) // 详情模态框显示状态
const showVipModal = ref(false) // VIP设置模态框显示状态
const currentUser = ref(null) // 当前查看的用户详情
const vipUser = ref(null) // 正在设置VIP的用户
const saving = ref(false) // 保存状态

// 禁言/封禁弹窗状态
const showPenaltyModal = ref(false)
const penaltyMode = ref('mute') // 'mute' | 'ban'
const penaltyUser = ref(null)
const penaltyForm = reactive({
  reason: '',
  durationHours: 24
})

// 分页和筛选参数
const searchParams = reactive({
  keyword: '',
  status: '',
  vipType: '',
  minLevel: '',
  maxLevel: ''
})

const pagination = reactive({
  page: 1,
  size: 20,
  total: 0,
  totalPages: 0
})

const pageSize = ref(20)

// 初始化VIP表单
const vipForm = reactive({
  vipType: 0,
  days: null
})

// 页面加载时获取用户列表
onMounted(() => {
  loadUsers()
})

/**
 * 加载用户列表数据
 */
const loadUsers = async () => {
  try {
    loading.value = true

    // 有关键词时优先使用 ES 搜索
    if (searchParams.keyword?.trim()) {
      try {
        const esRes = await searchUserByEs({
          keyword: searchParams.keyword.trim(),
          status: searchParams.status || null,
          vipType: searchParams.vipType || null,
          minLevel: searchParams.minLevel || null,
          maxLevel: searchParams.maxLevel || null,
          pageNum: pagination.page,
          pageSize: pageSize.value
        })
        if (esRes.code === 0 && esRes.data?.hits) {
          userList.value = esRes.data.hits.map(hit => {
            const u = hit.content || hit
            return {
              ...u,
              _highlightUsername: hit.highlights?.username || null,
              _highlightNickname: hit.highlights?.nickname || null,
              _highlightPhone: hit.highlights?.phone || null,
              _highlightEmail: hit.highlights?.email || null,
              _score: hit.score
            }
          })
          pagination.total = esRes.data.totalHits || 0
          pagination.totalPages = esRes.data.totalPages || 0
          return
        }
      } catch (esErr) {
        console.warn('ES 用户搜索失败，回退:', esErr)
      }
    }

    // MySQL fallback
    const params = {
      keyword: searchParams.keyword || undefined,
      status: searchParams.status || undefined,
      vipType: searchParams.vipType || undefined,
      minLevel: searchParams.minLevel || undefined,
      maxLevel: searchParams.maxLevel || undefined,
      page: pagination.page,
      size: pageSize.value
    }

    // 移除空值参数
    Object.keys(params).forEach(key => {
      if (params[key] === '' || params[key] === null || params[key] === undefined) {
        delete params[key]
      }
    })

    const response = await getUserListService(params)
    if (response.code === 0) {
      userList.value = response.data.users || []
      pagination.total = response.data.total || 0
      pagination.totalPages = Math.ceil(pagination.total / pageSize.value)
    } else {
      console.error('加载用户列表失败:', response.message)
    }
  } catch (error) {
    console.error('加载用户列表异常:', error)
  } finally {
    loading.value = false
  }
}

/**
 * 重置筛选条件
 */
const resetFilters = () => {
  searchParams.keyword = ''
  searchParams.status = ''
  searchParams.vipType = ''
  searchParams.minLevel = ''
  searchParams.maxLevel = ''
  pagination.page = 1
  loadUsers()
}

/**
 * 切换分页
 * @param {number} page - 目标页码
 */
const changePage = (page) => {
  if (page < 1 || page > pagination.totalPages) return
  pagination.page = page
  loadUsers()
}

/**
 * 修改每页显示数量
 */
const changePageSize = () => {
  pagination.page = 1
  pagination.size = pageSize.value
  loadUsers()
}

/**
 * 查看用户详情
 * @param {number} userId - 用户ID
 */
const viewDetails = async (userId) => {
  try {
    const response = await getUserDetailService(userId)
    if (response.code === 0) {
      currentUser.value = response.data
      showDetailModal.value = true
    }
  } catch (error) {
    console.error('获取用户详情失败:', error)
  }
}

// ==================== 禁言/封禁相关 ====================

/**
 * 打开禁言/封禁弹窗
 * @param {Object} user - 用户对象
 * @param {string} mode - 'mute' | 'ban'
 */
const openPenaltyDialog = (user, mode) => {
  penaltyUser.value = user
  penaltyMode.value = mode
  penaltyForm.reason = ''
  penaltyForm.durationHours = mode === 'mute' ? 24 : 0
  showPenaltyModal.value = true
}

/** 关闭禁言/封禁弹窗 */
const closePenaltyModal = () => {
  showPenaltyModal.value = false
  penaltyUser.value = null
}

/** 确认禁言或封禁 */
const confirmPenalty = async () => {
  if (!penaltyForm.reason.trim()) {
    ElMessage.warning('请填写原因')
    return
  }
  const dur = parseInt(penaltyForm.durationHours)
  if (isNaN(dur) || dur < 0) {
    ElMessage.warning('请输入有效的时长（小时），封禁时0表示永久')
    return
  }

  try {
    saving.value = true
    const userId = penaltyUser.value.id
    const data = { reason: penaltyForm.reason.trim(), durationHours: dur }

    let response
    if (penaltyMode.value === 'mute') {
      response = await adminSetMute(userId, data)
    } else {
      response = await adminSetBan(userId, data)
    }

    if (response.code === 0) {
      penaltyUser.value.status = penaltyMode.value === 'mute' ? 'muted' : 'banned'
      ElMessage.success(response.msg || response.data || (penaltyMode.value === 'mute' ? '禁言成功' : '封禁成功'))
      closePenaltyModal()
    } else {
      ElMessage.error(response.msg || '操作失败')
    }
  } catch (error) {
    console.error('操作失败:', error)
    ElMessage.error(error?.message || '操作失败，请重试')
  } finally {
    saving.value = false
  }
}

/** 解除禁言 */
const releaseMute = async (user) => {
  try {
    await ElMessageBox.confirm(
      `确定要解除用户「${user.username}」的禁言吗？`,
      '解除禁言',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }

  try {
    const response = await adminReleaseMute(user.id)
    if (response.code === 0) {
      user.status = user.status === 'banned' ? 'banned' : 'active'
      ElMessage.success('禁言已解除')
      loadUsers()
    } else {
      ElMessage.error(response.msg || '操作失败')
    }
  } catch (error) {
    console.error('解除禁言失败:', error)
    ElMessage.error(error?.message || '操作失败')
  }
}

/** 解除封禁 */
const releaseBan = async (user) => {
  try {
    await ElMessageBox.confirm(
      `确定要解除用户「${user.username}」的封禁吗？`,
      '解除封禁',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }

  try {
    const response = await adminReleaseBan(user.id)
    if (response.code === 0) {
      user.status = user.status === 'muted' ? 'muted' : 'active'
      ElMessage.success('封禁已解除')
      loadUsers()
    } else {
      ElMessage.error(response.msg || '操作失败')
    }
  } catch (error) {
    console.error('解除封禁失败:', error)
    ElMessage.error(error?.message || '操作失败')
  }
}

/**
 * 打开VIP设置模态框
 * @param {Object} user - 用户对象
 */
const editVip = (user) => {
  vipUser.value = user
  vipForm.vipType = user.vipType
  vipForm.days = null
  showVipModal.value = true
}

/**
 * VIP类型变更处理
 */
const onVipTypeChange = () => {
  if (vipForm.vipType == 0 || vipForm.vipType == 4) {
    vipForm.days = null
  }
}

/**
 * 保存VIP设置
 */
const saveVip = async () => {
  try {
    saving.value = true
    const response = await updateUserVipService(
      vipUser.value.id, 
      vipForm.vipType, 
      vipForm.days
    )
    
    if (response.code === 0) {
      const user = userList.value.find(u => u.id === vipUser.value.id)
      if (user) { user.vipType = vipForm.vipType }
      closeVipModal()
      ElMessage.success(response.msg || response.message || 'VIP设置成功')
    } else {
      ElMessage.error(response.msg || response.message || '设置失败')
    }
  } catch (error) {
    console.error('设置VIP失败:', error)
    ElMessage.error('设置失败，请重试')
  } finally {
    saving.value = false
  }
}

/**
 * 调整用户电力
 * @param {Object} user - 用户对象
 */
const adjustCoins = async (user) => {
  try {
    const { value: amountStr } = await ElMessageBox.prompt(
      `当前电力: ${user.coinBalance}`, '调整电力',
      { confirmButtonText: '下一步', cancelButtonText: '取消', inputValue: '0' }
    )
    if (!amountStr) return
    const numAmount = parseInt(amountStr)
    if (isNaN(numAmount)) { ElMessage.warning('请输入有效的数字'); return }

    const { value: reason } = await ElMessageBox.prompt(
      '请输入调整原因', '调整电力',
      { confirmButtonText: '确认', cancelButtonText: '取消', inputValue: '管理员调整' }
    )
    if (reason === undefined) return

    const response = await updateUserCoinsService(user.id, numAmount, reason)
    if (response.code === 0) {
      user.coinBalance += numAmount
      ElMessage.success(response.msg || response.message || '电力调整成功')
    } else {
      ElMessage.error(response.msg || response.message || '调整失败')
    }
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    console.error('调整电力失败:', error)
    ElMessage.error('操作失败，请重试')
  }
}

/**
 * 修改用户等级
 * @param {Object} user - 用户对象
 */
const editLevel = async (user) => {
  try {
    const { value: levelStr } = await ElMessageBox.prompt(
      `当前等级: Lv.${user.level}`, '修改等级',
      { confirmButtonText: '下一步', cancelButtonText: '取消', inputValue: String(user.level) }
    )
    if (!levelStr) return
    const numLevel = parseInt(levelStr)
    if (isNaN(numLevel) || numLevel < 1) { ElMessage.warning('请输入有效的等级'); return }

    const { value: expStr } = await ElMessageBox.prompt(
      `当前经验: ${user.exp}`, '修改经验',
      { confirmButtonText: '确认', cancelButtonText: '取消', inputValue: String(user.exp) }
    )
    if (!expStr) return
    const numExp = parseInt(expStr)
    if (isNaN(numExp) || numExp < 0) { ElMessage.warning('请输入有效的经验值'); return }

    const response = await updateUserLevelService(user.id, numLevel, numExp)
    if (response.code === 0) {
      user.level = numLevel
      user.exp = numExp
      ElMessage.success(response.msg || response.message || '等级修改成功')
    } else {
      ElMessage.error(response.msg || response.message || '修改失败')
    }
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    console.error('修改等级失败:', error)
    ElMessage.error('操作失败，请重试')
  }
}

/**
 * 关闭详情模态框
 */
const closeDetailModal = () => {
  showDetailModal.value = false
  currentUser.value = null
}

/**
 * 关闭VIP模态框
 */
const closeVipModal = () => {
  showVipModal.value = false
  vipUser.value = null
  vipForm.vipType = 0
  vipForm.days = null
}

/**
 * 获取VIP类型名称
 * @param {number} vipType - VIP类型代码
 * @returns {string} VIP类型名称
 */
const getVipTypeName = (vipType) => {
  const names = {
    0: '非VIP',
    1: '月度VIP',
    2: '季度VIP',
    3: '年度VIP',
    4: '终身VIP'
  }
  return names[vipType] || '未知'
}

/**
 * 获取状态名称
 * @param {string} status - 状态代码
 * @returns {string} 状态名称
 */
const getStatusName = (status) => {
  const names = {
    active: '正常',
    muted: '禁言',
    banned: '封禁',
    deleted: '已注销'
  }
  return names[status] || '未知'
}

// ==================== 群组管理 ====================

const groupList = ref([])
const groupLoading = ref(false)
const showGroupFilters = ref(false)
const showGroupDetailModal = ref(false)
const showGroupEditModal = ref(false)
const currentGroupDetail = ref(null)
const editingGroup = ref(null)
const groupSaving = ref(false)

const groupSearchParams = reactive({
  keyword: '',
  status: '',
  joinPermission: ''
})

const groupPagination = reactive({
  page: 1,
  size: 20,
  total: 0,
  totalPages: 0
})

const groupPageSize = ref(20)

const groupEditForm = reactive({
  name: '',
  description: '',
  maxMembers: 200,
  joinPermission: 'anyone',
  isMutedAll: false
})

const joinPermLabel = (perm) => {
  const map = { anyone: '自由加入', approval: '需审核', invite: '仅邀请' }
  return map[perm] || perm
}

const loadGroups = async () => {
  try {
    groupLoading.value = true
    const res = await getAdminGroupListService({
      page: groupPagination.page,
      size: groupPageSize.value,
      keyword: groupSearchParams.keyword,
      status: groupSearchParams.status,
      joinPermission: groupSearchParams.joinPermission
    })
    if (res.code === 0) {
      groupList.value = res.data.groups || []
      groupPagination.total = res.data.total || 0
      groupPagination.totalPages = res.data.totalPages || 0
    }
  } catch (e) {
    console.error('加载群组列表失败:', e)
  } finally {
    groupLoading.value = false
  }
}

const resetGroupFilters = () => {
  groupSearchParams.keyword = ''
  groupSearchParams.status = ''
  groupSearchParams.joinPermission = ''
  groupPagination.page = 1
  loadGroups()
}

const changeGroupPage = (page) => {
  if (page < 1 || page > groupPagination.totalPages) return
  groupPagination.page = page
  loadGroups()
}

const changeGroupPageSize = () => {
  groupPagination.page = 1
  loadGroups()
}

const viewGroupDetail = async (groupId) => {
  try {
    const res = await getAdminGroupDetailService(groupId)
    if (res.code === 0) {
      currentGroupDetail.value = res.data
      showGroupDetailModal.value = true
    }
  } catch (e) {
    console.error('获取群组详情失败:', e)
  }
}

const openGroupEdit = (group) => {
  editingGroup.value = group
  groupEditForm.name = group.name || ''
  groupEditForm.description = group.description || ''
  groupEditForm.maxMembers = group.maxMembers || 200
  groupEditForm.joinPermission = group.joinPermission || 'anyone'
  groupEditForm.isMutedAll = group.isMutedAll || false
  showGroupEditModal.value = true
}

const saveGroupEdit = async () => {
  if (!editingGroup.value) return
  try {
    groupSaving.value = true
    const res = await updateAdminGroupService(editingGroup.value.groupId, {
      name: groupEditForm.name,
      description: groupEditForm.description,
      maxMembers: groupEditForm.maxMembers,
      joinPermission: groupEditForm.joinPermission,
      isMutedAll: groupEditForm.isMutedAll
    })
    if (res.code === 0) {
      ElMessage.success('群组信息已更新')
      showGroupEditModal.value = false
      loadGroups()
    } else {
      ElMessage.error(res.msg || '更新失败')
    }
  } catch (e) {
    console.error('更新群组失败:', e)
    ElMessage.error('操作失败')
  } finally {
    groupSaving.value = false
  }
}

const confirmDissolveGroup = async (group) => {
  try {
    await ElMessageBox.confirm(
      `确定要解散群组「${group.name}」吗？解散后所有成员将无法发送消息。`,
      '解散群组',
      { confirmButtonText: '确定解散', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    const res = await deleteAdminGroupService(group.groupId)
    if (res.code === 0) {
      ElMessage.success('群组已解散')
      loadGroups()
    } else {
      ElMessage.error(res.msg || '操作失败')
    }
  } catch (e) {
    console.error('解散群组失败:', e)
    ElMessage.error('操作失败')
  }
}

const confirmRestoreGroup = async (group) => {
  try {
    await ElMessageBox.confirm(
      `确定要恢复群组「${group.name}」吗？恢复后成员可重新发送消息。`,
      '恢复群组',
      { confirmButtonText: '确定恢复', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    const res = await restoreAdminGroupService(group.groupId)
    if (res.code === 0) {
      ElMessage.success('群组已恢复')
      loadGroups()
    } else {
      ElMessage.error(res.msg || '操作失败')
    }
  } catch (e) {
    console.error('恢复群组失败:', e)
    ElMessage.error('操作失败')
  }
}

const confirmDeleteGroupPermanent = async (group) => {
  try {
    await ElMessageBox.confirm(
      `确定要永久删除群组「${group.name}」吗？此操作将删除该群组及所有成员数据，不可恢复！`,
      '永久删除群组',
      { confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'error' }
    )
  } catch {
    return
  }
  try {
    const res = await deleteAdminGroupPermanentService(group.groupId)
    if (res.code === 0) {
      ElMessage.success('群组已永久删除')
      loadGroups()
    } else {
      ElMessage.error(res.msg || '操作失败')
    }
  } catch (e) {
    console.error('永久删除群组失败:', e)
    ElMessage.error('操作失败')
  }
}

// 切换到群组管理时自动加载
const initGroupTab = () => {
  if (activeTab.value === 'groups' && groupList.value.length === 0) {
    loadGroups()
  }
}

/**
 * 格式化日期时间
 * @param {string|Date} date - 日期
 * @returns {string} 格式化后的日期
 */
const formatDate = (date) => {
  if (!date) return '--'
  const d = new Date(date)
  return d.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// 切换标签页时加载对应数据
watch(activeTab, (tab) => {
  if (tab === 'groups' && groupList.value.length === 0) {
    loadGroups()
  }
})
</script>

<style scoped>
.user-management {
  padding: 20px;
  background: #f5f7fa;
  min-height: 100vh;
}

/* 标签页样式 */
.management-tabs {
  display: flex;
  gap: 0;
  margin-bottom: 20px;
  background: white;
  border-radius: 8px;
  padding: 4px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.tab-btn {
  flex: 1;
  padding: 10px 20px;
  border: none;
  background: transparent;
  color: #666;
  font-size: 15px;
  font-weight: 500;
  cursor: pointer;
  border-radius: 6px;
  transition: all 0.2s;
}

.tab-btn:hover {
  color: #1890ff;
  background: #f0f5ff;
}

.tab-btn.active {
  background: #1890ff;
  color: white;
}

/* 可复制文本样式 */
.copyable {
  cursor: pointer;
  transition: all 0.15s;
  border-bottom: 1px dashed transparent;
}

.copyable:hover {
  color: #1890ff;
  border-bottom-color: #1890ff;
}

/* 筛选栏样式 */
.filter-bar {
  background: white;
  padding: 20px;
  border-radius: 8px;
  margin-bottom: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.search-section {
  display: flex;
  gap: 10px;
  margin-bottom: 15px;
}

.search-section input {
  flex: 1;
  padding: 8px 12px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 14px;
}

.search-section button {
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
}

.search-section button:first-of-type {
  background: #1890ff;
  color: white;
}

.search-section button.secondary {
  background: #f5f5f5;
  color: #666;
}

/* 高级筛选 */
.advanced-filters {
  padding: 15px;
  background: #fafafa;
  border-radius: 4px;
  margin-bottom: 10px;
}

.filter-row {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
}

.filter-group {
  display: flex;
  align-items: center;
  gap: 8px;
}

.filter-group label {
  font-size: 14px;
  color: #666;
  white-space: nowrap;
}

.filter-group select,
.filter-group input {
  padding: 6px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 14px;
}

.filter-group input {
  width: 80px;
}

.toggle-filters {
  background: none;
  border: none;
  color: #1890ff;
  cursor: pointer;
  font-size: 14px;
  padding: 5px 0;
}

/* 操作栏 */
.action-bar {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
}

.action-bar button {
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
}



/* 表格样式 */
.table-container {
  background: white;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  position: relative;
  min-height: 300px;
}

.user-table {
  width: 100%;
  border-collapse: collapse;
}

.user-table th,
.user-table td {
  padding: 12px;
  text-align: left;
  border-bottom: 1px solid #eee;
  font-size: 14px;
}

.user-table th {
  background: #fafafa;
  font-weight: 600;
  color: #666;
}

.user-table tbody tr:hover {
  background: #f5f7fa;
}

/* 徽章样式 */
.vip-badge {
  padding: 2px 6px;
  border-radius: 3px;
  font-size: 12px;
  margin-right: 5px;
}

.vip-0 { background: #f5f5f5; color: #666; }
.vip-1 { background: #e6f7ff; color: #1890ff; }
.vip-2 { background: #f6ffed; color: #52c41a; }
.vip-3 { background: #fff7e6; color: #fa8c16; }
.vip-4 { background: #f9f0ff; color: #722ed1; }

.expire-time {
  font-size: 12px;
  color: #999;
  margin-left: 5px;
}

.level-badge {
  display: inline-block;
  background: #1890ff;
  color: white;
  padding: 2px 6px;
  border-radius: 3px;
  font-size: 12px;
  margin-right: 5px;
}

.exp-info {
  font-size: 12px;
  color: #999;
}

.status-badge {
  padding: 3px 8px;
  border-radius: 12px;
  font-size: 12px;
}

.status-active { background: #f6ffed; color: #52c41a; }
.status-muted { background: #fff7e6; color: #fa8c16; }
.status-banned { background: #fff1f0; color: #f5222d; }
.status-deleted { background: #f5f5f5; color: #999; }
.status-inactive { background: #f5f5f5; color: #666; }

/* 操作按钮 */
.action-buttons {
  display: flex;
  gap: 5px;
}

.action-buttons button {
  padding: 4px 8px;
  border: 1px solid #ddd;
  border-radius: 3px;
  background: white;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-detail {
  color: #1890ff;
  border-color: #1890ff;
}

.btn-detail:hover {
  background: #e6f7ff;
}

.btn-status:hover {
  opacity: 0.8;
}

.btn-ban {
  color: #f5222d;
  border-color: #f5222d;
}

.btn-unban {
  color: #52c41a;
  border-color: #52c41a;
}

.btn-mute {
  color: #fa8c16;
  border-color: #fa8c16;
}

.btn-unmute {
  color: #52c41a;
  border-color: #52c41a;
}

.btn-danger {
  background: #f5222d !important;
  color: white !important;
  border-color: #f5222d !important;
}

.dropdown {
  position: relative;
  display: inline-block;
}

.btn-more {
  color: #666;
}

.dropdown-content {
  display: none;
  position: absolute;
  right: 0;
  background: white;
  min-width: 120px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  border-radius: 4px;
  z-index: 1;
}

.dropdown-content a {
  display: block;
  padding: 8px 12px;
  color: #333;
  text-decoration: none;
  font-size: 12px;
  cursor: pointer;
}

.dropdown-content a:hover {
  background: #f5f5f5;
}

.dropdown:hover .dropdown-content {
  display: block;
}

/* 加载状态 */
.loading-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(255, 255, 255, 0.8);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  z-index: 10;
}

.spinner {
  width: 40px;
  height: 40px;
  border: 3px solid #f3f3f3;
  border-top: 3px solid #1890ff;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.loading-overlay p {
  margin-top: 10px;
  color: #666;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: #999;
}

/* 分页样式 */
.pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
  margin-top: 20px;
  padding: 20px;
  background: white;
  border-radius: 8px;
}

.pagination button {
  padding: 8px 16px;
  border: 1px solid #ddd;
  background: white;
  border-radius: 4px;
  cursor: pointer;
}

.pagination button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.page-info {
  color: #666;
  font-size: 14px;
}

.page-size {
  display: flex;
  align-items: center;
  gap: 8px;
}

.page-size select {
  padding: 6px;
  border: 1px solid #ddd;
  border-radius: 4px;
}

/* 模态框样式 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-content {
  background: white;
  border-radius: 8px;
  width: 90%;
  max-width: 800px;
  max-height: 90vh;
  overflow-y: auto;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  border-bottom: 1px solid #eee;
}

.modal-header h3 {
  margin: 0;
  font-size: 18px;
}

.close-btn {
  background: none;
  border: none;
  font-size: 24px;
  cursor: pointer;
  color: #999;
}

.modal-body {
  padding: 20px;
}

/* 用户信息网格 */
.user-info-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 15px;
}

.info-item {
  display: flex;
  align-items: center;
  padding: 10px 0;
}

.info-item label {
  width: 100px;
  color: #666;
  font-weight: 500;
}

.info-item span {
  flex: 1;
  color: #333;
}

/* 表单组 */
.form-group {
  margin-bottom: 20px;
}

.form-group label {
  display: block;
  margin-bottom: 8px;
  font-weight: 500;
}

.form-group select,
.form-group input,
.form-group textarea {
  width: 100%;
  padding: 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 14px;
}

.form-group textarea {
  resize: vertical;
  font-family: inherit;
}

.form-group small {
  display: block;
  margin-top: 5px;
  color: #999;
  font-size: 12px;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 20px;
  border-top: 1px solid #eee;
}

.modal-footer button {
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}

.modal-footer button:first-child {
  background: #1890ff;
  color: white;
}

.modal-footer button.secondary {
  background: #f5f5f5;
  color: #666;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .stats-grid,
  .charts-container {
    grid-template-columns: 1fr;
  }
  
  .filter-row {
    flex-direction: column;
    gap: 10px;
  }
  
  .user-info-grid {
    grid-template-columns: 1fr;
  }
  
  .pagination {
    flex-direction: column;
    gap: 10px;
  }
  
  .user-table {
    display: block;
    overflow-x: auto;
  }
}
</style>