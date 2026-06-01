<template>
  <div class="content-detail-modal" v-if="visible" @click.self="close">
    <div class="content-detail-container">
      <div class="detail-header">
        <h3>
        <span class="username-tag">{{ username }}</span> 的作品</h3>
        <button class="close-btn" @click="close">&times;</button>
      </div>

      <!-- 隐私受限 -->
      <div v-if="privacyBlocked" class="privacy-blocked">
        {{ privacyBlockedMsg }}
      </div>

      <template v-else>
        <!-- 内容类型切换 -->
        <div class="content-tabs">
          <button v-for="tab in tabs" :key="tab.value" :class="['tab', { active: activeTab === tab.value }]"
            @click="switchTab(tab.value)">
            {{ tab.label }}
          </button>
        </div>

        <!-- 图片 -->
        <div v-if="activeTab === 'photos'" class="content-grid">
          <div v-if="loading" class="loading-state">加载中...</div>
          <div v-else-if="photos.length === 0" class="empty-state">暂无图片</div>
          <div v-else class="grid">
            <div v-for="item in photos" :key="item._key || item.id" class="grid-item" @click="openLightbox(item)">
              <img :src="item.filePath" class="grid-img" :alt="item.filename" />
              <div class="item-overlay">
                <div class="item-title">{{ item.filename }}</div>
                <div class="item-meta">
                  <span @click.stop="toggleLike(item)" class="like-btn" :class="{ liked: item.liked }">❤ {{ item.likeCount || 0 }}</span>
                  <span @click.stop="toggleFavorite(item)" class="fav-btn" :class="{ faved: isFaved(item.id) }">{{ isFaved(item) ? '⭐' : '☆' }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 视频 -->
        <div v-if="activeTab === 'videos'" class="content-grid">
          <div v-if="loading" class="loading-state">加载中...</div>
          <div v-else-if="videos.length === 0" class="empty-state">暂无视频</div>
          <div v-else class="grid">
            <div v-for="item in videos" :key="item._key || item.id" class="grid-item video-item" @click="playVideo(item)">
              <video class="grid-video" :poster="item.thumbnailPath" preload="metadata">
                <source :src="item.filePath" type="video/mp4">
              </video>
              <div class="video-play">▶</div>
              <div class="item-overlay">
                <div class="item-title">{{ item.filename }}</div>
                <div class="item-meta">
                  <span @click.stop="toggleLike(item)" class="like-btn" :class="{ liked: item.liked }">❤ {{ item.likeCount || 0 }}</span>
                  <span @click.stop="toggleFavorite(item)" class="fav-btn" :class="{ faved: isFaved(item.id) }">{{ isFaved(item) ? '⭐' : '☆' }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 动态 -->
        <div v-if="activeTab === 'posts'" class="posts-section">
          <div v-if="loading" class="loading-state">加载中...</div>
          <div v-else-if="posts.length === 0" class="empty-state">暂无动态</div>
          <div v-else class="post-list">
            <div v-for="post in posts" :key="post.id" class="post-item">
              <div class="post-header">
                <img :src="post.author?.avatar || defaultAvatar" class="post-avatar" />
                <div class="post-user">
                  <span class="post-author">{{ post.author?.name || username }}</span>
                  <span class="post-time">{{ formatTime(post.time) }}</span>
                </div>
              </div>
              <div class="post-content">{{ post.text }}</div>
              <div class="post-actions">
                <button class="action-btn" :class="{ liked: post.isLiked }" @click="likePost(post)">
                  ❤️ {{ post.likes || 0 }}
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- 分页 -->
        <div v-if="totalPages > 1" class="pagination">
          <button :disabled="page === 1" @click="changePage(page - 1)">上一页</button>
          <span>{{ page }} / {{ totalPages }}</span>
          <button :disabled="page >= totalPages" @click="changePage(page + 1)">下一页</button>
        </div>
      </template>
    </div>
  </div>

  <!-- LightBox / VideoModal 放在 modal 外部，确保全屏不受父容器限制 -->
  <LightBox2 v-if="visible && showLightbox" :mediaItems="lightboxItems" :initialIndex="lightboxIndex" @close="showLightbox = false" />
  <VideoModal v-if="visible && showVideoPlayer" :show="showVideoPlayer" :video="selectedVideo" @close="showVideoPlayer = false" />
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import LightBox2 from './LightBox2.vue'
import VideoModal from './VideoModal.vue'
import { getUserActiveMediaService, toggleLikeService } from '@/api/media'
import { getUserActiveSubmitService, toggleLikeSubmitService } from '@/api/submit'
import { getUserPrivacy } from '@/api/userSetting'
import { toggleFavorite as toggleFavApi, getFavoriteMediaIds } from '@/api/favoriteApi'
import { useGlobalCoinToast } from '@/composables/useCoinToast'
import { useUserInfoStore } from '@/stores/userInfo'

const props = defineProps({
  visible: { type: Boolean, default: false },
  userId: { type: Number, default: null },
  username: { type: String, default: '' },
  isFriend: { type: Boolean, default: false }
})
const emit = defineEmits(['close'])

const userInfoStore = useUserInfoStore()

const defaultAvatar = 'https://i.pravatar.cc/50?img=0'
const coinToast = useGlobalCoinToast()
const activeTab = ref('photos')
const loading = ref(false)
const photos = ref([])
const videos = ref([])
const posts = ref([])
const page = ref(1)
const pageSize = ref(20)
const totalPages = ref(1)
const favoriteIds = ref(new Set())
const showLightbox = ref(false)
const lightboxItems = ref([])
const lightboxIndex = ref(0)
const showVideoPlayer = ref(false)
const selectedVideo = ref(null)
const privacyBlocked = ref(false)
const privacyBlockedMsg = ref('')

const tabs = [
  { value: 'photos', label: '图片' },
  { value: 'videos', label: '视频' },
  { value: 'posts', label: '动态' }
]

const favKey = (item) => {
  if (item._src === 'media') return 'user_media:' + item.id
  if (item._src === 'submit') return 'submit_media:' + item.id
  return 'public_source:' + item.id
}
const isFaved = (item) => favoriteIds.value.has(favKey(item))

const close = () => emit('close')

const switchTab = (tab) => { activeTab.value = tab; page.value = 1; fetchData() }

const changePage = (p) => { if (p < 1 || p > totalPages.value) return; page.value = p; fetchData() }

const fetchData = async () => {
  if (!props.userId) return
  loading.value = true
  try {
    const uid = Number(props.userId)
    const opts = { pageNum: page.value, pageSize: pageSize.value }
    const mediaType = activeTab.value === 'photos' ? 'image' : activeTab.value === 'videos' ? 'video' : null
    if (!mediaType) { posts.value = []; totalPages.value = 1; return }

    const typeOpts = { ...opts, mediaType }

    // 两个来源（Media和Submit）都可能包含图片和视频，同时查询并合并
    const [res1, res2] = await Promise.all([
      getUserActiveMediaService(uid, typeOpts),
      getUserActiveSubmitService(uid, typeOpts)
    ])

    const items1 = (res1.code === 0 && res1.data ? (res1.data.items || res1.data.records || res1.data.list || []) : [])
    const items2 = (res2.code === 0 && res2.data ? (res2.data.items || res2.data.records || res2.data.list || []) : [])
    // 去重：同一 ID 的两个来源以 media 为准，submit 补充未在 media 中的
    const seen = new Set()
    const merged = []
    for (const item of items1) { item._src = 'media'; item._key = 'media_' + item.id; seen.add(item.id); merged.push(item) }
    for (const item of items2) { if (!seen.has(item.id)) { item._src = 'submit'; item._key = 'submit_' + item.id; merged.push(item) } }
    const pages1 = (res1.code === 0 && res1.data) ? (res1.data.totalPages || res1.data.pages || 1) : 1
    const pages2 = (res2.code === 0 && res2.data) ? (res2.data.totalPages || res2.data.pages || 1) : 1
    totalPages.value = Math.max(pages1, pages2)

    if (activeTab.value === 'photos') photos.value = merged
    else if (activeTab.value === 'videos') videos.value = merged

    // 批量加载收藏状态（1次请求替代N次，复合键格式 source:id）
    try {
      const fr = await getFavoriteMediaIds()
      if (fr.code === 0 && fr.data) {
        favoriteIds.value = new Set(Array.isArray(fr.data) ? fr.data : [])
      }
    } catch (_) {}
  } catch (_) { ElMessage.error('加载失败') }
  finally { loading.value = false }
}

const checkPrivacy = async () => {
  if (!props.userId) return
  try {
    const res = await getUserPrivacy(props.userId)
    if (res.code === 0 && res.data) {
      const vis = res.data.postVisibility
      if (vis === 'private') { privacyBlocked.value = true; privacyBlockedMsg.value = '对方不公开个人动态，无法查看' }
      else if (vis === 'friends') {
        // 检查是否是好友
        const isFriend = await checkFriendship(props.userId, userInfoStore.currentUser.id)
        if (!isFriend) {
          privacyBlocked.value = true
          privacyBlockedMsg.value = '对方设置了仅好友才能查看动态'
          return
        }
        privacyBlocked.value = false
        privacyBlockedMsg.value = ''
      }
    }
  } catch (_) {}
}

const toggleLike = async (item) => {
  if (userInfoStore.currentUser.id === item.userId) { ElMessage.warning('不能点赞自己的作品'); return }
  try {
    const isMedia = item._src === 'media'
    const apiFunc = isMedia ? toggleLikeService : toggleLikeSubmitService
    const res = await apiFunc(item.id, userInfoStore.currentUser.id)
    if (res.code === 0) {
      item.liked = !item.liked
      item.likeCount = (item.likeCount || 0) + (item.liked ? 1 : -1)
      if (item.liked) coinToast.show(2, '点赞作品 +2⚡️')
    }
  } catch (_) { ElMessage.error('操作失败') }
}

const toggleFavorite = async (item) => {
  const mediaSource = item._src === 'media' ? 'user_media' : 'submit_media'
  try {
    const res = await toggleFavApi({ mediaId: item.id, mediaSource })
    if (res.code === 0) {
      const key = favKey(item)
      if (favoriteIds.value.has(key)) favoriteIds.value.delete(key)
      else favoriteIds.value.add(key)
    }
  } catch (_) { ElMessage.error('操作失败') }
}

const openLightbox = (item) => {
  lightboxItems.value = photos.value.map(i => {
    // 直接在原对象上补字段，确保 LightBox2 中的变更能同步回来
    if (!i.url) i.url = i.filePath
    if (!i.type) i.type = 'image'
    if (!i.thumbnail) i.thumbnail = i.thumbnailPath || i.filePath
    return i
  })
  lightboxIndex.value = photos.value.findIndex(i => i.id === item.id)
  showLightbox.value = true
}

const playVideo = (item) => {
  if (!item.filePath) { ElMessage.error('视频路径不存在'); return }
  selectedVideo.value = {
    ...item,
    filePath: item.filePath.startsWith('http') ? item.filePath : `/api/${item.filePath}`,
    thumbnailPath: item.thumbnailPath || ''
  }
  showVideoPlayer.value = true
}

const likePost = (post) => { post.isLiked = !post.isLiked; post.likes = (post.likes || 0) + (post.isLiked ? 1 : -1) }
const formatTime = (t) => t ? new Date(t).toLocaleDateString() : ''

const loadData = async () => {
  photos.value = []; videos.value = []; posts.value = []
  page.value = 1; totalPages.value = 1
  privacyBlocked.value = false; privacyBlockedMsg.value = ''
  await checkPrivacy()
  if (!privacyBlocked.value && props.userId) fetchData()
}

// 打开时加载，关闭时清空
watch(() => props.visible, (v) => { if (v) loadData() })
watch(() => props.userId, (v) => { if (v && props.visible) loadData() })
</script>

<style scoped>
.content-detail-modal { position: fixed; background: rgba(0,0,0,0.6); display: flex;width: 900px; height: 750px; z-index: 2000; }
.content-detail-container { background: white; border-radius: 16px; width: 90vw; max-width: 900px; max-height: 85vh; overflow-y: auto; padding: 24px; }
.detail-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.detail-header h3 { margin: 0; color: #ca5696; font-size: 24px; font-weight: bold; }
.username-tag { margin: 0; color: rgb(250, 173, 215);
  font-family: 'Lucida Sans', 'Lucida Sans Regular', 'Lucida Grande', 'Lucida Sans Unicode', Geneva, Verdana, sans-serif;
  font-style: italic;
  font-size: 17px;
  font-weight: bold;
  text-shadow: 2px 2px 4px rgba(43, 230, 52, 0.8);
  user-select: none; }
.close-btn { background: none; border: none; font-size: 28px; cursor: pointer; color: #999; }
.close-btn:hover { color: #333; }
.privacy-blocked { text-align: center; padding: 60px 20px; color: #1565c0; font-size: 16px; background: #e3f2fd; border-radius: 12px; }

.content-tabs { display: flex; gap: 8px; margin-bottom: 16px; }
.content-tabs .tab { padding: 8px 24px; border: 1px solid #e0e0e0; border-radius: 20px; background: white; cursor: pointer; font-size: 14px; transition: all 0.3s; }
.content-tabs .tab.active { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; border-color: transparent; }
.content-tabs .tab:hover:not(.active) { border-color: #667eea; }

.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(180px, 1fr)); gap: 12px; }
.grid-item { position: relative; border-radius: 10px; overflow: hidden; cursor: pointer; aspect-ratio: 1; }
.grid-item:hover .item-overlay { opacity: 1; }
.grid-img, .grid-video { width: 100%; height: 100%; object-fit: cover; }
.video-play { position: absolute; top: 50%; left: 50%; transform: translate(-50%,-50%); color: white; font-size: 36px; text-shadow: 0 2px 8px rgba(0,0,0,0.5); pointer-events: none; }
.item-overlay { position: absolute; bottom: 0; left: 0; right: 0; background: linear-gradient(transparent, rgba(0,0,0,0.7)); color: white; padding: 12px 8px 6px; opacity: 0; transition: opacity 0.3s; }
.item-title { font-size: 12px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin-bottom: 4px; }
.item-meta { display: flex; gap: 12px; font-size: 13px; }
.like-btn, .fav-btn { cursor: pointer; transition: transform 0.2s; }
.like-btn:hover, .fav-btn:hover { transform: scale(1.2); }
.liked { color: #ff4757 !important; }
.faved { color: #ffa502 !important; }

.loading-state, .empty-state { text-align: center; padding: 60px 20px; color: #999; }

.post-list { display: flex; flex-direction: column; gap: 16px; }
.post-item { background: #fafafa; border-radius: 12px; padding: 16px; border: 1px solid #eee; }
.post-header { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; }
.post-avatar { width: 40px; height: 40px; border-radius: 50%; }
.post-author { font-weight: 600; }
.post-time { font-size: 12px; color: #999; display: block; }
.post-content { font-size: 14px; line-height: 1.6; }
.post-actions { margin-top: 8px; display: flex; gap: 10px; }
.post-actions .action-btn { border: none; background: none; cursor: pointer; font-size: 14px; padding: 4px 8px; border-radius: 12px; }
.post-actions .action-btn.liked { background: #fff0f5; color: #ff4757; }

.pagination { display: flex; justify-content: center; align-items: center; gap: 16px; margin-top: 20px; }
.pagination button { padding: 6px 14px; border: 1px solid #ddd; border-radius: 6px; background: white; cursor: pointer; }
.pagination button:disabled { opacity: 0.4; cursor: not-allowed; }
</style>
