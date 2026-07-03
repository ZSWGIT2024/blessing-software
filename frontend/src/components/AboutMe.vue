<template>
  <div class="about-me-page">
    <!-- 动态背景 -->
    <div class="bg-decoration">
      <div class="bg-blob bg-blob-1"></div>
      <div class="bg-blob bg-blob-2"></div>
      <div class="bg-blob bg-blob-3"></div>
    </div>

    <!-- 标题 -->
    <div class="page-header">
      <div class="header-ornament"></div>
      <h1 class="page-title">关 于 我</h1>
      <p class="page-subtitle">了解作者 · 网站公告 · 支持我们</p>
      <div class="header-line"></div>
    </div>

    <!-- Tab 切换栏 -->
    <div class="tab-bar">
      <div class="tab-slider-bg" :style="{ transform: `translateX(${activeIndex * 100}%)` }"></div>
      <button
        v-for="(tab, i) in tabs"
        :key="tab.key"
        :class="['tab-btn', { active: activeTab === tab.key }]"
        @click="switchTab(i)"
      >
        <i :class="'iconfont ' + tab.icon"></i>
        <span>{{ tab.label }}</span>
      </button>
    </div>

    <!-- Tab 内容滑块 -->
    <div class="tab-slider-viewport">
      <div class="tab-slider-track" :style="{ transform: `translateX(-${activeIndex * 100}%)` }">
        <!-- Tab 1: 作者信息 -->
        <div class="tab-panel">
          <div class="author-card">
            <div class="author-visual">
              <div class="avatar-ring">
                <div class="author-avatar">
                  <img :src="authorAvatar" alt="作者头像" />
                </div>
              </div>
              <div class="author-sparkle">✦</div>
            </div>
            <h2 class="author-name">管理员-永远@加藤惠の二次程序猿</h2>
            <p class="author-tag">程序员 · 二次元爱好者 · AI绘画创作者</p>
            <div class="author-divider"><span></span></div>
            <div class="author-bio">
              <p>大家好，我是一名普通程序员，平时喜欢二次元文化，热衷于动漫、游戏相关的内容创作。</p>
              <p>工作之余，我会研究<em>AIGC</em>（AI生成内容）技术，不定时使用AI绘画技术创作一些动漫、游戏类的同人插画并分享出来，希望能和大家一起交流学习。</p>
              <p>这个网站是我利用闲暇时间搭建的，初衷是建立一个专注于AI绘画作品分享和讨论的社区。如果您也对这些感兴趣，欢迎常来看看！</p>
              <p>如果您喜欢我的作品或者觉得这个网站对您有帮助，欢迎打赏支持，<strong>您的鼓励是我持续创作的动力</strong>！</p>
            </div>
            <div class="author-social">
              <a href="mailto:2977025339@qq.com" class="social-link">
                <i class="iconfont icon-youxiang"></i>
                <span>2977025339@qq.com</span>
              </a>
            </div>
          </div>
        </div>

        <!-- Tab 2: 用户公告 -->
        <div class="tab-panel">
          <div class="announcement-card">
            <div class="announcement-icon-wrap">
              <i class="iconfont icon-xiaoxi"></i>
            </div>
            <h2 class="announcement-title">网站公告</h2>
            <div class="author-divider"><span></span></div>
            <div class="announcement-content">
              <p class="announcement-lead">欢迎来到 <strong>惠天下</strong>！</p>
              <p>本网站是一个专注于AI绘画作品分享和讨论的学习社区，我们欢迎所有志同道合的朋友加入。</p>
              <div class="feature-grid">
                <div class="feature-item">
                  <span class="feature-icon">🖼️</span>
                  <span>浏览和欣赏各种AI绘画作品</span>
                </div>
                <div class="feature-item">
                  <span class="feature-icon">🎨</span>
                  <span>分享自己的AI创作作品</span>
                </div>
                <div class="feature-item">
                  <span class="feature-icon">💬</span>
                  <span>与其他创作者交流学习经验</span>
                </div>
                <div class="feature-item">
                  <span class="feature-icon">🚀</span>
                  <span>了解最新的AIGC技术和趋势</span>
                </div>
              </div>
              <div class="notice-box">
                <div class="notice-header">
                  <span class="notice-icon">📢</span>
                  <h4>版权声明</h4>
                </div>
                <p>本网站的作品如果侵犯了您的权益，请联系我们，我们将及时处理。</p>
                <div class="notice-links">
                  <a href="mailto:2977025339@qq.com">📧邮箱: 2977025339@qq.com</a>
                  <span class="notice-sep">|</span>
                  <span>📱微信: been_usedNMB</span>
                </div>
                <p class="notice-note">（加好友请备注来意，说明信息，谢谢您的理解与支持）</p>
              </div>
            </div>
          </div>
        </div>

        <!-- Tab 3: 打赏展示 -->
        <div class="tab-panel">
          <!-- 打赏请求 -->
          <div class="donation-request">
            <div class="request-text">
              <h2>💝 请求打赏</h2>
              <p>网站运营以及创作不易，如果您觉得本站对您有帮助，欢迎打赏支持！</p>
              <p class="saying">" 有钱的捧个钱场，没钱的捧个人场，您的支持是我最大的动力！"</p>
            </div>
            <div class="qr-codes">
              <div class="qr-item">
                <div class="qr-placeholder wechat" @click="openQrModal('wechat')">
                  <i class="iconfont icon-a-weixin_huaban1"></i>
                  <span>微信</span>
                </div>
                <p class="qr-label">微信扫一扫</p>
              </div>
              <div class="qr-item">
                <div class="qr-placeholder alipay" @click="openQrModal('alipay')">
                  <i class="iconfont icon-erweima"></i>
                  <span>支付宝</span>
                </div>
                <p class="qr-label">支付宝扫一扫</p>
              </div>
              <div class="qr-item">
                <div class="qr-placeholder other" @click="openQrModal('friend')">
                  <i class="iconfont icon-gengduo"></i>
                  <span>其他</span>
                </div>
                <p class="qr-label">加我微信</p>
              </div>
            </div>
          </div>

          <!-- 打赏列表 -->
          <div class="donation-section">
            <!-- 最新打赏 -->
            <div v-if="latestDonations.length > 0" class="latest-donors">
              <h3 class="section-title">
                <i class="iconfont icon-biaoqian"></i>
                <span>最新打赏</span>
              </h3>
              <div class="latest-list">
                <div v-for="item in latestDonations" :key="item.id" class="latest-item">
                  <span class="latest-badge">NEW</span>
                  <div class="latest-avatar-wrap">
                    <img :src="item.avatar || defaultAvatar" class="latest-avatar" @error="onAvatarError" />
                    <img v-if="item.avatarFrame" :src="item.avatarFrame" class="latest-avatar-frame" />
                  </div>
                  <div class="latest-info">
                    <span class="latest-name">{{ item.username || '匿名' }}</span>
                    <span class="latest-amount">¥{{ item.amount }}</span>
                  </div>
                </div>
              </div>
            </div>

            <!-- 打赏列表 -->
            <div class="donation-list-container">
              <h3 class="section-title">
                <i class="iconfont icon-liebiao"></i>
                <span>打赏记录</span>
              </h3>
              <div v-if="donationList.length === 0" class="empty-state">
                <div class="empty-icon">🌸</div>
                <p>暂无打赏记录</p>
                <p class="empty-hint">成为第一个支持作者的人吧 ~</p>
              </div>
              <div v-else class="donation-list">
                <div v-for="item in donationList" :key="item.id" class="donation-card">
                  <div class="donor-avatar-wrap">
                    <img :src="item.avatar || defaultAvatar" class="donor-avatar" @error="onAvatarError" />
                    <img v-if="item.avatarFrame" :src="item.avatarFrame" class="donor-avatar-frame" />
                  </div>
                  <div class="donor-info">
                    <span class="donor-name">{{ item.username || '匿名' }}</span>
                    <span class="donor-date">{{ formatDate(item.createTime) }}</span>
                  </div>
                  <div class="donor-amount-wrap">
                    <span class="donor-amount">¥{{ item.amount }}</span>
                  </div>
                  <div v-if="item.message" class="donor-message">"{{ item.message }}"</div>
                </div>
              </div>

              <div class="pagination-bar" v-if="total > pageSize">
                <el-pagination
                  v-model:current-page="currentPage"
                  :page-size="pageSize"
                  :total="total"
                  layout="prev, pager, next"
                  @current-change="loadDonations"
                  small
                />
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 二维码弹窗（微信/支付宝打赏） -->
    <teleport to="body">
      <transition name="qr-modal-fade">
        <div v-if="showQrModal && modalType === 'qr'" class="qr-modal-overlay" @click.self="closeQrModal">
          <div class="qr-modal">
            <button class="qr-modal-close" @click="closeQrModal">&times;</button>
            <h3 class="qr-modal-title">{{ qrTitle }}</h3>
            <img :src="qrImage" :alt="qrTitle" class="qr-modal-img" />
          </div>
        </div>
      </transition>
    </teleport>

    <!-- 其他弹窗（微信 / QQ群 / 我的店铺） -->
    <teleport to="body">
      <transition name="qr-modal-fade">
        <div v-if="showQrModal && modalType === 'other'" class="qr-modal-overlay" @click.self="closeQrModal">
          <div class="qr-modal qr-modal-other">
            <button class="qr-modal-close" @click="closeQrModal">&times;</button>
            <h3 class="qr-modal-title">联系 & 店铺</h3>

            <!-- Tab 切换 -->
            <div class="other-tab-bar">
              <button
                :class="['other-tab-btn', { active: otherTab === 'wechat' }]"
                @click="otherTab = 'wechat'"
              >微信</button>
              <button
                :class="['other-tab-btn', { active: otherTab === 'qq' }]"
                @click="otherTab = 'qq'"
              >QQ群</button>
              <button
                :class="['other-tab-btn', { active: otherTab === 'store' }]"
                @click="otherTab = 'store'"
              >我的店铺</button>
            </div>

            <!-- 微信二维码 -->
            <div v-if="otherTab === 'wechat'" class="other-panel">
              <img :src="friendQr" alt="加我微信" class="qr-modal-img" />
              <p class="other-hint">扫一扫添加微信好友</p>
            </div>

            <!-- QQ群二维码 -->
            <div v-if="otherTab === 'qq'" class="other-panel">
              <img :src="qqGroupQr" alt="QQ群二维码" class="qr-modal-img" />
              <p class="other-hint">扫一扫加入QQ群</p>
            </div>

            <!-- 我的店铺 -->
            <div v-if="otherTab === 'store'" class="other-panel store-panel">
              <div class="store-card">
                <img :src="taobaoShopImg" alt="AIGC惠天下淘宝店" class="store-img" @click="previewImage(taobaoShopImg)" title="点击查看大图" />
                <div class="store-info">
                  <h4>AIGC惠天下</h4>
                  <p>淘宝店铺 · AI绘画作品</p>
                </div>
                <button class="store-btn taobao-btn" @click="openStoreLink(storeLinks.taobao)">
                  前往AIGC惠天下店铺
                </button>
              </div>
              <div class="store-card">
                <img :src="promptBaseShopImg" alt="PromptBase主页" class="store-img" @click="previewImage(promptBaseShopImg)" title="点击查看大图" />
                <div class="store-info">
                  <h4>PromptBase</h4>
                  <p>AI提示词交易平台 · 个人主页</p>
                </div>
                <button class="store-btn promptbase-btn" @click="openStoreLink(storeLinks.promptBase)">
                  前往PromptBase主页
                </button>
              </div>
            </div>
          </div>
        </div>
      </transition>
    </teleport>

    <!-- 图片预览弹窗 -->
    <teleport to="body">
      <transition name="qr-modal-fade">
        <div v-if="showImagePreview" class="image-preview-overlay" @click.self="closeImagePreview">
          <div class="image-preview-container">
            <button class="image-preview-close" @click="closeImagePreview">&times;</button>
            <img :src="imagePreviewUrl" alt="预览图片" class="image-preview-img" />
          </div>
        </div>
      </transition>
    </teleport>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getDonationsService, getLatestDonationsService } from '@/api/aboutMe'
import wechatQr from '@/assets/images/support_weChat.jpg'
import alipayQr from '@/assets/images/support_aliPay.jpg'
import friendQr from '@/assets/images/friend_weChat.jpg'
import qqGroupQr from '@/assets/images/group_qq.jpg'
import taobaoShopImg from '@/assets/images/taobaoShop.png'
import promptBaseShopImg from '@/assets/images/promptBaseShop.png'

const authorAvatar = 'https://web-aliyun-zsw.oss-cn-shanghai.aliyuncs.com/6b871399-1146-403f-a97d-a7052dd9f233.webp'
const defaultAvatar = 'https://web-aliyun-zsw.oss-cn-shanghai.aliyuncs.com/%E6%83%A0%E5%A4%A9%E4%B8%8BLOGO.png'
const activeTab = ref('author')

// 店铺链接
const storeLinks = {
  taobao: 'https://shop264501325.world.taobao.com/category.htm?spm=a21n57.shop_search.0.0.1f4a6AGU6AGURg',
  promptBase: 'https://promptbase.com/profile/aigcmegumitenka?via=zizoomzy'
}

const tabs = [
  { key: 'author', label: '作者信息', icon: 'icon-yonghu' },
  { key: 'announcement', label: '用户公告', icon: 'icon-xiaoxi' },
  { key: 'donation', label: '打赏展示', icon: 'icon-zhifuzhongxin' }
]

const activeIndex = computed(() => tabs.findIndex(t => t.key === activeTab.value))

const switchTab = (idx) => {
  activeTab.value = tabs[idx].key
}

// 二维码弹窗
const showQrModal = ref(false)
const qrImage = ref('')
const qrTitle = ref('')
const modalType = ref('') // 'qr' | 'other'

const qrMap = {
  wechat: { img: wechatQr, title: '微信打赏' },
  alipay: { img: alipayQr, title: '支付宝打赏' },
}

// "其他"弹窗的 Tab 切换
const otherTab = ref('wechat') // 'wechat' | 'qq' | 'store'

const openQrModal = (type) => {
  if (type === 'friend') {
    modalType.value = 'other'
    otherTab.value = 'wechat'
    showQrModal.value = true
    return
  }
  const qr = qrMap[type]
  if (qr) {
    modalType.value = 'qr'
    qrImage.value = qr.img
    qrTitle.value = qr.title
    showQrModal.value = true
  }
}

const closeQrModal = () => {
  showQrModal.value = false
  modalType.value = ''
}

const openStoreLink = (url) => {
  window.open(url, '_blank', 'noopener,noreferrer')
}

// 图片预览
const showImagePreview = ref(false)
const imagePreviewUrl = ref('')

const previewImage = (url) => {
  imagePreviewUrl.value = url
  showImagePreview.value = true
}

const closeImagePreview = () => {
  showImagePreview.value = false
  imagePreviewUrl.value = ''
}

// 打赏数据
const donationList = ref([])
const latestDonations = ref([])
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)

const loadDonations = async () => {
  try {
    const res = await getDonationsService(currentPage.value, pageSize.value)
    if (res.code === 0 && res.data) {
      donationList.value = res.data.list || []
      total.value = res.data.total || 0
    }
  } catch (e) {
    console.error('加载打赏列表失败:', e)
  }
}

const loadLatestDonations = async () => {
  try {
    const res = await getLatestDonationsService()
    if (res.code === 0 && res.data) {
      latestDonations.value = res.data
    }
  } catch (e) {
    console.error('加载最新打赏失败:', e)
  }
}

const onAvatarError = (e) => {
  e.target.src = defaultAvatar
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const h = String(d.getHours()).padStart(2, '0')
  const min = String(d.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${day} ${h}:${min}`
}

onMounted(() => {
  loadDonations()
  loadLatestDonations()
})
</script>

<style scoped>
/* ============ 页面容器 ============ */
.about-me-page {
  max-width: 900px;
  margin: 0 auto;
  padding: 30px 20px 80px;
  position: relative;
  min-height: 100vh;
}

/* ============ 动态背景 ============ */
.bg-decoration {
  position: fixed;
  inset: 0;
  z-index: -2;
  background: linear-gradient(145deg, #faf5f9 0%, #fce4ec 25%, #f3e5f5 50%, #ede7f6 75%, #faf5f9 100%);
  overflow: hidden;
}

.bg-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  opacity: 0.4;
  animation: blobFloat 20s ease-in-out infinite;
}

.bg-blob-1 {
  width: 400px; height: 400px;
  background: rgba(214, 51, 132, 0.12);
  top: -80px; left: -100px;
  animation-delay: 0s;
}

.bg-blob-2 {
  width: 350px; height: 350px;
  background: rgba(156, 39, 176, 0.10);
  bottom: -60px; right: -80px;
  animation-delay: -7s;
}

.bg-blob-3 {
  width: 300px; height: 300px;
  background: rgba(233, 30, 99, 0.08);
  top: 50%; left: 50%;
  transform: translate(-50%, -50%);
  animation-delay: -14s;
}

@keyframes blobFloat {
  0%, 100% { transform: translate(0, 0) scale(1); }
  25% { transform: translate(40px, -30px) scale(1.08); }
  50% { transform: translate(-20px, 30px) scale(0.94); }
  75% { transform: translate(-30px, -20px) scale(1.04); }
}

/* ============ 标题 ============ */
.page-header {
  text-align: center;
  padding: 50px 0 30px;
  position: relative;
}

.header-ornament {
  width: 40px; height: 4px;
  border-radius: 2px;
  background: linear-gradient(90deg, #d63384, #e91e63);
  margin: 0 auto 24px;
}

.page-title {
  font-size: clamp(2rem, 5vw, 2.8rem);
  font-weight: 800;
  letter-spacing: 12px;
  background: linear-gradient(135deg, #c2185b 0%, #d63384 30%, #7b1fa2 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  margin: 0;
  line-height: 1.3;
}

.page-subtitle {
  color: #9c7b8a;
  margin: 14px 0 0;
  font-size: 0.95rem;
  letter-spacing: 4px;
  font-weight: 400;
}

.header-line {
  width: 80px;
  height: 2px;
  background: linear-gradient(90deg, transparent, #e0b0c8, transparent);
  margin: 20px auto 0;
}

/* ============ Tab 切换栏 ============ */
.tab-bar {
  display: flex;
  justify-content: center;
  gap: 0;
  margin: 0 auto 32px;
  position: relative;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(10px);
  border-radius: 35px;
  padding: 5px;
  width: fit-content;
  box-shadow: 0 2px 16px rgba(180, 120, 140, 0.1);
}

.tab-slider-bg {
  position: absolute;
  top: 5px; bottom: 5px; left: 5px;
  width: calc((100% - 10px) / 3);
  background: linear-gradient(135deg, #d63384, #c2185b);
  border-radius: 30px;
  transition: transform 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 4px 14px rgba(214, 51, 132, 0.35);
  z-index: 0;
}

.tab-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 26px;
  border: none;
  background: transparent;
  color: #8c6b7a;
  font-size: 0.92rem;
  cursor: pointer;
  border-radius: 30px;
  transition: color 0.35s ease;
  position: relative;
  z-index: 1;
  white-space: nowrap;
}

.tab-btn.active {
  color: #fff;
}

.tab-btn .iconfont {
  font-size: 1.1rem;
}

/* ============ 滑块容器 ============ */
.tab-slider-viewport {
  overflow: hidden;
  border-radius: 24px;
}

.tab-slider-track {
  display: flex;
  transition: transform 0.45s cubic-bezier(0.4, 0, 0.2, 1);
}

.tab-panel {
  flex: 0 0 100%;
  width: 100%;
  box-sizing: border-box;
}

/* ============ 共用卡片装饰 ============ */
.author-divider {
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 20px auto;
}

.author-divider span {
  width: 50px; height: 3px;
  border-radius: 2px;
  background: linear-gradient(90deg, transparent, #d63384, transparent);
}

/* ============ 作者信息卡片 ============ */
.author-card {
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 48px 40px;
  text-align: center;
  border: 1px solid rgba(214, 51, 132, 0.08);
  box-shadow:
    0 4px 24px rgba(180, 120, 150, 0.08),
    0 20px 60px rgba(214, 51, 132, 0.05);
}

.author-visual {
  position: relative;
  display: inline-block;
  margin-bottom: 18px;
}

.avatar-ring {
  width: 120px; height: 120px;
  border-radius: 50%;
  padding: 5px;
  background: linear-gradient(135deg, #d63384, #e91e63, #ff9800);
}

.author-avatar {
  width: 100%; height: 100%;
  border-radius: 50%;
  overflow: hidden;
  box-shadow: 0 6px 24px rgba(214, 51, 132, 0.25);
}

.author-avatar img {
  width: 100%; height: 100%;
  object-fit: cover;
}

.author-sparkle {
  position: absolute;
  top: -4px; right: 0;
  font-size: 1.4rem;
  color: #ffb74d;
  animation: sparkle 2s ease-in-out infinite;
}

@keyframes sparkle {
  0%, 100% { transform: scale(1) rotate(0); opacity: 1; }
  50% { transform: scale(1.3) rotate(15deg); opacity: 0.6; }
}

.author-name {
  font-size: 1.5rem;
  font-weight: 700;
  color: #3e2723;
  margin: 0 0 8px;
  letter-spacing: 1px;
}

.author-tag {
  font-size: 0.88rem;
  color: #c2185b;
  margin: 0;
  font-weight: 500;
  letter-spacing: 1px;
}

.author-bio {
  text-align: left;
  max-width: 580px;
  margin: 0 auto;
}

.author-bio p {
  color: #5d4e53;
  line-height: 1.85;
  margin: 10px 0;
  font-size: 0.95rem;
}

.author-bio em {
  color: #d63384;
  font-style: normal;
  font-weight: 600;
}

.author-bio strong {
  color: #c2185b;
}

.author-social {
  margin-top: 28px;
  padding-top: 20px;
  border-top: 1px solid rgba(214, 51, 132, 0.1);
}

.social-link {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #8c6b7a;
  text-decoration: none;
  font-size: 0.88rem;
  padding: 8px 20px;
  border-radius: 25px;
  background: rgba(214, 51, 132, 0.05);
  transition: all 0.3s ease;
}

.social-link:hover {
  background: rgba(214, 51, 132, 0.12);
  color: #d63384;
}

/* ============ 用户公告卡片 ============ */
.announcement-card {
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 48px 40px;
  border: 1px solid rgba(214, 51, 132, 0.08);
  box-shadow:
    0 4px 24px rgba(180, 120, 150, 0.08),
    0 20px 60px rgba(214, 51, 132, 0.05);
}

.announcement-icon-wrap {
  width: 72px; height: 72px;
  border-radius: 50%;
  background: linear-gradient(135deg, rgba(214, 51, 132, 0.1), rgba(233, 30, 99, 0.06));
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 16px;
}

.announcement-icon-wrap .iconfont {
  font-size: 2.2rem;
  color: #d63384;
}

.announcement-title {
  text-align: center;
  font-size: 1.6rem;
  font-weight: 700;
  color: #3e2723;
  margin: 0 0 8px;
}

.announcement-content {
  max-width: 580px;
  margin: 0 auto;
}

.announcement-lead {
  text-align: center;
  color: #5d4e53;
  font-size: 1rem;
  line-height: 1.7;
}

.announcement-content p {
  color: #5d4e53;
  line-height: 1.8;
  margin: 8px 0;
  font-size: 0.95rem;
}

.feature-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  margin: 20px 0;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 18px;
  background: rgba(214, 51, 132, 0.04);
  border-radius: 14px;
  font-size: 0.9rem;
  color: #5d4e53;
  transition: all 0.3s ease;
}

.feature-item:hover {
  background: rgba(214, 51, 132, 0.08);
  transform: translateY(-1px);
}

.feature-icon {
  font-size: 1.3rem;
  flex-shrink: 0;
}

.notice-box {
  background: linear-gradient(135deg, rgba(255, 152, 0, 0.06), rgba(255, 183, 77, 0.04));
  border: 1px solid rgba(255, 152, 0, 0.15);
  border-radius: 16px;
  padding: 22px 24px;
  margin-top: 24px;
}

.notice-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.notice-header h4 {
  margin: 0;
  color: #e65100;
  font-size: 1rem;
}

.notice-icon {
  font-size: 1.2rem;
}

.notice-box p {
  margin: 6px 0;
  color: #6d5d4a;
  font-size: 0.88rem;
}

.notice-links {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 6px 0;
  font-size: 0.88rem;
  color: #6d5d4a;
  flex-wrap: wrap;
}

.notice-links a {
  color: #d63384;
  text-decoration: none;
}

.notice-links a:hover {
  text-decoration: underline;
}

.notice-sep {
  color: #ccc;
}

.notice-note {
  font-size: 0.8rem;
  color: #999;
  margin-top: 6px;
}

/* ============ 打赏请求卡片 ============ */
.donation-request {
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 36px 30px;
  text-align: center;
  margin-bottom: 24px;
  border: 1px solid rgba(214, 51, 132, 0.08);
  box-shadow:
    0 4px 24px rgba(180, 120, 150, 0.08),
    0 20px 60px rgba(214, 51, 132, 0.05);
}

.request-text h2 {
  font-size: 1.4rem;
  font-weight: 700;
  color: #c2185b;
  margin: 0 0 10px;
}

.request-text p {
  color: #6d5d5a;
  margin: 5px 0;
  line-height: 1.6;
  font-size: 0.93rem;
}

.request-text .saying {
  font-style: italic;
  color: #d63384;
  font-size: 0.95rem;
  margin-top: 10px;
  font-weight: 500;
}

.qr-codes {
  display: flex;
  justify-content: center;
  gap: 30px;
  margin-top: 24px;
  flex-wrap: wrap;
}

.qr-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.qr-placeholder {
  width: 140px; height: 140px;
  border-radius: 18px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 0.9rem;
  color: #fff;
  cursor: pointer;
  transition: transform 0.35s cubic-bezier(0.4, 0, 0.2, 1), box-shadow 0.35s ease;
  position: relative;
  overflow: hidden;
}

.qr-placeholder::after {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at 50% 0%, rgba(255,255,255,0.25) 0%, transparent 60%);
  pointer-events: none;
}

.qr-placeholder:hover {
  transform: translateY(-4px) scale(1.04);
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.18);
}

.qr-placeholder:active {
  transform: scale(0.96);
}

.qr-placeholder.wechat {
  background: linear-gradient(145deg, #00c853, #00a844);
  box-shadow: 0 6px 20px rgba(0, 200, 83, 0.25);
}

.qr-placeholder.alipay {
  background: linear-gradient(145deg, #2979ff, #1565c0);
  box-shadow: 0 6px 20px rgba(41, 121, 255, 0.25);
}

.qr-placeholder.other {
  background: linear-gradient(145deg, #ab47bc, #7b1fa2);
  box-shadow: 0 6px 20px rgba(171, 71, 188, 0.25);
}

.qr-placeholder .iconfont {
  font-size: 2.2rem;
  position: relative;
  z-index: 1;
}

.qr-placeholder span {
  position: relative;
  z-index: 1;
  font-weight: 600;
  letter-spacing: 2px;
}

.qr-label {
  color: #9c7b8a;
  font-size: 0.82rem;
  margin: 0;
  letter-spacing: 1px;
}

/* ============ 最新打赏 ============ */
.latest-donors {
  margin-bottom: 24px;
}

.section-title {
  font-size: 1.1rem;
  font-weight: 700;
  color: #4a353e;
  margin: 0 0 14px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.section-title .iconfont {
  color: #d63384;
  font-size: 1rem;
}

.latest-list {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
}

.latest-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(214, 51, 132, 0.08);
  border-radius: 16px;
  padding: 14px 18px;
  min-width: 190px;
  box-shadow: 0 2px 12px rgba(180, 120, 150, 0.06);
  transition: all 0.3s ease;
}

.latest-item:hover {
  box-shadow: 0 6px 20px rgba(214, 51, 132, 0.1);
  transform: translateY(-2px);
}

.latest-badge {
  position: absolute;
  top: -7px; right: -7px;
  background: linear-gradient(135deg, #ff5252, #d32f2f);
  color: #fff;
  font-size: 0.62rem;
  padding: 3px 8px;
  border-radius: 10px;
  font-weight: 700;
  letter-spacing: 1px;
}

.latest-avatar-wrap {
  position: relative;
  width: 42px; height: 42px;
  flex-shrink: 0;
}

.latest-avatar {
  width: 42px; height: 42px;
  border-radius: 50%;
  object-fit: cover;
}

.latest-avatar-frame {
  position: absolute;
  top: -6px; left: -6px;
  width: 54px; height: 54px;
  pointer-events: none;
}

.latest-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.latest-name {
  font-size: 0.88rem;
  color: #3e2723;
  font-weight: 600;
}

.latest-amount {
  font-size: 0.85rem;
  color: #d63384;
  font-weight: 700;
}

/* ============ 打赏记录列表 ============ */
.donation-list-container {
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 28px;
  border: 1px solid rgba(214, 51, 132, 0.08);
  box-shadow:
    0 4px 24px rgba(180, 120, 150, 0.08),
    0 20px 60px rgba(214, 51, 132, 0.05);
}

.empty-state {
  text-align: center;
  padding: 48px 20px;
  color: #b09ca5;
}

.empty-icon {
  font-size: 3rem;
  margin-bottom: 12px;
}

.empty-state p {
  margin: 4px 0;
  font-size: 0.95rem;
}

.empty-hint {
  font-size: 0.85rem;
  color: #c8b0ba;
}

.donation-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.donation-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 18px;
  background: rgba(255, 255, 255, 0.5);
  border-radius: 16px;
  transition: all 0.3s ease;
  flex-wrap: wrap;
}

.donation-card:hover {
  background: rgba(255, 255, 255, 0.8);
  box-shadow: 0 4px 16px rgba(214, 51, 132, 0.06);
  transform: translateX(4px);
}

.donor-avatar-wrap {
  position: relative;
  width: 46px; height: 46px;
  flex-shrink: 0;
}

.donor-avatar {
  width: 46px; height: 46px;
  border-radius: 50%;
  object-fit: cover;
}

.donor-avatar-frame {
  position: absolute;
  top: -7px; left: -7px;
  width: 60px; height: 60px;
  pointer-events: none;
}

.donor-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 120px;
}

.donor-name {
  font-size: 0.9rem;
  color: #3e2723;
  font-weight: 600;
}

.donor-date {
  font-size: 0.75rem;
  color: #b09ca5;
}

.donor-amount-wrap {
  flex-shrink: 0;
}

.donor-amount {
  font-size: 1.15rem;
  color: #d63384;
  font-weight: 700;
  background: linear-gradient(135deg, #d63384, #c2185b);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.donor-message {
  width: 100%;
  font-size: 0.82rem;
  color: #8c7b85;
  padding: 8px 14px;
  background: rgba(214, 51, 132, 0.03);
  border-radius: 10px;
  margin-left: 60px;
  font-style: italic;
}

/* ============ 分页 ============ */
.pagination-bar {
  display: flex;
  justify-content: center;
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid rgba(214, 51, 132, 0.08);
}

/* ============ 二维码弹窗 ============ */
.qr-modal-overlay {
  position: fixed; inset: 0;
  background: rgba(0, 0, 0, 0.45);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
}

.qr-modal {
  background: #fff;
  border-radius: 20px;
  padding: 32px;
  text-align: center;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.2);
  position: relative;
  max-width: 90vw;
}

.qr-modal-close {
  position: absolute;
  top: 12px; right: 16px;
  background: none;
  border: none;
  font-size: 24px;
  color: #b09ca5;
  cursor: pointer;
  transition: all 0.2s;
}

.qr-modal-close:hover {
  color: #d63384;
  transform: rotate(90deg);
}

.qr-modal-title {
  font-size: 1.15rem;
  font-weight: 600;
  color: #3e2723;
  margin: 0 0 16px;
}

.qr-modal-img {
  width: 260px; height: 260px;
  object-fit: contain;
  border-radius: 12px;
  border: 1px solid #f0e0e8;
}

.qr-modal-fade-enter-active { transition: opacity 0.3s ease; }
.qr-modal-fade-leave-active { transition: opacity 0.2s ease; }
.qr-modal-fade-enter-from,
.qr-modal-fade-leave-to { opacity: 0; }

/* ============ 其他弹窗（联系 & 店铺） ============ */
.qr-modal-other {
  width: 480px;
  max-width: 92vw;
  padding: 28px 28px 32px;
}

.other-tab-bar {
  display: flex;
  gap: 0;
  margin: 0 auto 20px;
  background: rgba(214, 51, 132, 0.06);
  border-radius: 25px;
  padding: 4px;
  width: fit-content;
}

.other-tab-btn {
  padding: 8px 24px;
  border: none;
  background: transparent;
  color: #9c7b8a;
  font-size: 0.88rem;
  font-weight: 500;
  cursor: pointer;
  border-radius: 22px;
  transition: all 0.3s ease;
}

.other-tab-btn.active {
  background: linear-gradient(135deg, #d63384, #c2185b);
  color: #fff;
  box-shadow: 0 3px 10px rgba(214, 51, 132, 0.3);
}

.other-panel {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.other-hint {
  margin-top: 10px;
  color: #9c7b8a;
  font-size: 0.82rem;
  letter-spacing: 1px;
}

/* 店铺面板 */
.store-panel {
  gap: 16px;
}

.store-card {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 18px;
  background: rgba(214, 51, 132, 0.03);
  border: 1px solid rgba(214, 51, 132, 0.08);
  border-radius: 16px;
  transition: all 0.3s ease;
}

.store-card:hover {
  background: rgba(214, 51, 132, 0.06);
  box-shadow: 0 4px 16px rgba(214, 51, 132, 0.08);
  transform: translateY(-1px);
}

.store-img {
  width: 72px;
  height: 72px;
  border-radius: 12px;
  object-fit: cover;
  flex-shrink: 0;
  border: 1px solid rgba(214, 51, 132, 0.06);
  cursor: pointer;
  transition: all 0.3s ease;
}

.store-img:hover {
  transform: scale(1.08);
  box-shadow: 0 4px 14px rgba(214, 51, 132, 0.2);
}

.store-info {
  flex: 1;
  min-width: 0;
}

.store-info h4 {
  margin: 0 0 4px;
  font-size: 0.95rem;
  font-weight: 600;
  color: #3e2723;
}

.store-info p {
  margin: 0;
  font-size: 0.78rem;
  color: #9c7b8a;
  line-height: 1.4;
}

.store-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 20px;
  font-size: 0.8rem;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  transition: all 0.3s ease;
  letter-spacing: 0.5px;
  flex-shrink: 0;
}

.taobao-btn {
  background: linear-gradient(135deg, #ff5000, #ff6b24);
  color: #fff;
  box-shadow: 0 3px 10px rgba(255, 80, 0, 0.25);
}

.taobao-btn:hover {
  box-shadow: 0 5px 16px rgba(255, 80, 0, 0.35);
  transform: translateY(-1px);
}

.promptbase-btn {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
  box-shadow: 0 3px 10px rgba(99, 102, 241, 0.25);
}

.promptbase-btn:hover {
  box-shadow: 0 5px 16px rgba(99, 102, 241, 0.35);
  transform: translateY(-1px);
}

/* ============ 图片预览弹窗 ============ */
.image-preview-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.75);
  backdrop-filter: blur(6px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 3000;
}

.image-preview-container {
  position: relative;
  max-width: 90vw;
  max-height: 90vh;
}

.image-preview-close {
  position: absolute;
  top: -36px;
  right: 0;
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  color: #d63384;
  font-size: 20px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
  line-height: 1;
}

.image-preview-close:hover {
  background: #fff;
  transform: rotate(90deg);
}

.image-preview-img {
  max-width: 90vw;
  max-height: 85vh;
  object-fit: contain;
  border-radius: 12px;
  box-shadow: 0 8px 40px rgba(0, 0, 0, 0.3);
}

/* ============ 响应式 ============ */
@media (max-width: 768px) {
  .page-title { letter-spacing: 6px; }
  .tab-btn { padding: 8px 16px; font-size: 0.82rem; gap: 4px; }
  .author-card, .announcement-card { padding: 30px 20px; }
  .donation-request { padding: 24px 18px; }
  .qr-codes { gap: 14px; }
  .qr-placeholder { width: 110px; height: 110px; }
  .latest-list { justify-content: center; }
  .feature-grid { grid-template-columns: 1fr; }
  .author-name { font-size: 1.25rem; }
  .announcement-title { font-size: 1.3rem; }
  .donor-message { margin-left: 0; }
  .qr-modal-other { width: 95vw; padding: 20px 16px 24px; }
  .other-tab-btn { padding: 6px 16px; font-size: 0.8rem; }
  .store-card { flex-wrap: wrap; }
  .store-btn { width: 100%; text-align: center; }
}
</style>
