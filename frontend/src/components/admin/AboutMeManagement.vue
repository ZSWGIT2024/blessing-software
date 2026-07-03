<template>
  <div class="aboutme-management">
    <!-- 搜索/筛选栏 -->
    <div class="filter-bar">
      <div class="filter-left">
        <el-input v-model="searchKeyword" placeholder="搜索用户名" clearable style="width: 200px" @clear="loadData" />
        <el-select v-model="searchStatus" placeholder="状态" clearable style="width: 120px" @change="loadData">
          <el-option label="已确认" :value="1" />
          <el-option label="待确认" :value="0" />
        </el-select>
        <el-button type="primary" @click="loadData">搜索</el-button>
      </div>
      <div class="filter-right">
        <el-button type="success" @click="openAddDialog">+ 新增打赏</el-button>
      </div>
    </div>

    <!-- 数据表格 -->
    <el-table :data="tableData" v-loading="loading" stripe style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column label="用户" width="180">
        <template #default="{ row }">
          <div class="user-cell">
            <img :src="row.avatar || defaultAvatar" class="cell-avatar" @error="onAvatarError" />
            <span>{{ row.username || '匿名' }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="amount" label="金额" width="100">
        <template #default="{ row }">¥{{ row.amount }}</template>
      </el-table-column>
      <el-table-column prop="payerAccount" label="付款方" width="150" />
      <el-table-column prop="paymentMethod" label="支付方式" width="120">
        <template #default="{ row }">
          <el-tag :type="paymentMethodTag(row.paymentMethod)" size="small">
            {{ paymentMethodLabel(row.paymentMethod) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="message" label="留言" min-width="200" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'warning'" size="small">
            {{ row.status === 1 ? '已确认' : '待确认' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="时间" width="170" />
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="primary" link @click="openEditDialog(row)">编辑</el-button>
          <el-button size="small" type="danger" link @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-wrap" v-if="total > 0">
      <el-pagination
        v-model:current-page="currentPage"
        :page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="loadData"
      />
    </div>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑打赏记录' : '新增打赏记录'" width="550px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="120px">
        <!-- 用户选择 -->
        <el-form-item label="选择用户">
          <el-select v-model="formData.userId" filterable remote
            :remote-method="searchUser"
            :loading="searchingUser"
            placeholder="搜索用户名（可选）" clearable style="width: 100%"
            @change="onUserSelect">
            <el-option v-for="u in userOptions" :key="u.id" :label="u.username" :value="u.id">
              <div class="user-option">
                <img :src="u.avatar || defaultAvatar" class="option-avatar" />
                <span>{{ u.username }}</span>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="formData.username" placeholder="手动输入用户名（未注册用户）" />
        </el-form-item>
        <el-form-item label="打赏金额" prop="amount">
          <el-input-number v-model="formData.amount" :min="0.01" :precision="2" style="width: 200px" />
        </el-form-item>
        <el-form-item label="付款方账户">
          <el-input v-model="formData.payerAccount" placeholder="微信/支付宝昵称" />
        </el-form-item>
        <el-form-item label="支付方式" prop="paymentMethod">
          <el-select v-model="formData.paymentMethod" style="width: 200px">
            <el-option label="微信" value="wechat" />
            <el-option label="支付宝" value="alipay" />
            <el-option label="其他" value="other" />
          </el-select>
        </el-form-item>
        <el-form-item label="留言">
          <el-input v-model="formData.message" type="textarea" :rows="3" placeholder="用户留言" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="formData.status">
            <el-radio :value="1">已确认</el-radio>
            <el-radio :value="0">待确认</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminGetDonationsService, adminAddDonationService, adminUpdateDonationService, adminDeleteDonationService } from '@/api/aboutMe'
import { searchUsersService } from '@/api/adminUser'
import defaultAvatar from '@/assets/images/default-avatar.png'

// 表格数据
const tableData = ref([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)

// 搜索
const searchKeyword = ref('')
const searchStatus = ref(null)

// 对话框
const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref(null)

const formData = ref({
  id: null,
  userId: null,
  username: '',
  amount: 0.01,
  payerAccount: '',
  paymentMethod: 'wechat',
  message: '',
  status: 1
})

const formRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  amount: [{ required: true, message: '请输入金额', trigger: 'blur' }],
  paymentMethod: [{ required: true, message: '请选择支付方式', trigger: 'change' }]
}

// 用户搜索
const userOptions = ref([])
const searchingUser = ref(false)

const searchUser = async (keyword) => {
  if (!keyword || keyword.length < 1) {
    userOptions.value = []
    return
  }
  searchingUser.value = true
  try {
    const res = await searchUsersService(keyword)
    if (res.code === 0 && res.data) {
      userOptions.value = Array.isArray(res.data) ? res.data : []
    }
  } catch (e) {
    console.error('搜索用户失败:', e)
  } finally {
    searchingUser.value = false
  }
}

// 选择用户后自动填充用户名
const onUserSelect = (userId) => {
  if (!userId) {
    formData.value.username = ''
    return
  }
  const user = userOptions.value.find(u => u.id === userId)
  if (user) {
    formData.value.username = user.username
  }
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const res = await adminGetDonationsService({
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      keyword: searchKeyword.value,
      status: searchStatus.value
    })
    if (res.code === 0 && res.data) {
      tableData.value = res.data.list || []
      total.value = res.data.total || 0
    }
  } catch (e) {
    console.error('加载数据失败:', e)
  } finally {
    loading.value = false
  }
}

// 打开新增对话框
const openAddDialog = () => {
  isEdit.value = false
  formData.value = {
    id: null,
    userId: null,
    username: '',
    amount: 0.01,
    payerAccount: '',
    paymentMethod: 'wechat',
    message: '',
    status: 1
  }
  dialogVisible.value = true
}

// 打开编辑对话框
const openEditDialog = (row) => {
  isEdit.value = true
  formData.value = {
    id: row.id,
    userId: row.userId,
    username: row.username || '',
    amount: row.amount || 0.01,
    payerAccount: row.payerAccount || '',
    paymentMethod: row.paymentMethod || 'wechat',
    message: row.message || '',
    status: row.status
  }
  dialogVisible.value = true
}

// 提交表单
const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const data = { ...formData.value }
    if (isEdit.value) {
      await adminUpdateDonationService(data)
      ElMessage.success('更新成功')
    } else {
      await adminAddDonationService(data)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) {
    console.error('提交失败:', e)
  } finally {
    submitting.value = false
  }
}

// 删除
const handleDelete = (row) => {
  ElMessageBox.confirm(`确定删除 ${row.username || '匿名'} 的打赏记录吗？`, '确认删除', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await adminDeleteDonationService(row.id)
      ElMessage.success('删除成功')
      loadData()
    } catch (e) {
      console.error('删除失败:', e)
    }
  }).catch(() => {})
}

// 工具函数
const paymentMethodLabel = (method) => {
  const map = { wechat: '微信', alipay: '支付宝', other: '其他' }
  return map[method] || method || '未知'
}

const paymentMethodTag = (method) => {
  const map = { wechat: 'success', alipay: 'primary', other: 'info' }
  return map[method] || 'info'
}

const onAvatarError = (e) => {
  e.target.src = defaultAvatar
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.aboutme-management {
  padding: 0;
}

.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  flex-wrap: wrap;
  gap: 10px;
}

.filter-left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.filter-right {
  display: flex;
  gap: 10px;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cell-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
}

.user-option {
  display: flex;
  align-items: center;
  gap: 8px;
}

.option-avatar {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  object-fit: cover;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}
</style>
