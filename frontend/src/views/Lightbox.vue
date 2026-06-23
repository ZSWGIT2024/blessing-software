<template>
  <div class="lightbox-overlay">
    <div class="lightbox-content">
      <button class="close-button" @click="close">×</button>

      <!-- 缩放工具栏 -->
      <div class="zoom-toolbar">
        <button class="zoom-btn" @click="zoomOut" title="缩小">−</button>
        <span class="zoom-level">{{ zoomPercent }}%</span>
        <button class="zoom-btn" @click="zoomIn" title="放大">+</button>
        <button class="zoom-btn zoom-reset" @click="reset" title="重置">1:1</button>
      </div>
      <button v-if="currentIndex > 0" class="nav-button prev-button" @click="prevImage">❮</button>
      <div class="image-zoom-container"
        @wheel="onWheel" @mousedown="onMouseDown" @mousemove="onMouseMove"
        @mouseup="onMouseUp" @mouseleave="onMouseUp" @dblclick="onDblClick">
        <img :src="currentImage.image" :alt="currentImage.title" class="lightbox-image" :style="imgStyle" />
      </div>
      <button v-if="currentIndex < images.length - 1" class="nav-button next-button" @click="nextImage">❯</button>

      <!-- 右上角工具栏 -->
      <div class="toolbar">
        <button v-if="!currentImage.local" class="toolbar-btn like-btn" @click="toggleLike" :disabled="isOwnMedia"
          :title="isOwnMedia ? '不能给自己的作品点赞' : (liked ? '取消点赞' : '点赞')" :class="{ 'disabled-btn': isOwnMedia }">
          <span class="toolbar-icon" :class="{ 'liked': liked }">❤</span>
        </button>
        <button v-if="!currentImage.local" class="toolbar-btn fav-btn" @click="toggleFavorite"
          :title="isFaved ? '取消收藏' : '收藏'">
          <span class="toolbar-icon" :class="{ 'faved': isFaved }">{{ isFaved ? '⭐' : '☆' }}</span>
        </button>
        <button v-if="currentImage.userId === userStore.currentUser.id" class="toolbar-btn edit-btn"
          @click="showEditForm" title="编辑">
          <span class="toolbar-icon">✏️</span>
        </button>
        <!-- 下载按钮：VIP/自己作品免费，新作品(3天内)消耗20电力 -->
        <a v-if="currentImage.userId === userStore.currentUser.id" :href="currentImage.image" download
          class="toolbar-btn download-btn" title="免费下载" @click="trackFreeDownload">
          <span class="toolbar-icon">⬇</span>
        </a>
        <a v-else-if="isVip" :href="currentImage.image" download class="toolbar-btn download-btn" title="VIP免费下载"
          @click="trackVipDownload">
          <span class="toolbar-icon">⬇</span>
          <span class="download-badge vip-badge-free">VIP</span>
        </a>
        <button v-else-if="isNewWork && currentImage.image" class="toolbar-btn download-btn coin-download"
          title="下载需消耗电力" @click="handleCoinDownload">
          <span class="toolbar-icon">⬇</span>
          <span class="download-badge coin-badge">20⚡️</span>
        </button>
        <a v-else :href="currentImage.image" download class="toolbar-btn download-btn" title="下载"
          @click="trackFreeDownload">
          <span class="toolbar-icon">⬇</span>
        </a>
      </div>

      <!-- 左侧折叠信息面板（全高，含评论区，仅点击箭头展开/折叠） -->
      <div v-if="!currentImage.local" class="side-panel" :class="{ 'is-expanded': panelExpanded }">
        <div class="panel-body">
          <div class="panel-info">
            <p class="title">标题:
              <span class="title-text">{{ currentImage.title }}</span>
            </p>
            <p class="artist">作者:
              <span class="artist-name">{{ currentImage.artist || userStore.currentUser.username }}</span>
            </p>
            <p class="description">作品描述:
              <span class="description-text">{{ currentImage.description || '暂无描述' }}</span>
            </p>
            <button class="detail-toggle-button" @click="showDetails = !showDetails">
              {{ showDetails ? '收起详情 ▲' : '显示详情 ▼' }}
            </button>
            <div v-if="showDetails" class="detail-content">
              <p>分类: {{ currentImage.category }}</p>
              <p>分辨率: {{ (((currentImage.width !== 0 && currentImage.width !== undefined)) ? currentImage.width + 'x' +
                currentImage.height : '未知') }}</p>
              <p>文件大小: {{ currentImage.fileSize || '未知' }}</p>
              <p>浏览量: {{ currentImage.viewCount || 0 }}</p>
              <p>点赞量: {{ currentImage.likeCount || currentImage.likes || 0 }}</p>
              <p>上传时间: {{ currentImage.year || currentImage.uploadTime }}</p>
            </div>
          </div>
          <!-- AI生成资源信息 -->
          <GenerationResources :generationResources="currentImage.generationResources" />
          <!-- 评论区 -->
          <div class="panel-comments">
            <CommentPanel v-if="currentImage.id && !currentImage.local" :key="currentImage.id"
              :mediaId="currentImage.id" :media-source="mediaSource" />
          </div>
        </div>
        <div class="panel-tab" @click="panelExpanded = !panelExpanded">
          <span class="panel-arrow">{{ panelExpanded ? '◁' : '▷' }}</span>
        </div>
      </div>
    </div>
  </div>
  <!-- 编辑表单 -->
  <div v-if="isEditVisible" class="edit-modal-overlay">
    <div class="edit-form-container">
      <form class="edit-form" @submit.prevent="updateImage">
        <div class="form-header">
          <h3>编辑作品信息</h3>
          <button type="button" class="close-edit-btn" @click="handleCloseEdit">×</button>
        </div>
        <div class="form-group">
          <label class="form-label">主题：</label>
          <input v-model="filename" placeholder="请输入作品主题（选填）" class="form-input" maxlength="36">
          <div class="input-counter">{{ filename.length }}/36</div>
        </div>
        <div class="form-group">
          <label class="form-label">描述：</label>
          <textarea v-model="description" placeholder="请描述一下你的作品（选填）" class="form-textarea" maxlength="66"
            rows="3"></textarea>
          <div class="textarea-counter">{{ description.length }}/66</div>
        </div>
        <div class="form-group">
          <label class="form-label">分类:
            <strong class="form-category">{{ currentImage.category }}</strong>
          </label>
        </div>
        <div class="form-group">
          <label class="privacy-label">
            <input type="checkbox" v-model="isPublic" class="privacy-checkbox">
            <span class="privacy-text">公开分享</span>
          </label>
          <p class="privacy-hint">公开后其他用户可以查看和点赞你的作品</p>
        </div>
        <div class="form-buttons">
          <button type="submit" class="form-submit">保存修改</button>
          <button type="button" class="form-cancel" @click="handleCloseEdit">取消</button>
          <button type="button" class="form-delete" @click="deleteImage">删除图片</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useUserInfoStore } from '@/stores/userInfo'
import CommentPanel from '@/components/CommentPanel.vue'
import GenerationResources from '@/components/GenerationResources.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { updateMediaService, deleteMediaService, toggleLikeService, incrementMediaViewService, checkMediaLikeStatusService } from '@/api/media'
import { toggleLikeSubmitService, incrementSubmitViewService, checkSubmitLikeStatusService, updateSubmitService, deleteSubmitService } from '@/api/submit'
import { spendPointsService, recordDownloadService } from '@/api/user'
import { useGlobalCoinToast } from '@/composables/useCoinToast'
import { useImageZoom } from '@/composables/useImageZoom'
import * as favoriteApi from '@/api/favoriteApi'

const props = defineProps({
  images: {
    type: Array,
    required: true
  },
  currentIndex: {
    type: Number,
    required: true
  }
})

const emit = defineEmits(['close', 'change-image', 'deleted', 'updated'])
const userStore = useUserInfoStore()
const coinToast = useGlobalCoinToast()
const { scale, zoomPercent, imgStyle, dragging, onWheel, onDblClick, onMouseDown, onMouseMove, onMouseUp, zoomIn, zoomOut, reset } = useImageZoom()

const isVip = computed(() => {
  const vt = userStore.currentUser?.vipType
  return vt && vt > 0
})

// 判断是否为3天内上传的新作品
const isNewWork = computed(() => {
  const t = currentImage.value.uploadTime
  if (!t) return false
  return (Date.now() - new Date(t).getTime()) < 3 * 24 * 60 * 60 * 1000
})

const currentImage = computed(() => {
  const image = props.images[props.currentIndex]
  if (image && image.mediaType === 'video') {
    console.warn('Lightbox 不应该接收到视频数据')
    return {}
  }
  return image || {}
})

const showDetails = ref(false)
const panelExpanded = ref(false)
const isEditVisible = ref(false)
const filename = ref('')
const description = ref('')
const isPublic = ref(true)

const liked = ref(false)
const likeCount = ref(0)
const isFaved = ref(false)
const isOwnMedia = computed(() => currentImage.value.userId != null && currentImage.value.userId === userStore.currentUser?.id)

const isAI = computed(() => {
  const src = currentImage.value._src
  if (src === 'media') return true
  if (src === 'submit') return false
  return (currentImage.value.category || '').includes('（AI）')
})
const mediaSource = computed(() => isAI.value ? 'user_media' : 'submit_media')

const likeService = computed(() => isAI.value ? toggleLikeService : toggleLikeSubmitService)
const viewService = computed(() => isAI.value ? incrementMediaViewService : incrementSubmitViewService)
const likeStatusService = computed(() => isAI.value ? checkMediaLikeStatusService : checkSubmitLikeStatusService)

const syncCurrentState = async () => {
  const img = currentImage.value
  liked.value = img.liked || false
  likeCount.value = img.likeCount || 0
  isFaved.value = img.favorited || false
  showDetails.value = false
  panelExpanded.value = false
  reset()

  if (!img.id) return
  try {
    const [likeRes, favRes] = await Promise.all([
      likeStatusService.value(img.id, userStore.currentUser.id),
      favoriteApi.checkFavorite(img.id, mediaSource.value)
    ])
    if (likeRes?.code === 0) liked.value = likeRes.data?.liked || false
    if (favRes?.code === 0) isFaved.value = favRes.data?.favorited || false
  } catch (e) { /* ignore */ }
}

const lastViewedId = ref(null)

// 初始同步
syncCurrentState()

// 监听切换图片时更新状态并增加浏览数
watch(() => props.currentIndex, (newVal, oldVal) => {
  if (oldVal !== undefined) {
    syncCurrentState()
    incrementView()
  }
})

// 初始打开时增加浏览数
const initDone = ref(false)
watch(currentImage, (img) => {
  if (img?.id && !initDone.value) {
    initDone.value = true
    incrementView()
  }
}, { immediate: true })

const formatFileSize = (bytes) => {
  if (!bytes || bytes === 0) return '未知'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1048576) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1048576).toFixed(1) + ' MB'
}

function incrementView() {
  const img = currentImage.value
  const id = img?.id
  if (id) {
    lastViewedId.value = id
    viewService.value(id).then(() => {
      if (img.viewCount != null) img.viewCount++
    }).catch(() => { })
  }
}

// 新作品非VIP用户电力下载
const handleCoinDownload = async () => {
  const cost = 20
  const balance = userStore.currentUser?.coinBalance || 0

  try {
    await ElMessageBox.confirm(
      `此为新作品（3天内上传），下载需要消耗 ${cost}⚡️ 电力。\n当前电力余额：${balance}⚡️\n确定要继续吗？`,
      '电力下载确认',
      { confirmButtonText: '确认下载', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }

  try {
    const res = await spendPointsService(cost, 'download', currentImage.value?.id,
      '下载新作品图片', {
        mediaId: currentImage.value?.id, mediaSource: mediaSource.value, mediaType: 'image',
      ownerId: currentImage.value?.userId, mediaTitle: currentImage.value?.title
    })
    if (res.code === 0) {
      if (userStore.currentUser) userStore.currentUser.coinBalance = (balance - cost)
      ElMessage.success(`下载成功，消耗 ${cost}⚡️，剩余 ${balance - cost}⚡️`)
      // 触发文件下载
      const a = document.createElement('a')
      a.href = currentImage.value.image
      a.download = ''
      a.click()
    } else {
      ElMessage.error(res.msg || '电力不足，下载失败')
    }
  } catch (e) {
    ElMessage.error(e?.message || '下载失败')
  }
}

// 追踪免费下载
const trackFreeDownload = () => {
  recordDownloadService('free', currentImage.value?.id, mediaSource.value, 'image', '免费下载图片').catch(() => { })
}

// 追踪VIP下载
const trackVipDownload = () => {
  recordDownloadService('vip', currentImage.value?.id, mediaSource.value, 'image', 'VIP免费下载图片').catch(() => { })
}

const showEditForm = () => {
  filename.value = currentImage.value.title || ''
  description.value = currentImage.value.description || ''
  isPublic.value = currentImage.value.isPublic !== false
  isEditVisible.value = true
}

const hideEditForm = () => {
  isEditVisible.value = false
}

// 检测编辑表单内容是否有变更
const hasEditChanges = () => {
  return filename.value !== (currentImage.value.title || '') ||
    description.value !== (currentImage.value.description || '') ||
    isPublic.value !== (currentImage.value.isPublic !== false)
}

// 关闭编辑窗口，内容有变更时二次确认
const handleCloseEdit = () => {
  if (hasEditChanges()) {
    ElMessageBox.confirm('内容已修改，关闭将丢失所有更改，确定要关闭吗？', '确认关闭', {
      confirmButtonText: '确定关闭',
      cancelButtonText: '继续编辑',
      type: 'warning'
    }).then(() => {
      hideEditForm()
    }).catch(() => { })
  } else {
    hideEditForm()
  }
}

const updateImage = async () => {
  try {
    const updateData = {
      userId: currentImage.value.userId,
      filename: filename.value,
      description: description.value,
      isPublic: isPublic.value
    }
    const updateApi = isAI.value ? updateMediaService : updateSubmitService
    const res = await updateApi(currentImage.value.id, updateData)
    if (res.code === 0) {
      ElMessage.success('更新成功')
      const img = currentImage.value
      if (updateData.filename) img.title = updateData.filename
      if (updateData.description) img.description = updateData.description
      if (updateData.isPublic !== undefined) img.isPublic = updateData.isPublic
      hideEditForm()
      emit('updated', { id: img.id, title: img.title, description: img.description, isPublic: img.isPublic })
      emit('close')
    } else {
      ElMessage.error('更新失败')
    }
  } catch (error) {
    ElMessage.error('更新失败')
  }
}

const deleteImage = async () => {
  await ElMessageBox.confirm('确定要删除这张图片吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    const deletedId = currentImage.value.id
    const deleteApi = isAI.value ? deleteMediaService : deleteSubmitService
    const res = await deleteApi(deletedId, currentImage.value.userId)
    if (res.code === 0) {
      ElMessage.success('删除成功')
      hideEditForm()
      emit('deleted', deletedId)
      emit('close')
    } else {
      ElMessage.error('删除失败')
    }
  }).catch(() => {
    ElMessage.info('已取消删除')
  })
}

const toggleLike = async () => {
  if (isOwnMedia.value) { ElMessage.warning('不能给自己的作品点赞'); return }
  const img = currentImage.value
  if (!img?.id) return
  try {
    const res = await likeService.value(img.id, userStore.currentUser.id)
    if (res?.code === 0) {
      liked.value = !liked.value
      likeCount.value = liked.value ? likeCount.value + 1 : Math.max(0, likeCount.value - 1)
      img.likeCount = likeCount.value
      img.liked = liked.value
      img.likes = likeCount.value
      // 通知父组件同步状态
      emit('like-updated', { id: img.id, liked: liked.value, likeCount: likeCount.value })
    }
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const toggleFavorite = async () => {
  const img = currentImage.value
  if (!img?.id) return
  try {
    const res = await favoriteApi.toggleFavorite({ mediaId: img.id, userId: userStore.currentUser.id, mediaSource: mediaSource.value })
    if (res.code === 0) {
      isFaved.value = !isFaved.value
      ElMessage.success(isFaved.value ? '已收藏' : '已取消收藏')
    } else {
      ElMessage.error(res.msg || '操作失败')
    }
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const close = () => {
  emit('close')
}

const prevImage = () => {
  if (props.currentIndex > 0) {
    emit('change-image', props.currentIndex - 1)
  }
}

const nextImage = () => {
  if (props.currentIndex < props.images.length - 1) {
    emit('change-image', props.currentIndex + 1)
  }
}
</script>

<style scoped>
.lightbox-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 5000;
}

.lightbox-content {
  position: relative;
  max-width: 90%;
  max-height: 90%;
  display: flex;
  align-items: center;
}

.image-zoom-container {
  display: flex;
  justify-content: center;
  align-items: center;
  overflow: hidden;
  width: 90vw;
  height: 85vh;
}

.lightbox-image {
  max-width: 90vw;
  max-height: 80vh;
  object-fit: contain;
  display: block;
   box-shadow: 0 0 100px rgba(246, 42, 253, 0.9);
  user-select: none;
  -webkit-user-drag: none;
}

.close-button {
  position: absolute;
  top: 10px;
  right: -50px;
  background: none;
  border: none;
  color: rgb(21, 226, 82);
  font-size: 3rem;
  cursor: pointer;
  z-index: 1;
}

.close-button:hover {
  background: rgba(228, 27, 27, 0.3);
}

/* 缩放工具栏 */
.zoom-toolbar {
  position: fixed;
  left: 50%;
  bottom: 20px;
  transform: translateX(-50%);
  display: flex;
  align-items: center;
  gap: 8px;
  background: rgba(0, 0, 0, 0.6);
  backdrop-filter: blur(6px);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 10px;
  padding: 6px 14px;
  z-index: 20;
}

.zoom-btn {
  background: rgba(255, 255, 255, 0.15);
  border: 1px solid rgba(255, 255, 255, 0.25);
  color: #fff;
  width: 30px;
  height: 30px;
  border-radius: 6px;
  font-size: 16px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.zoom-btn:hover {
  background: rgba(255, 255, 255, 0.3);
}

.zoom-reset {
  font-size: 11px;
  width: auto;
  padding: 0 8px;
}

.zoom-level {
  color: #42e9e0;
  font-size: 13px;
  font-weight: bold;
  min-width: 44px;
  text-align: center;
  user-select: none;
}

.nav-button {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  background: rgba(0, 0, 0, 0.5);
  color: white;
  border: none;
  font-size: 2rem;
  width: 50px;
  height: 100px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.3s;
}

.nav-button:hover {
  background: rgba(0, 0, 0, 0.8);
}

.prev-button {
  position: fixed;
  left: 20px;
  font-size: 70px;
  z-index: 1;
}

.prev-button:hover {
  background: rgba(30, 209, 125, 0.8);
}

.next-button {
  position: fixed;
  right: 20px;
  font-size: 70px;
  z-index: 1;
}

.next-button:hover {
  background: rgba(30, 209, 125, 0.8);
}

/* ===== 右上角工具栏 ===== */
.toolbar {
  position: fixed;
  top: 20px;
  right: 30px;
  display: flex;
  gap: 12px;
  z-index: 10;
}

.toolbar-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  background: rgba(255, 255, 255, 0.15);
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 8px;
  padding: 8px 12px;
  cursor: pointer;
  text-decoration: none;
  transition: all 0.3s ease;
  color: #fff;
  backdrop-filter: blur(4px);
}

.toolbar-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: scale(1.1);
}

.toolbar-btn:disabled,
.disabled-btn {
  opacity: 0.35;
  cursor: not-allowed;
}

.toolbar-btn:disabled:hover,
.disabled-btn:hover {
  transform: none;
  background: rgba(0, 0, 0, 0.6);
}

.toolbar-icon {
  font-size: 20px;
  line-height: 1;
}

.toolbar-icon.liked {
  color: #ff4757;
  animation: heartBeat 0.3s ease;
}

.toolbar-icon.faved {
  filter: drop-shadow(0 0 4px gold);
}

@keyframes heartBeat {
  0% {
    transform: scale(1);
  }

  50% {
    transform: scale(1.3);
  }

  100% {
    transform: scale(1);
  }
}

.like-count {
  font-size: 14px;
  font-weight: bold;
  color: #ffe4e4;
  min-width: 18px;
  text-align: center;
}

/* ===== 左侧折叠信息面板（全高，含评论区） ===== */
.side-panel {
  position: fixed;
  left: 0;
  top: 3%;
  bottom: 3%;
  display: flex;
  z-index: 10;
  background-color: rgba(30, 150, 172, 0.6);
  transition: transform 0.35s cubic-bezier(0.4, 0, 0.2, 1);
}

.side-panel:not(.is-expanded) {
  transform: translateX(calc(-100% + 28px));
}

.panel-tab {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  min-height: 80px;
  background: rgba(45, 200, 180, 0.7);
  border: 2px solid rgba(66, 233, 224, 0.6);
  border-left: none;
  border-radius: 8px 0 0 8px;
  cursor: pointer;
  flex-shrink: 0;
  transition: background 0.3s;
}

.panel-tab:hover {
  background: rgba(66, 233, 224, 0.8);
}

.panel-arrow {
  color: #42e9e0;
  font-size: 16px;
  user-select: none;
}

.panel-body {
  display: flex;
  flex-direction: column;
  background: rgba(0, 0, 0, 0.85);
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-left: none;
  border-radius: 0 12px 12px 0;
  width: 340px;
  height: 100%;
  overflow: hidden;
  backdrop-filter: blur(8px);
}

.panel-info {
  flex-shrink: 0;
  padding: 16px 20px 8px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.panel-info .title {
  color: #c01f50;
  font-size: 15px;
  font-weight: bold;
  margin: 0 0 4px 0;
  font-family: 'Courier New', Courier, monospace;
}

.title-text {
  font-size: 15px;
  margin: 0 0 6px 0;
  color: #42e9e0;
  font-family: 'Courier New', Courier, monospace;
}

.panel-info .artist {
  color: #c01f50;
  margin: 0 0 4px 0;
  font-size: 13px;
}

.artist-name {
  color: #d62d81;
  font-size: 13px;
  font-weight: bold;
  margin-left: 4px;
  cursor: pointer;
}

.artist-name:hover {
  text-decoration: underline;
}

.panel-info .description {
  color: #d42020;
  margin: 0 0 6px 0;
  font-size: 13px;
  line-height: 1.4;
}

.description-text {
  color: #b3d617;
}

.detail-toggle-button {
  background: rgba(255, 255, 255, 0.15);
  color: rgb(67, 195, 218);
  border: 1px solid rgba(255, 255, 255, 0.3);
  padding: 3px 10px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 12px;
  transition: all 0.3s ease;
}

.detail-toggle-button:hover {
  background: rgba(67, 195, 218, 0.3);
}

.detail-content {
  margin-top: 6px;
  padding: 8px;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 6px;
  border-left: 3px solid #007bff;
  animation: fadeIn 0.3s ease;
  font-size: 12px;
}

.detail-content p {
  margin: 3px 0;
  font-size: 12px;
  color: #ccc;
}

.panel-comments {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* ===== 编辑表单样式（保持不变） ===== */
.edit-modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 5000;
}

.edit-form-container {
  width: 450px;
  max-height: 80vh;
  overflow-y: auto;
}

.edit-form {
  background: #da96bb;
  padding: 25px;
  border-radius: 12px;
  box-shadow: 0 0 30px rgba(22, 230, 230, 0.7);
}

.form-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #eee;
}

.form-header h3 {
  margin: 0;
  color: #3edfd7;
}

.close-edit-btn {
  background: white;
  border: 1px solid #50bddf;
  font-size: 40px;
  color: #f12df1;
  cursor: pointer;
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.close-edit-btn:hover {
  background: #f0f0f0;
  color: #333;
}

.form-group {
  margin-bottom: 20px;
}

.form-label {
  display: block;
  margin-bottom: 8px;
  color: #bbdf58;
  font-weight: 500;
}

.form-input {
  width: 95%;
  padding: 12px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  font-size: 14px;
  transition: border-color 0.3s;
}

.form-input:focus {
  outline: none;
  border-color: #4a90e2;
}

.form-input::placeholder {
  color: #999;
}

.input-counter {
  text-align: right;
  margin-top: 5px;
  font-size: 15px;
  color: #3ee768;
}

.form-textarea {
  width: 95%;
  padding: 12px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  font-size: 14px;
  resize: vertical;
  transition: border-color 0.3s;
}

.form-textarea:focus {
  outline: none;
  border-color: #4a90e2;
}

.textarea-counter {
  text-align: right;
  margin-top: 5px;
  font-size: 15px;
  color: #3ee768;
}

.form-category {
  margin-left: 20px;
  font-size: 18px;
  font-family: 'Courier New', Courier, monospace;
  font-style: italic;
  color: #fd1187;
  font-weight: bold;
  text-shadow: 1px 5px 5px rgba(227, 25, 245, 0.5);
}

.privacy-label {
  display: flex;
  align-items: center;
  cursor: pointer;
  margin-bottom: 5px;
}

.privacy-checkbox {
  margin-right: 10px;
  width: 18px;
  height: 18px;
  cursor: pointer;
}

.privacy-text {
  color: #333;
  font-weight: 500;
}

.privacy-hint {
  margin-left: 28px;
  font-size: 13px;
  color: #1a61cc;
  margin-top: 4px;
}

.form-buttons {
  display: flex;
  gap: 15px;
  margin-top: 25px;
}

.form-submit {
  flex: 1;
  padding: 12px;
  background: #4a90e2;
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.form-submit:hover {
  background: #357abd;
  transform: translateY(-2px);
}

.form-cancel {
  flex: 1;
  padding: 12px;
  background: #f0f0f0;
  color: #666;
  border: none;
  border-radius: 8px;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.3s;
}

.form-cancel:hover {
  background: #e0e0e0;
  color: #333;
}

.form-delete {
  flex: 1;
  padding: 12px;
  background: #ff6b6b;
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.form-delete:hover {
  background: #e05757;
  transform: translateY(-2px);
}

.download-badge {
  font-size: 9px;
  padding: 1px 4px;
  border-radius: 6px;
  margin-left: 4px;
  vertical-align: super;
}

.vip-badge-free {
  background: #52c41a;
  color: white;
}

.coin-badge {
  background: #fa8c16;
  color: white;
}

.coin-download:hover {
  background: rgba(250, 140, 22, 0.15);
}
</style>
