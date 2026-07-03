<!-- UserDetail.vue 修复版 -->
<template>
  <div class="user-detail-modal" v-if="visible" @click.self="close">
    <div class="user-detail-content">
      <div class="user-detail-header">
        <button class="close-btn" @click="close">&times;</button>
      </div>
      
      <div class="user-detail-body" v-if="userData">
        <!-- 封禁/禁言状态提示 -->
        <div v-if="userSetting?.muteStatus === 'muted'" class="status-banner muted">
          该用户已被禁言至 {{ formatDateTime(userSetting.muteEndTime) }}
        </div>
        <div v-if="userSetting?.banStatus === 'banned'" class="status-banner banned">
          该用户已被封禁至 {{ formatDateTime(userSetting.banEndTime) }}
        </div>

        <!-- 隐私受限提示 -->
        <div v-if="privacyBlocked" class="status-banner private">
          {{ privacyBlockMessage }}
        </div>

        <!-- 查看作品按钮 -->
        <div class="top-actions" v-if="!privacyBlocked">
          <button @click="showContentDetail = true" class="action-btn content-detail-btn">
            查看作品
          </button>
        </div>

        <!-- 头像容器 -->
        <div class="avatar-container">
          <img :src="userData.avatar || defaultAvatar" class="profile-avatar" />
          <img v-if="userData.avatarFrame" :src="userData.avatarFrame" class="avatar-frame" />
        </div>
        
        <div class="vip-tag">
        <div class="profile-gender">
        <span class="gender-icon">{{ userData.gender == '男' ? '♂' : '♀' }}</span>
        </div>
            <span v-if="userData.vipType === 1" title="月度VIP" class="vip-monthly">VIP</span>
            <span v-else-if="userData.vipType === 2" title="季度VIP" class="vip-quarterly">VIP</span>
            <span v-else-if="userData.vipType === 3" title="年度VIP" class="vip-annual">VIP</span>
            <span v-else-if="userData.vipType === 4" title="终身VIP" class="vip-life">终身VIP</span>
            <span v-else title="普通用户" class="vip-none">普通用户</span>
          </div>
           <!-- 等级和进度条 -->
        <div class="level-container" v-if="userData.level">
          <div class="level-display">Lv{{ userData.level }}</div>
          <div class="exp-display" v-if="userData.exp">
            {{ userData.exp }}/{{ userData.nextLevelExp || '∞' }}
          </div>
          <div class="exp-bar" v-if="userData.exp && userData.nextLevelExp">
            <div class="exp-progress" :style="{ width: expPercentage + '%' }"></div>
          </div>
          <div class="coin-display" title="电力总额">⚡️:{{ userData.coinBalance || 0}}</div>
          <div class="IP-tag">IP属地：
           <span class="IP-span">{{ userData.lastLoginLocation || '未知' }}</span></div>
        </div>

        <div class="user-info">
          <h3 class="username">用户名：
          <span class="username-span">{{ userData.username }}</span></h3>
          <p>昵称：
          <span class="nickname-span">{{ userData.nickname }}</span></p>
          <p class="bio">个性签名：
          <span class="bio-span">{{ userData.bio || '这个人很懒，什么都没写~' }}</span></p>
        </div>

        <div class="user-stats">
          <div class="stat-item">
            <span class="label">粉丝数</span>
            <span class="value">{{ userData.followerCount || 0 }}</span>
          </div>
          <div class="stat-item">
            <span class="label">作品数</span>
            <span class="value">{{ userData.uploadCount || 0 }}</span>
          </div>
          <div class="stat-item">
            <span class="label">获赞量</span>
            <span class="value">{{ userData.likedCount || 0 }}</span>
          </div>
        </div>

        <!-- 社交链接 -->
        <div class="social-links-section" v-if="socialLinks.length > 0">
          <div class="social-link-item" v-for="link in socialLinks" :key="link.key"
               @click="copyLink(link)" :title="'点击复制' + link.label + '链接'">
            <span class="social-icon">{{ link.icon }}</span>
            <span class="social-label">{{ link.label }}</span>
            <span class="social-url">{{ link.url }}</span>
            <span class="copy-hint">📋</span>
          </div>
        </div>

        <div class="user-details" v-if="!privacyBlocked">
          <div class="detail-item" v-if="userData.birthday">
            <span class="label">出生日期:</span>
            <span class="value">{{ formatDate(userData.birthday).substring(5, 10) }}</span>
          </div>
          <div class="detail-item" v-if="userData.hobbies">
            <span class="label">兴趣爱好:</span>
            <span class="value">{{ userData.hobbies }}</span>
          </div>
          <div class="detail-item" v-if="userData.favoriteThings">
            <span class="label">大好物:</span>
            <span class="value">{{ userData.favoriteThings }}</span>
          </div>
          <div class="detail-item" v-if="userData.bloodType">
            <span class="label">血型:</span>
            <span class="value">{{ userData.bloodType }}</span>
          </div>
          <div class="detail-item" v-if="userData.constellation">
            <span class="label">星座:</span>
            <span class="value">{{ userData.constellation }}</span>
          </div>
          <div class="detail-item">
            <span class="label">注册时间:</span>
            <span class="value">{{ formatDateTime(userData.createTime) }}</span>
          </div>
          <div class="detail-item">
            <span class="label">连续登录:</span>
            <span class="value">{{ userData.loginDays + '天' ?? '未填写' }}</span>
          </div>
          <div class="detail-item">
            <span class="label">总登录:</span>
            <span class="value">{{ userData.totalLoginDays + '天' ?? '未填写' }}</span>
          </div>
          <div class="detail-item" v-if="userData.lastActiveTime">
            <span class="label">最后活跃:</span>
            <span class="value">{{ formatDateTime(userData.lastActiveTime) }}</span>
          </div>
          <div class="detail-item" v-if="userData.updateTime">
            <span class="label">最后更新:</span>
            <span class="value">{{ formatDateTime(userData.updateTime) }}</span>
          </div>
        </div>

        <div class="user-actions" v-if="!isCurrentUser">
          <button 
            @click="handleFriendAction(userData.id)" 
            :class="['action-btn', friendStatus]"
          >
            {{ friendButtonText }}
          </button>
          <button 
            @click="handleFollowAction(userData.id)" 
            :class="['action-btn', followStatus]"
          >
            {{ followButtonText }}
          </button>
          <button v-if="!isCurrentUser" @click="sendPrivateMessage" class="action-btn message" :disabled="strangerMsgBlocked">
            {{ strangerMsgBlocked ? '对方拒绝接收陌生人私信' : '发送私信' }}
          </button>
        </div>
      </div>
      <div v-else class="loading-state">
        <p>加载中...</p>
      </div>
    </div>
     <!-- 聊天窗口 -->
    <PrivateMessage v-if="userData" :visible="showChatModal" :targetUser="userData || friendId"
      @update:visible="handleChatVisibleChange" @close="closeChat" />
    <!-- 作品展示 -->
    <ContentDetail v-if="userData" :visible="showContentDetail" :userId="userData.id || friendId"
      :username="userData.username" :isFriend="userData.isFriend" @close="showContentDetail = false" />
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PrivateMessage from './PrivateMessage.vue'
import ContentDetail from './ContentDetail.vue'
import { useUserInfoStore } from '@/stores/userInfo'
import * as socialApi from '@/api/socialApi'
import { getUserPrivacy, getUserSocialLinks } from '@/api/userSetting'
import { toChineseLocation } from '@/utils/locationMap'

const props = defineProps({
  visible: { type: Boolean, default: false },
  friendId: { type: Number, default: null }
})

const emit = defineEmits(['update:visible', 'close'])

const cl = (loc) => toChineseLocation(loc)
const userInfoStore = useUserInfoStore()
const userData = ref(null)
const userSetting = ref(null)
const userSocialLinks = ref(null)
const showChatModal = ref(false)
const showContentDetail = ref(false)

const isCurrentUser = computed(() => userInfoStore.currentUser?.id === Number(props.friendId))

const expPercentage = computed(() => {
  if (!userData.value?.exp || !userData.value?.nextLevelExp) return 0
  return Math.min(100, (userData.value.exp / userData.value.nextLevelExp) * 100)
})

const friendButtonText = computed(() => userData.value?.isFriend ? '删除好友' : '添加好友')
const friendStatus = computed(() => userData.value?.isFriend ? 'friend' : 'stranger')
const followStatus = computed(() => userData.value?.isFollowed ? 'following' : 'follow')
const followButtonText = computed(() => userData.value?.isFollowed ? '取消关注' : '关注')

// 隐私检查
const privacyBlocked = computed(() => {
  if (!userSetting.value) return false
  if (isCurrentUser.value) return false
  const vis = userSetting.value.profileVisibility
  if (vis === 'private') return true
  if (vis === 'friends' && !userData.value?.isFriend) return true
  return false
})

const platformMeta = {
  douyin: { label: '抖音', icon: '🎵' },
  xiaohongshu: { label: '小红书', icon: '📕' },
  bilibili: { label: 'B站', icon: '📺' },
  libai: { label: 'LibAI', icon: '🤖' },
  other: { label: '其他网站', icon: '🔗' }
}

const socialLinks = computed(() => {
  try {
    const raw = userSocialLinks.value?.socialLinks
    if (!raw) return []
    const links = typeof raw === 'string' ? JSON.parse(raw) : raw
    return Object.entries(links)
      .filter(([, url]) => url)
      .map(([key, url]) => ({
        key,
        url,
        label: platformMeta[key]?.label || key,
        icon: platformMeta[key]?.icon || '🔗'
      }))
  } catch {
    return []
  }
})

const copyLink = (link) => {
  navigator.clipboard.writeText(link.url).then(() => {
    ElMessage.success(link.label + '链接已复制到剪贴板')
  }).catch(() => {
    ElMessage.info(link.label + ': ' + link.url)
  })
}

const privacyBlockMessage = computed(() => {
  const vis = userSetting.value?.profileVisibility
  if (vis === 'friends') return '对方设置了仅好友才能查看'
  return '对方不公开个人信息，无法查看'
})

const strangerMsgBlocked = computed(() => {
  if (isCurrentUser.value) return false
  if (userData.value?.isFriend) return false
  return userSetting.value?.allowStrangerMessages === false
})

const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

const handleChatVisibleChange = (val) => { showChatModal.value = val }
const closeChat = () => { showChatModal.value = false }

const formatDate = (date) => date ? new Date(date).toLocaleDateString() : '未知'
const formatDateTime = (dateTime) => dateTime ? new Date(dateTime).toLocaleString() : '未知'

const loadUserDetail = async () => {
  if (!props.friendId) return
  try {
    const res = await socialApi.getUserDetail(props.friendId)
    userData.value = res.data
  } catch (error) {
    console.error('加载用户详情失败:', error)
    ElMessage.error('加载用户详情失败')
  }
}

const loadUserPrivacy = async () => {
  if (!props.friendId || isCurrentUser.value) return
  try {
    const res = await getUserPrivacy(props.friendId)
    if (res.code === 0) userSetting.value = res.data
  } catch (_) {}
}

const handleFriendAction = async (userId) => {
  if (!userData.value) return
  try {
    if (friendStatus.value === 'friend') {
      ElMessageBox.confirm('确定要删除好友吗？', '删除好友', {
        confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
      }).then(async () => {
        const res = await socialApi.deleteFriend(userId)
        if (res.code === 0) { ElMessage.success('已删除好友'); await loadAll() }
        else ElMessage.error('删除好友失败')
      })
    } else {
      const { value: msg } = await ElMessageBox.prompt('请输入申请留言（可选）', '发送好友申请', {
        confirmButtonText: '发送', cancelButtonText: '取消', inputPlaceholder: '输入留言...'
      })
      await socialApi.sendFriendApply({ receiverId: userId, applyMsg: msg || '' })
      ElMessage.success('好友申请已发送')
      await loadAll()
    }
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(error.response?.data?.msg || '发送失败')
  }
}

const handleFollowAction = async () => {
  if (!userData.value) return
  try {
    if (userData.value.isFollowed) {
      await socialApi.unfollowUser(props.friendId)
      ElMessage.success('已取消关注')
    } else {
      await socialApi.followUser(props.friendId)
      ElMessage.success('关注成功')
    }
    await loadAll()
  } catch (error) { ElMessage.error(error.response?.data?.msg || '操作失败') }
}

const sendPrivateMessage = () => {
  if (strangerMsgBlocked.value) {
    ElMessage.warning('对方拒绝接收陌生人私信')
    return
  }
  showChatModal.value = true
}

const loadSocialLinks = async () => {
  if (!props.friendId) return
  try {
    const res = await getUserSocialLinks(props.friendId)
    if (res.code === 0) userSocialLinks.value = res.data
  } catch (_) {}
}

const loadAll = async () => {
  await loadUserDetail()
  await loadUserPrivacy()
  await loadSocialLinks()
}

const close = () => {
  emit('update:visible', false)
  emit('close')
}

watch(() => props.visible, (newVal) => {
  if (newVal && props.friendId) loadAll()
})
watch(() => props.friendId, (newVal) => {
  if (props.visible && newVal) loadAll()
})
</script>

<style scoped>
.user-detail-modal {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1001;
}

.user-detail-content {
  background: white;
  border-radius: 16px;
  width: 500px;
  max-width: 80%;
  max-height: 80vh;
  overflow-y: auto;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
}

.user-detail-header {
  padding: 15px 20px;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  justify-content: flex-end;
}

.close-btn {
  background: none;
  border: none;
  font-size: 28px;
  cursor: pointer;
  color: #999;
  line-height: 1;
}

.close-btn:hover { color: #333; }

/* Status banners */
.status-banner { padding: 8px 14px; border-radius: 6px; margin-bottom: 12px; font-size: 13px; text-align: center; }
.status-banner.muted { background: #fff3e0; color: #e65100; border: 1px solid #ffb74d; }
.status-banner.banned { background: #ffebee; color: #c62828; border: 1px solid #ef9a9a; }
.status-banner.private { background: #e3f2fd; color: #1565c0; border: 1px solid #90caf9; }

/* Top actions */
.top-actions { display: flex; justify-content: center; margin-bottom: 15px; }
.content-detail-btn { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; padding: 8px 20px; border: none; border-radius: 20px; cursor: pointer; font-size: 14px; transition: all 0.3s; }
.content-detail-btn:hover { transform: translateY(-2px); box-shadow: 0 5px 15px rgba(102, 126, 234, 0.4); }

.action-btn:disabled { opacity: 0.5; cursor: not-allowed; }

.user-detail-body {
  padding: 20px;
}

.avatar-container {
  position: relative;
  width: 120px;
  height: 120px;
  margin: 0 auto 20px;
}

.profile-avatar {
  width: 70%;
  height: 70%;
  margin-left: 20px;
  margin-top: 20px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid #fff;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
}

.avatar-frame {
  position: absolute;
  top: 1px;
  left: 1px;
  width: 130px;
  height: 130px;
  pointer-events: none;
  opacity: 0.8;
}

.vip-tag {
  margin: 0 auto 1px;
  width: fit-content;
  font-size:medium;
  font-weight: bold;
  font-style: italic;
  font-family:'Courier New', Courier, monospace;
}

.vip-monthly {
  color: #ec71af;
}
.vip-quarterly {
  color: #ff6600;
}
.vip-annual {
  color: #cc3300;
}
.vip-life {
  color: #0beb68;
}
.vip-none {
  color: #999;
}

.level-container {
  text-align: center;
  margin-bottom: 20px;
}

.profile-gender {
  display: inline-block;
  color: #e2579d;
  text-shadow: 3px 3px 4px rgba(16, 224, 44, 0.8);
  margin-right: 10px;
}
.gender-icon {
  font-size: 25px;
}

.IP-tag {
  margin: 0 auto 1px;
  width: fit-content;
  color: blueviolet;
  font-size:medium;
  font-weight: bold;
  font-style: italic;
  font-family:'Courier New', Courier, monospace;
}

.IP-span {
  color: #ff69b4;
}
.coin-display {
  font-size: 18px;
  font-weight: bold;
  font-family: 'Times New Roman', Times, serif;
  font-style: italic;
  color: #ff69b4;
}

.level-display {
  display: inline-block;
  font-size: 18px;
  font-weight: bold;
  font-family: 'Times New Roman', Times, serif;
  font-style: italic;
  color: #ff69b4;
  margin-right: 10px;
}

.exp-display {
  font-size: 12px;
  color: #666;
  margin: 5px 0;
}

.exp-bar {
  height: 6px;
  background: #f0f0f0;
  border-radius: 3px;
  overflow: hidden;
  width: 200px;
  margin: 5px auto;
}

.exp-progress {
  height: 100%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 3px;
  transition: width 0.3s;
}

.user-info {
  text-align: center;
  margin-bottom: 20px;
}

.user-info h3 {
  margin: 0 0 5px;
  font-size: 20px;
  font-weight: bold;
  color: #333;
}

.user-info p {
  margin: 0 0 10px;
  font-size: 18px;
  color: #666;
}

.username-span {
  color:rgb(250, 173, 215);
  font-family:'Lucida Sans', 'Lucida Sans Regular', 'Lucida Grande', 'Lucida Sans Unicode', Geneva, Verdana, sans-serif;
  font-style: italic;
  font-size: 17px;
  font-weight: bold;
  text-shadow: 2px 2px 4px rgba(43, 230, 52, 0.5);
  margin: 0 0 10px;
}
.nickname-span {
  color: #8a99eb;
  margin: 0 0 10px;
  font-size: 16px;
}

.bio-span {
  color: #3ead9b;
  margin: 0;
  font-size: 14px;
  line-height: 1.6;
}

.user-stats {
  display: flex;
  justify-content: space-around;
  padding: 15px 0;
  border-top: 1px solid #f0f0f0;
  border-bottom: 1px solid #f0f0f0;
  margin-bottom: 15px;
}

.stat-item {
  text-align: center;
}

.stat-item .label {
  display: block;
  color: #999;
  font-size: 12px;
  margin-bottom: 5px;
}

.stat-item .value {
  font-size: 18px;
  font-weight: bold;
  color: #333;
}

.user-details {
  margin-bottom: 20px;
}

.detail-item {
  display: flex;
  padding: 8px 0;
  border-bottom: 1px dashed #f0f0f0;
}

.detail-item:last-child {
  border-bottom: none;
}

.detail-item .label {
  width: 80px;
  color: #999;
  font-size: 14px;
}

.detail-item .value {
  flex: 1;
  color: #333;
  font-size: 14px;
}

.user-actions {
  display: flex;
  gap: 10px;
  justify-content: center;
  padding-top: 20px;
  border-top: 1px solid #f0f0f0;
}

.action-btn {
  padding: 8px 20px;
  border: none;
  border-radius: 20px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.action-btn.friend, .action-btn.following {
  background: #f0f0f0;
  color: #666;
}

.action-btn.stranger, .action-btn.follow {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.action-btn.message {
  background: #52c41a;
  color: white;
}

.action-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 5px 15px rgba(216, 116, 116, 0.8);
}

/* 社交链接 */
.social-links-section {
  padding: 12px 0;
  border-top: 1px solid #f0f0f0;
  border-bottom: 1px solid #f0f0f0;
  margin-bottom: 15px;
}

.social-link-item {
  display: flex;
  align-items: center;
  padding: 6px 10px;
  margin: 4px 0;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
}

.social-link-item:hover {
  background: #f5f0ff;
}

.social-icon {
  font-size: 18px;
  margin-right: 8px;
  width: 28px;
  text-align: center;
}

.social-label {
  font-size: 13px;
  font-weight: bold;
  color: #667eea;
  min-width: 60px;
}

.social-url {
  font-size: 12px;
  color: #999;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin: 0 8px;
}

.copy-hint {
  font-size: 14px;
  opacity: 0;
  transition: opacity 0.2s;
}

.social-link-item:hover .copy-hint {
  opacity: 1;
}

/* 保持原有样式不变，添加加载状态 */
.loading-state {
  padding: 40px;
  text-align: center;
  color: #999;
}
</style>