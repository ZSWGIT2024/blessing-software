<template>
  <div class="content-section sakura-bg">
    <h2>🌸 用户设置</h2>
    <button class="delete-account-btn" @click="deleteAccount">注销账号</button>
    <button class="logout-btn" @click="logout">退出登录</button>
    <button v-if="isAdmin" type="button" class="admin-btn" @click="goToAdmin">管理员入口</button>
    <div class="settings-container">
      <div class="settings-tabs">
        <button v-for="tab in tabs" :key="tab.id" :class="{ active: activeTab === tab.id }" @click="activeTab = tab.id">
          {{ tab.name }}
        </button>
      </div>

      <div class="settings-content">
        <!-- 账户设置 -->
        <div v-if="activeTab === 'account'" class="account-settings">
          <div class="setting-item">
            <div class="setting-label">用户名</div>
            <div class="setting-value">{{ user.username }}</div>
          </div>
          <div class="setting-item">
            <div class="setting-label">手机号码</div>
            <div class="setting-value">{{ user.phone.replace(user.phone.substring(3, 7),'****') || '未绑定' }}</div>
            <button class="setting-action" @click="showChangePhone = true">修改手机号</button>
          </div>
          <div class="setting-item">
            <div class="setting-label">邮箱地址</div>
            <div class="setting-value">{{ displayEmail }}</div>
            <button class="setting-action" @click="showChangeEmail = true">
              {{ hasEmail ? '修改邮箱' : '绑定邮箱' }}
            </button>
          </div>
          <div class="setting-item">
            <div class="setting-label">密码</div>
            <div class="setting-value">****************</div>
            <button class="setting-action" @click="showChangePassword = true">修改密码</button>
          </div>
        </div>

        <!-- 隐私设置 -->
<!--        <div v-if="activeTab === 'privacy'" class="privacy-settings">-->
<!--          <div class="setting-item">-->
<!--            <div class="setting-label">公开展示手机号码</div>-->
<!--            <div class="setting-value">-->
<!--              <label class="switch">-->
<!--                <input type="checkbox" v-model="privacySettings.showPhone">-->
<!--                <span class="slider round"></span>-->
<!--              </label>-->
<!--            </div>-->
<!--          </div>-->
<!--          <div class="setting-item">-->
<!--            <div class="setting-label">公开展示邮箱地址</div>-->
<!--            <div class="setting-value">-->
<!--              <label class="switch">-->
<!--                <input type="checkbox" v-model="privacySettings.showEmail">-->
<!--                <span class="slider round"></span>-->
<!--              </label>-->
<!--            </div>-->
<!--          </div>-->
<!--        </div>-->
      </div>
    </div>

    <!-- 修改密码弹窗 -->
    <ChangePassword v-if="showChangePassword" @close="showChangePassword = false" />

    <!-- 修改手机号弹窗 -->
    <ChangeAccount v-if="showChangePhone" mode="phone" @close="showChangePhone = false; refreshUser()" />

    <!-- 修改邮箱弹窗 -->
    <ChangeAccount v-if="showChangeEmail" mode="email" @close="showChangeEmail = false; refreshUser()" />
  </div>
</template>

<script setup>
import { ref, computed } from 'vue';
import { useUserInfoStore } from '@/stores/userInfo'
import { ElMessage, ElMessageBox } from 'element-plus';
import { useRouter } from 'vue-router'
import { userLogoutService, userInfoService, deleteAccountService } from '@/api/user'
import { useTokenStore } from '@/stores/token'
import ChangePassword from './ChangePassword.vue'
import ChangeAccount from './ChangeAccount.vue'

const tokenStore = useTokenStore()
const userStore = useUserInfoStore()
const router = useRouter()
const isAdmin = localStorage.getItem('isAdmin') === 'true'

const showChangePassword = ref(false)
const showChangePhone = ref(false)
const showChangeEmail = ref(false)

const activeTab = ref('account');
const tabs = ref([
  { id: 'account', name: '账户设置' },
  // { id: 'privacy', name: '隐私设置' }
]);

const user = computed(() => ({
  email: userStore.currentUser?.email || '未绑定',
  phone: userStore.currentUser?.phone || '未绑定',
  username: userStore.currentUser?.username || '未知用户'
}));

const hasEmail = computed(() => {
  const email = userStore.currentUser?.email || ''
  return email && email.indexOf('@temp.com') === -1
});

const displayEmail = computed(() => {
  const email = userStore.currentUser?.email || ''
  if (!email) return '未绑定'
  if (email.indexOf('@temp.com') !== -1) return '未绑定'
  return email.replace(email.substring(3, 7), '****')
});

const refreshUser = async () => {
  try {
    const res = await userInfoService()
    if (res.code === 0 && res.data) {
      userStore.setInfo(res.data)
      localStorage.setItem('userInfo', JSON.stringify(res.data))
      if (res.data.phone) localStorage.setItem('phone', res.data.phone)
    }
  } catch {
    // ignore
  }
}

const privacySettings = ref({
  showPhone: false,
  showEmail: false
});
const notificationSettings = ref({
  systemMessages: true
});

const goToAdmin = () => {
  router.push('/admin')
}

const deleteAccount = () => {
  if (!userStore.currentUser?.id) {
    ElMessage.error('您未登录')
    return
  }
  ElMessageBox.confirm(
    '注销后所有数据将被删除且不可恢复，确定要继续吗？',
    '⚠️ 注销账号',
    {
      confirmButtonText: '确认注销',
      cancelButtonText: '取消',
      type: 'error',
      confirmButtonClass: 'el-button--danger'
    }
  ).then(async () => {
    try {
      const res = await deleteAccountService()
      if (res.code === 0) {
        // 清除前端状态
        tokenStore.removeToken()
        userStore.logout()
        localStorage.clear()
        ElMessage.success('账号已注销')
        await router.replace('/login')
        window.location.reload()
      }
    } catch (e) {
      ElMessage.error(e?.message || '注销失败')
    }
  }).catch(() => {
    ElMessage.info('已取消注销')
  })
}

const logout = () => {
  if (!userStore.currentUser?.id || userStore.currentUser.status === 'offline' || userStore.currentUser.status === '') {
    ElMessage.error('您未登录，无法登出')
    return
  }
  ElMessageBox.confirm('您确定要退出登录吗？', '温馨提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    await userLogoutService().catch(e => {
      console.error('后端登出请求失败（不影响前端登出）:', e)
    })
    await userStore.logout()
    ElMessage.success('您已成功登出')
    await router.replace('/login')
    window.location.reload()
  }).catch(() => {
    ElMessage.info('已取消登出')
  })
}
</script>

<style scoped>
.delete-account-btn {
  background-color: #ff6b6b;
  color: white;
  font-family: Impact, Haettenschweiler, 'Arial Narrow Bold', sans-serif;
  font-size: 16px;
  font-style: italic;
  font-weight: bold;
  border: none;
  border-radius: 20px;
  cursor: pointer;
  transition: background-color 0.3s;
  position: absolute;
  right: 140px;
  padding: 4px 12px;
}

.delete-account-btn:hover {
  background-color: #e74c3c;
}

.logout-btn {
  background-color: #74d4e0;
  color: rgb(224, 70, 122);
  font-family: Impact, Haettenschweiler, 'Arial Narrow Bold', sans-serif;
  font-size: 20px;
  font-style: italic;
  font-weight: bold;
  border: none;
  border-radius: 20px;
  cursor: pointer;
  transition: background-color 0.3s;
  position: absolute;
  right: 30px;
}

.logout-btn:hover {
  background-color: #d3a3dd;
}

.admin-btn {
  background-color: #74d4e0;
  color: rgb(224, 70, 122);
  font-family: Impact, Haettenschweiler, 'Arial Narrow Bold', sans-serif;
  font-size: 20px;
  font-style: italic;
  font-weight: bold;
  border: none;
  border-radius: 20px;
  cursor: pointer;
  transition: background-color 0.3s;
  position: absolute;
  top: 90px;
  right: 20px;
}

.admin-btn:hover {
  background-color: #d3a3dd;
}

.settings-container {
  margin-left: 30px;
  width: 90%;
  display: flex;
  flex-direction: column;

}

.settings-tabs {
  display: flex;
  border-bottom: 1px solid #ffcce0;
  margin-bottom: 20px;
}

.settings-tabs button {
  padding: 10px 20px;
  background: none;
  border: none;
  cursor: pointer;
  font-size: 16px;
  color: #666;
  position: relative;
  transition: all 0.3s;
}

.settings-tabs button.active {
  color: #e83e8c;
  font-weight: bold;
}

.settings-tabs button.active:after {
  content: '';
  position: absolute;
  bottom: -1px;
  left: 0;
  width: 100%;
  height: 3px;
  background-color: #e83e8c;
}

.setting-item {
  display: flex;
  align-items: center;
  padding: 15px 0;
  border-bottom: 1px solid #ffe6ee;
}

.setting-label {
  flex: 1;
  font-weight: 500;
  color: #555;
}

.setting-value {
  flex: 2;
  color: #777;
}

.setting-action {
  background-color: #ff85a2;
  color: white;
  border: none;
  padding: 8px 15px;
  border-radius: 20px;
  cursor: pointer;
  transition: background-color 0.3s;
}

.setting-action:hover {
  background-color: #e83e8c;
}

/* 开关样式 */
.switch {
  position: relative;
  display: inline-block;
  width: 50px;
  height: 24px;
}

.switch input {
  opacity: 0;
  width: 0;
  height: 0;
}

.slider {
  position: absolute;
  cursor: pointer;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: #ccc;
  transition: .4s;
  border-radius: 24px;
}

.slider:before {
  position: absolute;
  content: "";
  height: 16px;
  width: 16px;
  left: 4px;
  bottom: 4px;
  background-color: white;
  transition: .4s;
  border-radius: 50%;
}

input:checked+.slider {
  background-color: #ff85a2;
}

input:checked+.slider:before {
  transform: translateX(26px);
}
</style>
