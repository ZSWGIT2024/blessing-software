<template>
  <div class="art-frame" @click="handleClick(artwork)">
    <!-- 图片容器添加相对定位 -->
    <div class="media-container">
      <div class="media-wrapper" :class="{ 'video-wrapper': artwork.mediaType === 'video' }">
        <div v-if="artwork.category.includes('AI')" class="ai-tag">
          <span>AI</span>
        </div>
        <!-- 分享按钮（右上角） -->
        <div v-if="!artwork.local" class="share-tag" @click.stop="openShare" title="分享作品">
          <span>📤</span>
        </div>
        <img :src="artwork.mediaType === 'video' ? artwork.thumbnailPath : artwork.image" :alt="artwork.title"
          class="art-image" :class="{ 'blur-image': artwork.status === 'pending' }">
        <div class="view-count-badge" v-if="artwork.viewCount != null">
          <span class="view-icon">👁</span>
          <span class="view-number">{{ formattedViewCount }}</span>
        </div>
        <div v-if="artwork.mediaType === 'video' && artwork.status === 'active'" class="video-play-overlay">
          <div class="video-play-button">
            <svg class="play-icon" viewBox="0 0 24 24">
              <path d="M8 5v14l11-7z" fill="white" />
            </svg>
          </div>
        </div>
      </div>
      <div v-if="artwork.status === 'pending'" class="pending-overlay">
        <span class="pending-text">待审核</span>
      </div>
    </div>

    <div class="art-info">
      <h3 class="art-title">
        <HighlightText :highlights="artwork._highlightTitle" :text="artwork.title" />
      </h3>
      <span class="art-artist">{{ artwork.artist }}</span>
      <div class="art-meta">
        <span class="art-type">{{ artwork.mediaType === 'video' ? '视频' : '图片' }}</span>
        <span class="art-year">{{ artwork.year }}</span>
      </div>
      <div v-if="artwork.status === 'active'" class="like-container">
        <span @click.stop="toggleLike" class="like-icon" :class="{ 'liked': liked, 'disabled': isOwnMedia }"
          :title="isOwnMedia ? '不能给自己的作品点赞' : (liked ? '取消喜欢' : '喜欢')">❤</span>
        <span class="like-count" title="点赞数">{{ formattedLikeCount }}</span>
        <span @click.stop="toggleFavorite" class="fav-icon" :class="{ 'faved': isFaved }"
          :title="isFaved ? '取消收藏' : '收藏'">{{ isFaved ? '⭐' : '☆' }}</span>
        <span class="badge-row">
          <span v-if="popularLevel" class="popular-badge" :class="popularLevel">{{ popularLabel }}</span>
          <span v-if="isNew" class="new-badge">最新</span>
        </span>
        <span v-if="artwork.userId === userStore.currentUser.id" class="public-hidden">
          {{ artwork.isPublic ? '公开' : '隐私' }}
        </span>
      </div>
    </div>
  </div>
  <ShareModal v-if="showShareModal" :media="artwork" @close="showShareModal = false" @shared="showShareModal = false" />
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useUserInfoStore } from '@/stores/userInfo'
import { toggleLikeService } from '@/api/media'
import { toggleLikeSubmitService } from '@/api/submit'
import * as favoriteApi from '@/api/favoriteApi'
import { ElMessage } from 'element-plus'
import { useGlobalCoinToast } from '@/composables/useCoinToast'
import ShareModal from '@/components/ShareModal.vue'
import HighlightText from '@/components/HighlightText.vue'

const props = defineProps({ artwork: { type: Object, required: true } })
const userStore = useUserInfoStore()
const coinToast = useGlobalCoinToast()
const liked = ref(props.artwork.liked)
const likes = ref(props.artwork.likes || props.artwork.likeCount || 0)
const isFaved = ref(props.artwork.favorited || false)
const showShareModal = ref(false)
const openShare = () => { showShareModal.value = true }

watch(() => props.artwork, (newVal) => {
  if (newVal) {
    liked.value = newVal.liked || false
    likes.value = newVal.likes || newVal.likeCount || 0
    isFaved.value = newVal.favorited || false
  }
}, { deep: true })

/** 当前用户是否为作品所有者（不能给自己点赞） */
const isOwnMedia = computed(() => {
  return props.artwork.userId != null && props.artwork.userId === userStore.currentUser?.id
})

const mediaSource = computed(() => {
  const src = props.artwork._src
  if (src === 'media') return 'user_media'
  if (src === 'submit') return 'submit_media'
  return (props.artwork.category || '').includes('（AI）') ? 'user_media' : 'submit_media'
})

const emit = defineEmits(['click', 'like-updated'])
const toggleLike = async () => {
   // 不能给自己的作品点赞
  if (isOwnMedia.value) {
    ElMessage.warning('不能给自己的作品点赞')
    return
  }
   // 如果作品状态为'pending'，则显示警告消息并返回
  if (props.artwork.status === 'pending') {
    ElMessage.warning('该作品正在审核中，暂时无法点赞')
    return
  }
  try {
    if (!props.artwork?.id) throw new Error('缺少必要信息')
    const isAI = props.artwork._src === 'media' || (props.artwork._src !== 'submit' && (props.artwork.category || '').includes('（AI）'))
    const service = isAI ? toggleLikeService : toggleLikeSubmitService
    const response = await service(props.artwork.id, userStore.currentUser.id)
    if (response?.code === 0) {
      liked.value = !liked.value
      likes.value = liked.value ? likes.value + 1 : Math.max(0, likes.value - 1)
      if (liked.value) coinToast.show(2, '点赞作品 +2⚡️')
      // 同步更新父组件数据，确保父组件列表中 likeCount/liked 刷新
      if (props.artwork.likes !== undefined) props.artwork.likes = likes.value
      if (props.artwork.likeCount !== undefined) props.artwork.likeCount = likes.value
      if (props.artwork.liked !== undefined) props.artwork.liked = liked.value
      emit('like-updated', { id: props.artwork.id, liked: liked.value, likeCount: likes.value })
    } else throw new Error(response?.msg || '操作失败')
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  }
}

const toggleFavorite = async () => {
  if (props.artwork.status === 'pending') {
    ElMessage.warning('该作品正在审核中，暂时无法收藏')
    return
  }
  if (!props.artwork?.id) return
  try {
    const res = await favoriteApi.toggleFavorite({
      mediaId: props.artwork.id,
      userId: userStore.currentUser.id,
      mediaSource: mediaSource.value
    })
    if (res.code === 0) {
      isFaved.value = !isFaved.value
      ElMessage.success(isFaved.value ? '已收藏' : '已取消收藏')
    } else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error('操作失败') }
}

const popularLevel = computed(() => {
  const v = props.artwork.viewCount || 0
  if (v >= 100000) return 'purple'
  if (v >= 10000) return 'pink'
  if (v >= 1000) return 'yellow'
  return null
})
const popularLabel = computed(() => {
  const v = props.artwork.viewCount || 0
  if (v >= 100000) return '爆款'
  if (v >= 10000) return '热门'
  if (v >= 1000) return '人气'
  return ''
})
const formattedViewCount = computed(() => {
  const v = props.artwork.viewCount || 0
  if (v >= 1000000) return (v / 1000000).toFixed(1).replace(/\.0$/, '') + 'M'
  if (v >= 1000) return (v / 1000).toFixed(1).replace(/\.0$/, '') + 'K'
  return String(v)
})
const formattedLikeCount = computed(() => {
  const v = props.artwork.likes || 0
  if (v >= 1000000) return (v / 1000000).toFixed(1).replace(/\.0$/, '') + 'M'
  if (v >= 1000) return (v / 1000).toFixed(1).replace(/\.0$/, '') + 'K'
  return String(v)
})
const isNew = computed(() => {
  const t = props.artwork.uploadTime
  if (!t) return false
  return (Date.now() - new Date(t).getTime()) < 3 * 24 * 60 * 60 * 1000
})

// 点击事件处理函数
const handleClick = (artwork) => {
  // // 如果作品状态为'pending'，则显示警告消息并返回
  // if (artwork.status === 'pending') {
  //   ElMessage.warning('该作品正在审核中，暂时无法查看')
  //   return
  // }
  emit('click', artwork)
}

</script>

<style scoped>
/* 保持原有样式不变 */
.art-frame {
  position: relative;
  height: 460px;
  width: 100%;
  border: 10px solid #dfb6b6;
  background: #ffffff;
  box-shadow: 0 10px 15px rgba(78, 240, 86, 0.5);
  transition: all 0.3s ease;
  cursor: pointer;
  overflow: hidden;
}

.art-frame:hover {
  transform: translateY(-5px);
  box-shadow: 0 10px 20px rgba(209, 146, 146, 0.2);
}

/* 媒体容器样式 */
.media-container {
  position: relative;
  height: 350px;
  width: 100%;
  overflow: hidden;
}

.media-wrapper {
  position: relative;
  width: 100%;
  height: 100%;
}

.ai-tag {
  position: absolute;
  top: 10px;
  left: 10px;
  background-color: rgba(255, 0, 0, 0.7);
  box-shadow: 0px 0px 20px rgba(6, 240, 96, 0.8);
  color: white;
  padding: 6px 10px;
  border-radius: 4px;
  font-size: 12px;
}

/* 分享按钮（右上角） */
.share-tag {
  position: absolute;
  top: 10px;
  right: 10px;
  background-color: rgba(102, 126, 234, 0.85);
  box-shadow: 0 2px 8px rgba(0,0,0,0.3);
  color: white;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 14px;
  cursor: pointer;
  z-index: 5;
  transition: transform 0.2s, box-shadow 0.2s;
}
.share-tag:hover {
  transform: scale(1.15);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.6);
}

.view-count-badge {
  position: absolute;
  bottom: 8px;
  left: 8px;
  display: flex;
  align-items: center;
  gap: 4px;
  background: rgba(0, 0, 0, 0.6);
  backdrop-filter: blur(4px);
  color: #fff;
  padding: 3px 8px;
  border-radius: 4px;
  font-size: 12px;
  z-index: 5;
}

.view-icon {
  font-size: 12px;
  line-height: 1;
}

.view-number {
  font-weight: bold;
  font-family: 'Courier New', Courier, monospace;
  color: #ddd;
}

/* 视频包装器 */
.video-wrapper {
  cursor: pointer;
}

.video-wrapper:hover .video-play-overlay {
  opacity: 1;
}

/* 视频播放覆盖层 */
.video-play-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.video-play-button {
  width: 60px;
  height: 60px;
  background: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(10px);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 2px solid rgba(255, 255, 255, 0.3);
  transition: all 0.3s ease;
}

.video-wrapper:hover .video-play-button {
  background: rgba(54, 196, 221, 0.7);
  transform: scale(1.1);
  border-color: rgba(255, 255, 255, 0.5);
}

.play-icon {
  width: 24px;
  height: 24px;
  margin-left: 4px;
}

.art-image {
  height: 100%;
  width: 100%;
  object-fit: cover;
  display: block;
  transition: filter 0.3s ease;
}

.blur-image {
  filter: blur(8px);
}

.pending-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-color: rgba(0, 0, 0, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: not-allowed;
}

.pending-text {
  color: rgb(18, 187, 253);
  font-size: 24px;
  font-weight: bold;
  font-family: 'Courier New', Courier, monospace;
  font-style: italic;
  text-shadow: 2px 4px 4px rgba(243, 43, 43, 0.8);
  background-color: rgba(0, 0, 0, 0.7);
  padding: 8px 16px;
  border-radius: 4px;
}

.art-info {
  width: auto;
  padding: 10px;
  background: white;
  opacity: 0.5;
}

.art-title {
  margin: 0;
  font-size: 12px;
  font-weight: bold;
  font-family: 'Courier New', Courier, monospace;
  font-style: italic;
  color: #094de0;
  text-shadow: 10px 10px 20px #2fc6e0;
}

.art-meta {
  display: flex;
  justify-content: space-between;
  margin-top: 5px;
  font-size: 12px;
}

.art-artist {
  font-size: 14px;
  font-weight: bold;
  font-family: 'Courier New', Courier, monospace;
  color: #e963c1;
}

.art-year {
  font-weight: bold;
  font-family: 'Courier New', Courier, monospace;
  font-style: italic;
  color: #1511ee;
}

.art-type {
  font-weight: bold;
  font-family: 'Courier New', Courier, monospace;
  font-style: italic;
  color: #03c263;
}

.like-container {
  display: flex;
  align-items: center;
  margin-top: 8px;
  cursor: pointer;
}

.like-icon {
  font-size: 18px;
  color: #b2c5b7;
  transition: all 0.3s ease;
}

.like-icon:hover {
  transform: scale(1.3);
}

.like-icon.liked {
  color: #f00;
}

.like-icon.disabled {
  opacity: 0.4;
  cursor: not-allowed;
  pointer-events: none;
}

.like-count {
  margin-left: 5px;
  font-size: 14px;
  color: #3d033d;
}

.fav-icon {
  margin-left: 15px;
  font-size: 18px;
  cursor: pointer;
  transition: all 0.5s ease;
}

.fav-icon:hover {
  transform: scale(1.2);
}

.fav-icon.faved {
  filter: none;
}

.badge-row {
  display: flex;
  gap: 6px;
  margin-left: 12px;
}

.popular-badge {
  font-size: 15px;
  padding: 1px 5px;
  border-radius: 8px;
  color: rgb(3, 7, 235);
  font-weight: bold;
  box-shadow: 2px 5px 8px rgba(233, 11, 11, 0.8);
}

.popular-badge.yellow {
  background: #f0ad4e;
}

.popular-badge.pink {
  background: #ff69b4;
}

.popular-badge.purple {
  background: #9b59b6;
}

.new-badge {
  font-size: 15px;
  padding: 1px 5px;
  border-radius: 8px;
  background: #ff4757;
  color: white;
  font-weight: bold;
  box-shadow: 2px 5px 8px rgba(211, 6, 230, 0.8);
}

.public-hidden {
  margin-left: auto;
  font-size: 12px;
  color: #f53ef5;
}
</style>