<template>
  <div class="content-section sakura-bg">
    <h2>🌸 用户信息</h2>
    <div class="profile-card">
      <div class="profile-header">
        <!-- 头像容器，包含头像和头像框 -->
        <div class="avatar-container">
          <img :src="userInfoStore.currentUser.avatar || defaultAvatar" class="profile-avatar" />
          <!-- 动态头像框 -->
          <img v-if="currentFrame" :src="currentFrame" class="avatar-frame" />
          <!-- 头像框选择按钮（仅对当前用户显示） -->
          <button v-if="isCurrentUser" class="change-frame-btn" @click="showFrameSelector = true">
            更换头像框
          </button>
        </div>
        <!-- 新增：头像下方的等级和进度条容器 -->
        <div class="level-container">
          <div class="profile-gender" title="性别">{{ userInfoStore.currentUser.gender == '男' ? '♂' : '♀' }}</div>
          <div class="level-display" title="等级">Lv{{ userInfoStore.currentUser.level || '1' }}</div>
          <div class="exp-display" title="当前经验">
            {{ userInfoStore.currentUser.exp || '0'}}/{{ currentExp > nextLevelExp ? '∞' : nextLevelExp }} ({{ expPercentage > 100 ? '100' :
              expPercentage }}%)
          </div>
          <div class="exp-bar">
            <div class="exp-progress" :style="{ width: expPercentage + '%' }"></div>
          </div>
          <div class="profile-coinBalance">
            <span class="label" title="电力总额">⚡️:</span>
            <span class="value">{{ formatCoinBalance(userInfoStore.currentUser.coinBalance) }}</span>
            <button class="coin-history-btn" @click="openCoinHistory" title="查看电力记录">📋</button>
            <button class="coin-history-btn" @click="openDailyStats" title="每日经验/积分统计">📊</button>
          </div>
        </div>

        <el-dialog v-model="showFrameSelector" title="选择头像框" width="70%" style="font-weight: bold; font-style: italic;">
          <!-- 分类标签页 -->
          <el-tabs type="border-card">
            <el-tab-pane label="全部">
              <FrameCategory :frames="allFrames" :current-frame="currentFrame"
                :user-level="userInfoStore.currentUser?.level || 0"
                :user-vip-type="userInfoStore.currentUser?.vipType || 0"
                :user-login-days="userInfoStore.currentUser?.totalLoginDays || 0" @select="selectFrame"
                @unlock="handleUnlockFrame" />
            </el-tab-pane>

            <el-tab-pane label="等级解锁">
              <FrameCategory :frames="categorizedFrames.levelFrames" :current-frame="currentFrame"
                :user-level="userInfoStore.currentUser?.level || 0"
                :user-vip-type="userInfoStore.currentUser?.vipType || 0"
                :user-login-days="userInfoStore.currentUser?.totalLoginDays || 0" @select="selectFrame"
                @unlock="handleUnlockFrame" />
            </el-tab-pane>

            <el-tab-pane label="VIP解锁">
              <FrameCategory :frames="categorizedFrames.vipFrames" :current-frame="currentFrame"
                :user-level="userInfoStore.currentUser?.level || 0"
                :user-vip-type="userInfoStore.currentUser?.vipType || 0"
                :user-login-days="userInfoStore.currentUser?.totalLoginDays || 0" @select="selectFrame"
                @unlock="handleUnlockFrame" />
            </el-tab-pane>

            <el-tab-pane label="登录奖励">
              <FrameCategory :frames="categorizedFrames.loginFrames" :current-frame="currentFrame"
                :user-level="userInfoStore.currentUser?.level || 0"
                :user-vip-type="userInfoStore.currentUser?.vipType || 0"
                :user-login-days="userInfoStore.currentUser?.totalLoginDays || 0" @select="selectFrame"
                @unlock="handleUnlockFrame" />
            </el-tab-pane>
          </el-tabs>
        </el-dialog>

        <div>
          <h3>
            <span class="vip-type" v-if="userInfoStore.currentUser.vipType == 1" title="月度VIP">月VIP</span>
            <span class="vip-type" v-else-if="userInfoStore.currentUser.vipType == 2" title="季度VIP">季VIP</span>
            <span class="vip-type" v-else-if="userInfoStore.currentUser.vipType == 3" title="年度VIP">年VIP</span>
            <span class="vip-type" v-else-if="userInfoStore.currentUser.vipType == 4" title="永久VIP">永久VIP</span>
            @{{ userInfoStore.currentUser.username || '未命名用户' }}
            <span class="online-dot" title="在线" v-if="userInfoStore.currentUser.isOnline && !userInfoStore.isMuted"></span>
            <span class="offline-dot" title="离线" v-else-if="!userInfoStore.currentUser.isOnline && !userInfoStore.isMuted"></span>
            <span class="muted-dot" title="已被禁言" v-if="userInfoStore.isMuted">🚫</span>
            <button v-if="isCurrentUser" class="detail-btn" @click="openDetailModal" title="系统详情">📋 详情</button>
          </h3>
          <p>昵称：
            <span class="nickname-span" title="昵称">{{ userInfoStore.currentUser.nickname || '未命名昵称' }}</span>
          </p>
          <p v-if="userInfoStore.isMuted" class="muted-warning">
            ⚠️ 您已被禁言
            <span v-if="userInfoStore.userMuteReason">，原因：{{ userInfoStore.userMuteReason }}</span>
            <span v-if="userInfoStore.userMuteEndTime">，解禁时间：{{ userInfoStore.userMuteEndTime }}</span>
            <span v-if="!userInfoStore.userMuteEndTime">（永久禁言）</span>
          </p>
          <p>IP属地：
            <span class="ip-location-span" title="IP属地">{{ cl(userInfoStore.currentUser.lastLoginLocation ||
              userInfoStore.currentUser.registerLocation) }}</span>
          </p>
          <button v-if="isCurrentUser" class="edit-btn" @click.prevent="handleEditProfile">编辑资料</button>
          <div class="profile-actions">
            <button v-if="!isCurrentUser" @click="handleFriendAction" :class="friendStatus">
              {{ friendButtonText }}
            </button>
            <button v-if="!isCurrentUser" @click="sendPrivateMessage" class="message-btn">
              发送私信
            </button>
          </div>
        </div>
      </div>

      <!-- 资料完善度横幅 -->
      <div v-if="isCurrentUser && profileCompletion?.isComplete === false" class="completion-banner">
        <div class="completion-info">
          <span class="completion-title">📝 资料完善度</span>
          <span class="completion-text">{{ profileCompletion.completed }}/{{ profileCompletion.total }} 项已完成</span>
          <span class="completion-pct">({{ profileCompletion.percentage }}%)</span>
        </div>
        <div class="completion-bar">
          <div class="completion-progress" :style="{ width: profileCompletion.percentage + '%' }"></div>
        </div>
        <span v-if="profileCompletion.remaining > 0" class="completion-hint">还剩 {{ profileCompletion.remaining }}
          项未完成</span>
      </div>
      <div v-else-if="isCurrentUser && profileCompletion?.isComplete" class="completion-banner completed">
        <span v-if="profileCompletion?.claimed">✅ 资料已全部完善！基本资料奖励已领取 (经验+100, 电力+200)</span>
        <span v-else>✅ 资料已全部完善！奖励已自动发放</span>
      </div>

      <div class="profile-details">
        <div class="detail-item"
          :class="{ 'incomplete-field': isCurrentUser && profileCompletion && !profileCompletion.fields?.bio }">
          <span class="label">个人签名 <span class="required-mark"
              v-if="isCurrentUser && profileCompletion && !profileCompletion.fields?.bio">*</span>:</span>
          <span class="value">{{ userInfoStore.currentUser.bio || '这个人很懒，什么都没写~' }}</span>
        </div>
        <div class="detail-item"
          :class="{ 'incomplete-field': isCurrentUser && profileCompletion && !profileCompletion.fields?.birthday }">
          <span class="label">出生日期 <span class="required-mark"
              v-if="isCurrentUser && profileCompletion && !profileCompletion.fields?.birthday">*</span>:</span>
          <span class="value">{{ userInfoStore.currentUser.birthday || '未填写' }}</span>
        </div>
        <div class="detail-item"
          :class="{ 'incomplete-field': isCurrentUser && profileCompletion && !profileCompletion.fields?.hobbies }">
          <span class="label">兴趣爱好 <span class="required-mark"
              v-if="isCurrentUser && profileCompletion && !profileCompletion.fields?.hobbies">*</span>:</span>
          <span class="value">{{ userInfoStore.currentUser.hobbies || '未填写' }}</span>
        </div>
        <div class="detail-item"
          :class="{ 'incomplete-field': isCurrentUser && profileCompletion && !profileCompletion.fields?.favoriteThings }">
          <span class="label">大好物 <span class="required-mark"
              v-if="isCurrentUser && profileCompletion && !profileCompletion.fields?.favoriteThings">*</span>:</span>
          <span class="value">{{ userInfoStore.currentUser.favoriteThings || '未填写' }}</span>
        </div>
        <div class="detail-item"
          :class="{ 'incomplete-field': isCurrentUser && profileCompletion && !profileCompletion.fields?.bloodType }">
          <span class="label">血型 <span class="required-mark"
              v-if="isCurrentUser && profileCompletion && !profileCompletion.fields?.bloodType">*</span>:</span>
          <span class="value">{{ userInfoStore.currentUser.bloodType || '未填写' }}</span>
        </div>
        <div class="detail-item"
          :class="{ 'incomplete-field': isCurrentUser && profileCompletion && !profileCompletion.fields?.constellation }">
          <span class="label">星座 <span class="required-mark"
              v-if="isCurrentUser && profileCompletion && !profileCompletion.fields?.constellation">*</span>:</span>
          <span class="value">{{ userInfoStore.currentUser.constellation || '未填写' }}</span>
        </div>
        <div class="detail-item">
          <span class="label">连续登录天数:</span>
          <span class="value">{{ userInfoStore.currentUser.loginDays || '未填写' }}</span>
        </div>
        <div class="detail-item">
          <span class="label">总登录天数:</span>
          <span class="value">{{ userInfoStore.currentUser.totalLoginDays || '未填写' }}</span>
        </div>
        <div class="detail-item">
          <span class="label">注册地:</span>
          <span class="value">{{ cl(userInfoStore.currentUser.registerLocation) || '未知' }}</span>
        </div>
        <div class="detail-item">
          <span class="label">注册时间:</span>
          <span class="value">{{ userInfoStore.currentUser.createTime || '未知' }}</span>
        </div>
        <div class="detail-item">
          <span class="label">最后更新:</span>
          <span class="value">{{ userInfoStore.currentUser.updateTime || '未知' }}</span>
        </div>

      </div>
    </div>
  </div>

  <el-form class="userInfo-form" ref="userInfoFormRef" :model="userInfo" :rules="rules" v-if="showUserInfoForm">
    <el-button class="closeForm-btn" type="warning" @click="showUserInfoForm = false">关闭</el-button>
    <el-form-item label="用户昵称：" prop="nickname">
      <el-input v-model="userInfo.nickname" placeholder="请输入用户昵称,长度在 2 到 18 个字符" />
    </el-form-item>
    <el-form-item label="性别：" prop="gender">
      <el-select v-model="userInfo.gender" placeholder="请选择性别">
        <el-option label="男" value="男" />
        <el-option label="女" value="女" />
      </el-select>
    </el-form-item>
    <el-form-item label="生日：" prop="birthday">
      <el-date-picker v-model="userInfo.birthday" type="date" value-format="YYYY-MM-DD" placeholder="请选择生日" />
    </el-form-item>
    <el-form-item label="血型：" prop="bloodType">
      <el-select v-model="userInfo.bloodType" placeholder="请选择血型">
        <el-option label="A" value="A" />
        <el-option label="B" value="B" />
        <el-option label="AB" value="AB" />
        <el-option label="O" value="O" />
      </el-select>
    </el-form-item>
    <el-form-item label="星座：" prop="constellation">
      <el-select v-model="userInfo.constellation" placeholder="请选择星座">
        <el-option label="白羊座" value="白羊座" />
        <el-option label="金牛座" value="金牛座" />
        <el-option label="双子座" value="双子座" />
        <el-option label="巨蟹座" value="巨蟹座" />
        <el-option label="狮子座" value="狮子座" />
        <el-option label="处女座" value="处女座" />
        <el-option label="天秤座" value="天秤座" />
        <el-option label="天蝎座" value="天蝎座" />
        <el-option label="射手座" value="射手座" />
        <el-option label="摩羯座" value="摩羯座" />
        <el-option label="水瓶座" value="水瓶座" />
        <el-option label="双鱼座" value="双鱼座" />
      </el-select>
    </el-form-item>
    <el-form-item label="兴趣爱好：" prop="hobbies">
      <el-input v-model="userInfo.hobbies" style="width: 340px" :rows="3" type="textarea" placeholder="请输入你的兴趣爱好" />
    </el-form-item>
    <el-form-item label="大好物：" prop="favoriteThings">
      <el-input v-model="userInfo.favoriteThings" style="width: 340px" :rows="5" type="textarea"
        placeholder="请输入你的最爱❤" />
    </el-form-item>
    <el-form-item label="个人签名：" prop="bio">
      <el-input v-model="userInfo.bio" style="width: 340px" :rows="6" type="textarea" placeholder="请输入你的个人签名" />
    </el-form-item>
    <el-button class="submitBtn" type="primary" @click="submitForm()">提交</el-button>
    <el-button class="cancelBtn" @click="cancelForm()">取消</el-button>
  </el-form>

  <!-- 系统详情弹窗 -->
  <el-dialog v-model="showDetailModal" title="📊 系统详情" width="75%" top="5vh">
    <el-tabs type="border-card">
      <el-tab-pane label="等级经验表">
        <table class="config-table">
          <thead>
            <tr>
              <th>等级</th>
              <th>所需累计经验</th>
              <th>特权</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(exp, level) in configInfo?.levelExpMap" :key="level">
              <td>Lv.{{ level }}</td>
              <td>{{ exp }}</td>
              <td>{{ (configInfo?.levelPrivileges[level] || []).join('、') }}</td>
            </tr>
          </tbody>
        </table>
      </el-tab-pane>
      <el-tab-pane label="经验值配置">
        <table class="config-table">
          <thead>
            <tr>
              <th>行为</th>
              <th>基础经验</th>
              <th>每日上限</th>
              <th>状态</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(detail, key) in configInfo?.expActions" :key="key">
              <td>{{ detail.name }}</td>
              <td>+{{ detail.baseExp }}</td>
              <td>{{ detail.dailyLimit === 0 ? '无限' : detail.dailyLimit === -1 ? '仅有一次' : detail.dailyLimit + '次' }}
              </td>
              <td>{{ featureStatusText(key) }}</td>
            </tr>
          </tbody>
        </table>
      </el-tab-pane>
      <el-tab-pane label="电力值配置">
        <table class="config-table coin-table">
          <thead>
            <tr>
              <th>行为</th>
              <th>基础电力</th>
              <th>每日上限</th>
              <th>当前进度</th>
              <th>状态</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(detail, key) in configInfo?.coinActions" :key="key"
              :class="{ 'limit-reached': isDailyLimitReached(key, detail.dailyLimit), 'has-progress': getTodayCount(key) > 0 }">
              <td><span class="action-name">{{ detail.name }}</span></td>
              <td class="coin-val">+{{ detail.baseCoin }}⚡️</td>
              <td>{{ detail.dailyLimit === 0 ? '无限' : detail.dailyLimit === -1 ? '仅有一次' : detail.dailyLimit + '次' }}
              </td>
              <td class="progress-cell">
                <template v-if="detail.dailyLimit > 0">
                  <span class="progress-text" :class="{ 'progress-full': getTodayCount(key) >= detail.dailyLimit }">
                    {{ getTodayCount(key) }}/{{ detail.dailyLimit }}
                  </span>
                  <span v-if="getTodayCount(key) >= detail.dailyLimit" class="limit-tag">已完成每日限额</span>
                </template>
                <template v-else-if="detail.dailyLimit === -1">
                  <span v-if="profileCompletion?.isComplete" class="progress-text progress-full">已完成</span>
                  <span v-else class="progress-text idle-text">进行中</span>
                </template>
                <span v-else class="progress-text">—</span>
              </td>
              <td>{{ featureStatusText(key) }}</td>
            </tr>
          </tbody>
        </table>
        <div class="download-cost-info">
          <p>🖼️ 图片下载消耗（新作品3天内）：{{ configInfo?.imageDownloadCost || 20 }}⚡️/次</p>
          <p>🎬 视频下载消耗：{{ configInfo?.videoDownloadCost }}⚡️/次</p>
          <p class="vip-free-hint">VIP用户免费下载</p>
          <p class="revenue-hint">💡 下载收益规则：消费电力的等额电力将奖励给资源上传者（自己下载自己的作品除外），并发送系统通知</p>
        </div>
      </el-tab-pane>
      <el-tab-pane label="上传限制">
        <table class="config-table">
          <thead>
            <tr>
              <th>用户类型</th>
              <th>每日上传上限</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td>普通用户</td>
              <td>{{ configInfo?.uploadLimits?.normal }}次</td>
            </tr>
            <tr>
              <td>月度VIP</td>
              <td>{{ configInfo?.uploadLimits?.vipMonthly }}次</td>
            </tr>
            <tr>
              <td>季度VIP</td>
              <td>{{ configInfo?.uploadLimits?.vipQuarterly }}次</td>
            </tr>
            <tr>
              <td>年度VIP</td>
              <td>{{ configInfo?.uploadLimits?.vipYearly }}次</td>
            </tr>
            <tr>
              <td>终身VIP</td>
              <td>无限</td>
            </tr>
          </tbody>
        </table>
        <p style="margin-top:10px;">VIP经验加成：{{ configInfo?.vipExpMultiplier }}x</p>
      </el-tab-pane>
      <el-tab-pane label="群聊限制">
        <p>普通用户最多创建 {{ configInfo?.groupLimits?.maxGroupsNormal }} 个群</p>
        <p>VIP用户最多创建 {{ configInfo?.groupLimits?.maxGroupsVip }} 个群</p>
        <p>群最大成员数：{{ configInfo?.groupLimits?.groupMaxMembers }} 人</p>
      </el-tab-pane>
      <el-tab-pane label="头像框">
        <p>7级专属「水墨丹青」头像框：</p>
        <img v-if="configInfo?.rainbowFrameUrl" :src="configInfo.rainbowFrameUrl"
          style="width:100px;height:100px;border-radius:50%;" />
      </el-tab-pane>
    </el-tabs>
  </el-dialog>

  <!-- 电力记录弹窗 -->
  <el-dialog v-model="showCoinHistory" title="⚡️ 电力流水记录" width="65%" top="5vh">
    <el-table :data="coinRecords" stripe max-height="400" style="width:100%;font-size:13px">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column label="类型" width="80">
        <template #default="{ row }">
          <span :class="row.transactionType === 'earn' ? 'coin-earn' : 'coin-spend'">
            {{ row.transactionType === 'earn' ? '赚取' : row.transactionType === 'spend' ? '消费' : '奖励' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="金额" width="100">
        <template #default="{ row }">
          <span :class="row.amount >= 0 ? 'coin-earn' : 'coin-spend'">
            {{ row.amount >= 0 ? '+' : '' }}{{ row.amount }}⚡️
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="balanceAfter" label="余额" width="100">
        <template #default="{ row }">{{ row.balanceAfter }}⚡️</template>
      </el-table-column>
      <el-table-column prop="businessType" label="业务类型" width="110">
        <template #default="{ row }">
          {{ businessLabel(row.businessType) }}
        </template>
      </el-table-column>
      <el-table-column prop="description" label="描述" min-width="180" show-overflow-tooltip />
      <el-table-column prop="createTime" label="时间" width="160" />
    </el-table>
    <template #footer>
      <el-button @click="showCoinHistory = false">关闭</el-button>
    </template>
  </el-dialog>

  <!-- 每日经验/积分统计弹窗 -->
  <el-dialog v-model="showDailyStats" title="📊 每日经验/积分统计" width="55%" top="8vh">
    <el-table :data="dailyStatsList" stripe max-height="380" style="width:100%;font-size:13px">
      <el-table-column label="行为" width="130">
        <template #default="{ row }">{{ actionLabel(row.actionType) }}</template>
      </el-table-column>
      <el-table-column label="次数" width="80" align="center">
        <template #default="{ row }">
          <span :class="row.dailyLimit > 0 && row.expCount >= row.dailyLimit ? 'full-text' : ''">
            {{ row.expCount }}{{ row.dailyLimit > 0 ? '/' + row.dailyLimit : row.dailyLimit === -1 ? '次' : '' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="基础经验" width="80" align="center">
        <template #default="{ row }">+{{ row.baseExp || 0 }}</template>
      </el-table-column>
      <el-table-column label="总经验" width="90" align="center">
        <template #default="{ row }" v-slot="{ row }">{{ row.totalExp || 0 }}</template>
      </el-table-column>
      <el-table-column label="基础电力" width="80" align="center">
        <template #default="{ row }">+{{ row.baseCoin || 0 }}⚡️</template>
      </el-table-column>
      <el-table-column label="总电力" width="90" align="center">
        <template #default="{ row }">{{ row.totalCoin || 0 }}⚡️</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <span v-if="row.dailyLimit === -1">
            <span v-if="row.expCount > 0 || row.coinCount > 0" class="full-text">已完成</span>
            <span v-else class="idle-text">未开始</span>
          </span>
          <span v-else-if="row.dailyLimit > 0 && row.coinCount >= row.dailyLimit" class="full-text">已达上限</span>
          <span v-else-if="row.expCount > 0" class="active-text">进行中</span>
          <span v-else class="idle-text">未开始</span>
        </template>
      </el-table-column>
    </el-table>
    <div v-if="dailyStatsList.length === 0" style="text-align:center;color:#999;padding:30px;">今日暂无数据，快去参与互动吧~</div>
    <template #footer><el-button @click="showDailyStats = false">关闭</el-button></template>
  </el-dialog>

  <!-- 电力获得提示 -->
  <CoinToast />
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useUserInfoStore } from '@/stores/userInfo.js'
import request from '@/utils/requests'
import { ElMessage, ElMessageBox } from 'element-plus'
import { updateUserInfoService, getConfigInfoService, getProfileCompletionService, claimProfileCompletionRewardService, getTodayActionCounts, getTodayDailyStats } from '@/api/user.js'
import { getAllFramesWithStatus, changeAvatarFrame, unlockAvatarFrame } from '@/api/avatarFrame'
import CoinToast from '@/components/CoinToast.vue'
import { useGlobalCoinToast } from '@/composables/useCoinToast'
import FrameCategory from '@/views/FrameCategory.vue'
import { toChineseLocation } from '@/utils/locationMap'


const userInfoStore = useUserInfoStore()
const props = defineProps({
  userData: {
    type: Object,
    required: true
  },
  contentType: String,
  targetUser: Object
});

const emit = defineEmits([
  'contentChanged',  // 对应父组件的 @content-changed
  'openLightbox',    // 对应父组件的 @open-lightbox
  'playVideo'        // 对应父组件的 @play-video
]);

const showFrameSelector = ref(false)
const currentFrame = ref(null)
const allFrames = ref([])

// 系统详情弹窗状态
const showDetailModal = ref(false)
const configInfo = ref(null)
const todayCounts = ref({})
const profileCompletion = ref(null)
const coinToast = useGlobalCoinToast()

// 电力流水记录
const showCoinHistory = ref(false)
const coinRecords = ref([])
const openCoinHistory = async () => {
  showCoinHistory.value = true
  try {
    const res = await request.get('/user/points/records', { params: { page: 1, size: 100 } })
    if (res.code === 0) {
      coinRecords.value = Array.isArray(res.data) ? res.data : (res.data?.list || res.data?.records || [])
    }
  } catch (e) { /* ignore */ }
}
const businessLabel = (type) => {
  const map = {
    download: '下载', download_revenue: '下载收益', upload: '上传', like_sended: '点赞',
    comment: '评论', share: '分享', watch_video: '看视频', daily_login: '登录', complete_profile: '完善资料',
    invite: '邀请', vip_purchase: 'VIP购买', comment_like: '点赞评论', chat_message: '聊天消息'
  }
  return map[type] || type || '—'
}

// 每日经验/积分统计
const showDailyStats = ref(false)
const dailyStatsList = ref([])
const openDailyStats = async () => {
  showDailyStats.value = true
  try {
    const res = await getTodayDailyStats()
    if (res.code === 0) dailyStatsList.value = res.data || []
  } catch (e) { /* ignore */ }
}
const actionLabel = (type) => {
  const map = {
    upload: '上传作品', like_sended: '主动点赞', comment: '发表评论', daily_login: '每日登录',
    share: '分享作品', watch_video: '观看视频', complete_profile: '完善资料', invite: '邀请好友', vip_purchase: '购买VIP',
    comment_like: '点赞评论', chat_message: '聊天消息'
  }
  return map[type] || type || '—'
}

// 分类后的头像框
const categorizedFrames = computed(() => {
  return {
    levelFrames: allFrames.value.filter(f => f.requiredLevel > 0),
    vipFrames: allFrames.value.filter(f => f.requiredVipType > 0),
    loginFrames: allFrames.value.filter(f => f.requiredDays > 0),
    defaultFrames: allFrames.value.filter(f => f.requiredLevel === 0 &&
      f.requiredVipType === 0 &&
      f.requiredDays === 0)
  }
})

//判断用户有没有达到解锁头像框的条件
// 解锁头像框（FrameCategory 组件 emit 触发）
const handleUnlockFrame = async (frame) => {
  try {
    const res = await unlockAvatarFrame(frame.id)
    if (res.code === 0) {
      await loadAllFrames()
      // 同步更新 store 中的 avatarFrame
      const usingFrame = allFrames.value.find(f => f.isUsing)
      if (usingFrame) {
        userInfoStore.currentUser.avatarFrame = usingFrame.url
      }
      ElMessage.success('头像框解锁成功')
    } else {
      ElMessage.error(res.msg || '解锁失败')
    }
  } catch (error) {
    ElMessage.error('解锁失败')
  }
}

// 加载所有头像框（带状态）
const loadAllFrames = async () => {
  try {
    const res = await getAllFramesWithStatus()
    allFrames.value = res.data

    // 设置当前使用的头像框
    const usingFrame = res.data.find(f => f.isUsing)
    if (usingFrame) {
      currentFrame.value = usingFrame.url
    }
  } catch (error) {
    console.error('获取头像框失败:', error)
  }
}

// 更换头像框
const selectFrame = async (frame) => {
  if (!frame.unlocked) {
    ElMessage.warning(getUnlockRequirement(frame))
    return
  }

  try {
    await changeAvatarFrame(frame.id)
    currentFrame.value = frame.url
    userInfoStore.currentUser.avatarFrame = frame.url
    showFrameSelector.value = false
    ElMessage.success('头像框更换成功')
    await loadAllFrames() // 刷新列表
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '更换失败')
  }
}

// 获取解锁条件描述
const getUnlockRequirement = (frame) => {
  const requirements = []
  if (frame.requiredLevel > 0) {
    requirements.push(`等级达到 Lv${frame.requiredLevel}`)
  }
  if (frame.requiredVipType > 0) {
    requirements.push(`VIP等级达到 ${frame.requiredVipType}`)
  }
  if (frame.requiredDays > 0) {
    requirements.push(`累计登录 ${frame.requiredDays}天`)
  }
  return `解锁条件: ${requirements.join(' 或 ')}`
}

onMounted(() => {
  loadAllFrames()
})

onUnmounted(() => {
  if (todayCountsTimer) {
    clearInterval(todayCountsTimer)
    todayCountsTimer = null
  }
})

// 等级经验映射表
const levelExpMap = {
  1: 0,
  2: 1000,
  3: 3000,
  4: 7000,
  5: 15000,
  6: 31000,
  7: 81000
}

// 获取等级经验的方法
const getLevelExp = (level) => {
  return levelExpMap[level] || 0
}

// 计算属性
const currentExp = computed(() => {
  return userInfoStore.currentUser?.exp || 0
})

const currentLevel = computed(() => {
  return userInfoStore.currentUser?.level || 1
})

const nextLevelExp = computed(() => {
  return getLevelExp(currentLevel.value + 1)
})

const expPercentage = computed(() => {
  const exp = currentExp.value
  const level = currentLevel.value

  // 获取当前等级所需经验
  const currentLevelExp = getLevelExp(level)
  // 获取下一等级所需经验
  const nextExp = getLevelExp(level + 1)

  // 满级情况
  if (level >= 7) return 100

  // 防止除零错误
  if (nextExp <= currentLevelExp) return 100

  // 计算百分比
  const percentage = ((exp - currentLevelExp) / (nextExp - currentLevelExp)) * 100
  return Math.round(percentage * 100) / 100 // 保留两位小数
})

const userInfo = ref({ ...userInfoStore.currentUser })

const formatCoinBalance = (balance) => {
  // 如果balance不存在或为0，显示0
  if (!balance && balance !== 0) return '0'
  // 转换为数字并格式化
  return Number(balance).toLocaleString('en-US')
}

const showUserInfoForm = ref(false)
const userInfoFormRef = ref(null)

const rules = {
  nickname: [
    { required: false, message: '请输入用户昵称' },
    { min: 2, max: 18, message: '用户昵称长度在 2 到 18 个字符', trigger: 'blur' }
  ],
  hobbies: [
    { required: false, message: '请输入兴趣爱好' },
    { min: 1, max: 66, message: '兴趣爱好长度在 1 到 66 个字符', trigger: 'blur' }
  ],
  favoriteThings: [
    { required: false, message: '请输入大好物' },
    { min: 1, max: 66, message: '大好物长度在 1 到 66 个字符', trigger: 'blur' }
  ],
  bio: [
    { required: false, message: '请输入个人签名' },
    { min: 1, max: 923, message: '个人签名长度在 1 到 923 个字符', trigger: 'blur' }
  ]
}

const defaultAvatar = computed(() => userInfoStore.currentUser.avatar)

const cl = (loc) => toChineseLocation(loc)
const isCurrentUser = computed(() => userInfoStore.currentUser.id === props.userData?.id)
const friendStatus = computed(() => {
  if (isCurrentUser.value) return ''
  if (!props.userData?.id) return 'add'
  if (userInfoStore.isFriend(props.userData.id)) return 'friend'
  if (userInfoStore.hasPendingRequest(props.userData.id)) return 'pending'
  return 'add'
})

const friendButtonText = computed(() => {
  switch (friendStatus.value) {
    case 'friend': return '已添加'
    case 'pending': return '请求中'
    default: return '添加好友'
  }
})

// 进度轮询定时器
let todayCountsTimer = null
const POLL_INTERVAL = 8000 // 8秒刷新一次

const fetchTodayCountsData = async () => {
  try {
    const res = await getTodayActionCounts()
    if (res.code === 0) todayCounts.value = res.data || {}
  } catch (e) { /* ignore */ }
}

/** 打开系统详情弹窗 */
const openDetailModal = async () => {
  showDetailModal.value = true
  if (!configInfo.value) {
    try {
      const res = await getConfigInfoService()
      if (res.code === 0) configInfo.value = res.data
    } catch (e) { /* ignore */ }
  }
  fetchTodayCountsData()
  fetchProfileCompletion()
  // 弹窗打开期间定时轮询进度数据
  if (todayCountsTimer) clearInterval(todayCountsTimer)
  todayCountsTimer = setInterval(fetchTodayCountsData, POLL_INTERVAL)
}

// 弹窗关闭时停止轮询
watch(showDetailModal, (val) => {
  if (!val && todayCountsTimer) {
    clearInterval(todayCountsTimer)
    todayCountsTimer = null
  }
})

/** 获取今日某行为的执行次数 */
const getTodayCount = (key) => todayCounts.value?.[key] || 0

/** 判断是否达到每日上限 */
const isDailyLimitReached = (key, limit) => limit > 0 && (todayCounts.value?.[key] || 0) >= limit

/** 功能状态文本 */
const featureStatusText = (key) => {
  const status = configInfo.value?.featureStatus
  if (!status) return ''
  if (key === 'invite' || key === 'vip_purchase') {
    return status[key] === false ? '暂不支持该功能' : '已开放'
  }
  return '已开放'
}

/** 获取资料完善度 */
const fetchProfileCompletion = async () => {
  try {
    const res = await getProfileCompletionService()
    if (res.code === 0) {
      profileCompletion.value = res.data
      // 仅当资料完整且从未领取过时自动领取奖励
      if (res.data.isComplete && !res.data.claimed) {
        claimCompletionReward()
      }
    }
  } catch (e) { console.error('获取资料完善度失败:', e) }
}

/** 领取资料完善奖励 */
const claimCompletionReward = async () => {
  try {
    const res = await claimProfileCompletionRewardService()
    if (res.code === 0 && res.data) {
      coinToast.show(res.data.coinAwarded, res.data.message)
      // 更新本地领取状态，避免重复展示未领取状态
      if (profileCompletion.value) {
        profileCompletion.value.claimed = true
      }
      // 刷新用户数据，确保经验和电力值及时更新
      try {
        const userRes = await request.get('/user/userInfo')
        if (userRes?.code === 0 && userRes.data) {
          userInfoStore.setInfo(userRes.data)
        }
      } catch { /* ignore */ }
    } else {
      console.error('领取奖励失败:', res.msg)
    }
  } catch (e) { console.error('领取奖励请求异常:', e) }
}

const handleFriendAction = () => {
  if (!props.userData?.id) return

  if (friendStatus.value === 'add') {
    userInfoStore.sendFriendRequest(props.userData.id)
  } else if (friendStatus.value === 'pending') {
    userInfoStore.cancelFriendRequest(props.userData.id)
  } else {
    userInfoStore.removeFriend(props.userData.id)
  }
}

const sendPrivateMessage = () => {
  if (props.userData?.id) {
    userInfoStore.openPrivateChat(props.userData.id)
  }
}

const handleEditProfile = () => {
  showUserInfoForm.value = true
}

// 提交表单
const submitForm = async () => {
  // 验证表单
  if (!userInfoFormRef.value) return
  await userInfoFormRef.value.validate()
  //调用接口更新用户信息
  // 示例：检查数据
  try {
    // userInfo.value.status = "active"
    let result = await updateUserInfoService(userInfo.value)
    // 示例：检查数据
    if (result.code === 0) {
      ElMessage.success(result.msg ? result.msg : '更新成功')
      //修改pinia中的currentUser
      userInfoStore.setInfo(userInfo.value)
      showUserInfoForm.value = false
      //如果用户未完善资料，刷新资料完善度并自动领取奖励
      fetchProfileCompletion()

    } else {
      ElMessage.error(result.msg ? result.msg : '更新失败')
    }
  } catch (err) {
    ElMessage.error('更新失败')
  }
}

// 取消编辑
const cancelForm = () => {
  // 在这里处理表单重置的逻辑
  ElMessageBox.confirm('取消将丢失未保存的编辑，是否继续？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    // 重置表单
    userInfo.value = { ...userInfoStore.currentUser }
    showUserInfoForm.value = false
  }).catch(() => {
    // 取消操作
    ElMessage({
      type: 'info',
      message: '已取消'
    })
  })
}

</script>


<style scoped>
/* Your existing styles remain the same */


.profile-card {
  background: white;
  border-radius: 15px;
  padding: 20px;
  height: 100%;
  box-shadow: 0 4px 15px rgba(255, 182, 193, 0.3);

}

.profile-header {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
}

.profile-header h3 {
  color: rgb(250, 173, 215);
  font-family: 'Lucida Sans', 'Lucida Sans Regular', 'Lucida Grande', 'Lucida Sans Unicode', Geneva, Verdana, sans-serif;
  font-style: italic;
  font-size: 17px;
  font-weight: bold;
  text-shadow: 2px 2px 4px rgba(43, 230, 52, 0.8);
  user-select: none;
}

.vip-type {
  font-size: 17px;
  color: #08dbb8;
  margin-right: 10px;
  font-weight: bold;
  font-style: italic;
  font-family: Verdana, Geneva, Tahoma, sans-serif;
  text-shadow: 2px 2px 4px rgba(234, 104, 252, 0.8);
  user-select: none;
}

p {
  margin: 0 0 10px;
  font-size: 16px;
  font-family: 'Lucida Sans', 'Lucida Sans Regular', 'Lucida Grande', 'Lucida Sans Unicode', Geneva, Verdana, sans-serif;
  font-style: italic;
  font-weight: bold;
  color: rgb(233, 129, 193);
  text-shadow: 2px 2px 4px rgba(119, 235, 225, 0.7);
  user-select: none;
}

.nickname-span {
  color: #8a99eb;
  margin: 0 0 10px;
  font-size: 16px;
}

.ip-location-span {
  color: #07aa3d;
  border-radius: 35%;
  margin: 0 0 10px;
  font-size: 13px;
}

.online-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  background: #4caf50;
  border-radius: 50%;
}

.offline-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  background: #999;
  border-radius: 50%;
}

/* 头像容器 */
.avatar-container {
  position: relative;
  width: 80px;
  height: 80px;
  margin-right: 30px;
}

/* 头像 */
.profile-avatar {
  width: 70%;
  height: 70%;
  margin-left: 23px;
  margin-top: 8px;
  border-radius: 50%;
  object-fit: cover;
}

/* 头像框 */
.avatar-frame {
  position: absolute;
  top: -13px;
  left: 1px;
  width: 120%;
  height: 120%;
  pointer-events: none;
  opacity: 0.8;
}

/* 更换头像框按钮 */
.change-frame-btn {
  margin-top: 25px;
  margin-left: 10px;
  padding: 2px 5px;
  background-color: #25b495;
  color: white;
  border: none;
  border-radius: 15px;
  cursor: pointer;
  font-size: 11px;
  transition: all 0.3s;
}

.change-frame-btn:hover {
  background-color: #ff8c00;
}

.profile-actions {
  margin-top: 10px;
  display: flex;
  gap: 10px;
}

.profile-actions button {
  padding: 5px 12px;
  border-radius: 15px;
  border: none;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.profile-actions button.add {
  background: #ff69b4;
  color: white;
}

.profile-actions button.pending {
  background: #ffb6c1;
  color: white;
}

.profile-actions button.friend {
  background-color: #f0f0f0;
  color: #666;
}

.profile-actions button.message-btn {
  background-color: white;
  color: #ff69b4;
  border: 1px solid #ff69b4;
}

.profile-details {
  max-height: 450px;
  overflow-y: auto;
  padding-right: 8px;
}


.detail-item {
  display: flex;
  margin-bottom: 10px;
  padding: 8px 0;
  border-bottom: 1px dashed #ffb6c1;
}

.label {
  font-weight: bold;
  color: #ff69b4;
  width: 100px;
}

.value {
  color: #666666;
  flex: 1;
}

.content-tabs {
  display: flex;
  border-bottom: 1px solid #ffb6c1;
  margin: 20px 0 15px;
}

.content-tabs button {
  background: none;
  border: none;
  padding: 8px 16px;
  margin-right: 5px;
  border-radius: 5px 5px 0 0;
  cursor: pointer;
  color: #ff69b4;
  transition: all 0.3s;
}

.content-tabs button.active {
  background-color: #ffb6c1;
  color: white;
}

.profile-content-show {
  margin-top: 15px;
}

.edit-btn {
  background-color: rgb(93, 194, 106);
  color: #ff69b4;
  padding: 5px 12px;
  border-radius: 15px;
  border: none;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.edit-btn:hover {
  background-color: #ff69b4;
  color: white;
}

/* 新增的等级和进度条样式 */
.level-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-left: 20px;
  margin-right: 30px;
  min-width: 100px;
}

.profile-gender {
  color: #e2579d;
  font-size: 25px;
  font-weight: bold;
  text-shadow: 3px 3px 4px rgba(16, 224, 44, 0.8);
}

.level-display {
  font-size: 18px;
  font-weight: bold;
  font-family: 'Times New Roman', Times, serif;
  font-style: italic;
  color: #ff69b4;
  margin-bottom: 5px;
}

.exp-display {
  font-size: 12px;
  color: #666;
  margin-bottom: 3px;
}

.exp-bar {
  width: 100%;
  height: 8px;
  background-color: #f0f0f0;
  border-radius: 4px;
  overflow: hidden;
}

.exp-progress {
  height: 100%;
  background: linear-gradient(to right, #ff69b4, #ff8c00);
  transition: width 0.5s ease;
}

.profile-coinBalance {
  font-size: 18px;
  font-weight: bold;
  font-family: 'Times New Roman', Times, serif;
  font-style: italic;
  color: #ff69b4;
  margin-top: 3px;
}

/* 更改用户信息表单的样式 */
.userInfo-form {
  position: absolute;
  margin: 40px auto;
  top: -80px;
  left: 300px;
  background-image: url(../assets/images/editUserInfoBG.jpg);
  border-radius: 20px;
  background-size: cover;
  opacity: 90%;
  width: 550px;
  height: 800px;
  box-shadow: 0 4px 20px rgba(233, 38, 217, 0.7);
  z-index: 1000;

}

/* 修改后的深度选择器写法 */
.userInfo-form:deep(.el-form-item__label) {
  font-size: 14px;
  font-weight: bold;
  font-style: italic;
  color: #167ff8;
  text-shadow: 2px 2px 3px rgba(228, 68, 161, 0.7);
  width: 100px;
  text-align: right;
  padding-right: 12px;
  flex-shrink: 0;
}

.userInfo-form:deep(.el-form-item__content) {
  flex: 1;
  min-width: 0;
}

/* 调整整个表单的布局 */
.userInfo-form:deep(.el-form-item) {
  display: flex;
  align-items: center;
  margin-top: 25px;
  margin-left: -15px;
}

/* 调整输入框宽度 */
.userInfo-form:deep(.el-input),
.userInfo-form:deep(.el-select),
.userInfo-form:deep(.el-date-editor) {
  width: 60%;
}

.userInfo-form:deep(.el-textarea__inner) {
  width: 80%;
}


/* 关闭表单按钮 */
.closeForm-btn {
  position: absolute;
  top: 5px;
  right: 10px;
  border-radius: 15px;
  color: aqua;
  background-color: rgb(129, 151, 224);
  border: none;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
  z-index: 1001;
}

.closeForm-btn:hover {
  background-color: #ff69b4;
  color: white;
}

.submitBtn {
  position: relative;
  left: 130px;
  bottom: -20px;
  background-color: rgb(93, 194, 106);
  color: #ff69b4;
  padding: 5px 12px;
  border-radius: 15px;
  border: none;
  cursor: pointer;
  font-size: 18px;
  transition: all 0.3s;
}

.submitBtn:hover {
  background-color: #ff69b4;
  color: white;
}

.cancelBtn {
  position: relative;
  left: 220px;
  bottom: -20px;
  background-color: rgb(204, 169, 169);
  color: #ff69b4;
  padding: 5px 12px;
  border-radius: 15px;
  border: none;
  cursor: pointer;
  font-size: 18px;
  transition: all 0.3s;
}

.cancelBtn:hover {
  background-color: #ff69b4;
  color: white;
}

/* 详情按钮 */
.detail-btn {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
  border: none;
  border-radius: 12px;
  padding: 2px 10px;
  font-size: 12px;
  cursor: pointer;
  margin-left: 8px;
  vertical-align: middle;
  transition: transform 0.2s;
}

.detail-btn:hover {
  transform: scale(1.08);
}

/* 资料完善度横幅 */
.completion-banner {
  background: linear-gradient(135deg, #fff7e6, #ffe7ba);
  border: 1px solid #ffd591;
  border-radius: 10px;
  padding: 12px 20px;
  margin: 12px 0;
}

.completion-banner.completed {
  background: linear-gradient(135deg, #f6ffed, #d9f7be);
  border-color: #b7eb8f;
}

.completion-info {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 6px;
}

.completion-title {
  font-weight: bold;
  color: #d46b08;
}

.completion-text {
  color: #555;
  font-size: 14px;
}

.completion-pct {
  color: #fa8c16;
  font-weight: bold;
}

.completion-bar {
  height: 6px;
  background: #ffe7ba;
  border-radius: 3px;
  overflow: hidden;
}

.completion-progress {
  height: 100%;
  background: linear-gradient(90deg, #fa8c16, #faad14);
  border-radius: 3px;
  transition: width 0.6s;
}

.completion-hint {
  font-size: 12px;
  color: #999;
}

/* 未完成字段高亮 */
.incomplete-field .label {
  color: #fa8c16;
}

.required-mark {
  color: #ff4d4f;
  font-weight: bold;
  margin-left: 2px;
}

/* 系统详情配置表格 */
.config-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

.config-table th {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
  padding: 10px 12px;
  text-align: left;
  border-bottom: 2px solid #5a6fd6;
  font-weight: 600;
}

.config-table td {
  padding: 8px 12px;
  border-bottom: 1px solid #f0f0f0;
}

.config-table tbody tr:hover {
  background: #f5f0ff;
}

.config-table .coin-val {
  color: #1890ff;
  font-weight: bold;
}

.config-table .action-name {
  color: #333;
  font-weight: 500;
}

/* 进度相关样式 */
.progress-cell {
  text-align: center;
}

.progress-text {
  font-weight: 600;
  color: #52c41a;
}

.progress-text.progress-full {
  color: #ff4d4f;
}

.limit-tag {
  font-size: 11px;
  color: #ff4d4f;
  margin-left: 6px;
  font-style: italic;
}

.has-progress td {
  background: #f6ffed;
}

.limit-reached td {
  background: #fff2f0;
}

/* 下载消耗信息 */
.download-cost-info {
  margin-top: 16px;
  padding: 12px 16px;
  background: linear-gradient(135deg, #fff7e6, #fff2f0);
  border: 1px solid #ffd591;
  border-radius: 8px;
  font-size: 13px;
}

.download-cost-info p {
  margin: 4px 0;
  color: #d46b08;
}

.download-cost-info .vip-free-hint {
  color: #52c41a;
  font-weight: bold;
  font-style: italic;
}

.revenue-hint {
  color: #1890ff !important;
  font-style: italic;
  font-weight: 500;
}

/* 电力记录按钮 */
.coin-history-btn {
  background: none;
  border: 1px solid #d9d9d9;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
  padding: 1px 5px;
  margin-left: 4px;
  opacity: 0.6;
  transition: opacity 0.2s;
}

.coin-history-btn:hover {
  opacity: 1;
  background: #f0f0f0;
}

/* 电力记录表格颜色 */
.coin-earn {
  color: #52c41a;
  font-weight: 600;
}

.coin-spend {
  color: #ff4d4f;
  font-weight: 600;
}

/* 每日统计 */
.full-text {
  color: #ff4d4f;
  font-weight: 600;
}

.active-text {
  color: #52c41a;
  font-weight: 500;
}

.idle-text {
  color: #999;
}

/* 禁言状态指示 */
.muted-dot {
  display: inline-block;
  font-size: 14px;
  margin-left: 6px;
  vertical-align: middle;
  cursor: help;
}

.muted-warning {
  color: #faad14;
  font-size: 13px;
  font-weight: 500;
  margin: 4px 0 0 0;
  padding: 4px 10px;
  background: #fffbe6;
  border: 1px solid #ffe58f;
  border-radius: 4px;
  display: inline-block;
}
</style>