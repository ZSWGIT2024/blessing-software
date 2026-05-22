<template>
  <transition name="fade">
    <div v-if="isVisible" class="lightbox" @click.self="close">
      <div class="lightbox-content">
        <button class="close-btn" @click="close" aria-label="Close lightbox">&times;</button>

        <div class="lightbox-body">
          <img v-if="mediaType === 'image'" :src="currentMedia.url" :alt="currentMedia.alt || 'Enlarged media'" @load="handleLoad" />

          <div v-if="showCaption && currentMedia.caption" class="caption">
            {{ currentMedia.caption }}
          </div>
        </div>

        <div v-if="hasMultiple" class="lightbox-controls">
          <button class="nav-btn prev" @click="prevMedia" :disabled="currentIndex === 0" aria-label="Previous media">&larr;</button>
          <span class="counter">{{ currentIndex + 1 }} / {{ mediaItems.length }}</span>
          <button class="nav-btn next" @click="nextMedia" :disabled="currentIndex === mediaItems.length - 1" aria-label="Next media">&rarr;</button>
        </div>

        <!-- 右上角工具栏 -->
        <div class="toolbar">
          <!-- <button class="toolbar-btn like-btn" @click="toggleLike" :title="liked ? '取消点赞' : '点赞'">
            <span class="toolbar-icon" :class="{ 'liked': liked }">❤</span>
            <span class="like-count">{{ likeCount }}</span>
          </button>
          <button class="toolbar-btn fav-btn" @click="toggleFavorite" :title="isFaved ? '取消收藏' : '收藏'">
            <span class="toolbar-icon" :class="{ 'faved': isFaved }">{{ isFaved ? '⭐' : '☆' }}</span>
          </button> -->
          <button v-if="currentMedia.userId === userStore.currentUser.id" class="toolbar-btn edit-btn" @click="showEditForm" title="编辑">
            <span class="toolbar-icon">✏️</span>
          </button>
          <a v-if="currentMedia.status === 'active'" :href="currentMedia.url" download class="toolbar-btn download-btn" title="下载">
            <span class="toolbar-icon">⬇</span>
          </a>
        </div>

        <!-- 左侧折叠信息面板 -->
        <div class="side-panel" :class="{ 'is-expanded': panelExpanded }" @mouseenter="panelExpanded = true" @mouseleave="panelExpanded = false">
          <div class="panel-tab" @click="panelExpanded = !panelExpanded">
            <span class="panel-arrow">{{ panelExpanded ? '◁' : '▷' }}</span>
          </div>
          <div class="panel-body">
            <h2>作品标题: {{ currentMedia.filename || currentMedia.title }}</h2>
            <p class="artist">作者: {{ currentMedia.artist || userStore.currentUser.username }}</p>
            <p class="description">作品描述: {{ currentMedia.description }}</p>
            <button v-if="currentMedia.userId === userStore.currentUser.id" class="detail-toggle-button" @click="showDetails = !showDetails">
              {{ showDetails ? '收起详情' : '显示详情' }}
            </button>
            <div v-if="showDetails" class="detail-content">
              <p class="category">作品分类: {{ currentMedia.category }}</p>
              <p class="resolution">分辨率: {{ currentMedia.resolution || (currentMedia.width && currentMedia.height ? currentMedia.width + 'x' + currentMedia.height : '') }}</p>
              <p class="size">文件大小: {{ currentMedia.fileSize }}</p>
              <p class="views">浏览量: {{ currentMedia.viewCount }}</p>
              <p class="year">上传时间: {{ currentMedia.uploadTime || currentMedia.year }}</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  </transition>
  <!-- 编辑表单 -->
  <div v-if="isEditVisible" class="edit-modal-overlay" @click.self="hideEditForm">
    <div class="edit-form-container">
      <form class="edit-form" @submit.prevent="updateImage">
        <div class="form-header">
          <h3>编辑作品信息</h3>
          <button type="button" class="close-edit-btn" @click="hideEditForm">×</button>
        </div>
        <div class="form-group">
          <label class="form-label">主题：</label>
          <input v-model="filename" placeholder="请输入作品主题（选填）" class="form-input" maxlength="36">
          <div class="input-counter">{{ filename.length }}/36</div>
        </div>
        <div class="form-group">
          <label class="form-label">描述：</label>
          <textarea v-model="description" placeholder="请描述一下你的作品（选填）" class="form-textarea" maxlength="66" rows="3"></textarea>
          <div class="textarea-counter">{{ description.length }}/66</div>
        </div>
        <div class="form-group">
          <label class="form-label">分类:
            <strong class="form-category">{{ currentMedia.category }}</strong>
          </label>
        </div>
        <div class="form-group">
          <label class="privacy-label">
            <input type="checkbox" v-model="isPublic" class="privacy-checkbox">
            <span class="privacy-text">公开分享</span>
          </label>
          <p class="privacy-hint">公开后其他用户可以查看和点赞你的作品</p>
        </div>
        <div class="form-group" v-if="isTagsVisible">
          <label class="form-label">审核失败详情：</label>
          <span class="form-tags" style="color: red; font-weight: bold;">{{ currentMedia.tags }}</span>
        </div>
        <div class="form-buttons">
          <button type="submit" class="form-submit" v-if="currentMedia.status === 'active'">保存修改</button>
          <button type="button" class="form-submit" v-if="currentMedia.status === 'pending' || currentMedia.status === 'hidden'" @click="isTagsVisible = true">查看详情</button>
          <button type="button" class="form-cancel" @click="hideEditForm" v-if="currentMedia.status === 'active'">取消</button>
          <button type="button" class="form-delete" @click="deleteImage">删除图片</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useUserInfoStore } from '@/stores/userInfo'
import { ElMessage, ElMessageBox } from 'element-plus'
import { updateMediaService, deleteMediaService, toggleLikeService, incrementMediaViewService, checkMediaLikeStatusService } from '@/api/media'
import { toggleLikeSubmitService, incrementSubmitViewService, checkSubmitLikeStatusService } from '@/api/submit'
import * as favoriteApi from '@/api/favoriteApi'

const props = defineProps({
  mediaItems: {
    type: Array,
    validator: items => items.every(item => item.url)
  },
  initialIndex: Number,
  showCaption: Boolean,
  showActions: Boolean,
  image: String,
  title: String
})

const emit = defineEmits(['close', 'update:index', 'like', 'share', 'download'])
const userStore = useUserInfoStore()
const isVisible = ref(false)
const isTagsVisible = ref(false)
const currentIndex = ref(props.initialIndex)
const isLoading = ref(true)
const showDetails = ref(false)
const panelExpanded = ref(false)

const currentMedia = computed(() => props.mediaItems[currentIndex.value])
const mediaType = computed(() => {
  const url = currentMedia.value.url.toLowerCase()
  return url.match(/\.(mp4|webm|ogg)$/) ? 'video' : 'image'
})
const hasMultiple = computed(() => props.mediaItems.length > 1)

const isEditVisible = ref(false)
const filename = ref('')
const description = ref('')
const isPublic = ref(true)

const liked = ref(false)
const likeCount = ref(0)
const isFaved = ref(false)

// 判断是否为AI作品，选择对应的API
const isAI = computed(() => (currentMedia.value.category || '').includes('AI'))
const likeService = computed(() => isAI.value ? toggleLikeService : toggleLikeSubmitService)
const viewService = computed(() => isAI.value ? incrementMediaViewService : incrementSubmitViewService)
const likeStatusService = computed(() => isAI.value ? checkMediaLikeStatusService : checkSubmitLikeStatusService)

const lastViewedId = ref(null)

const syncCurrentState = async () => {
  const m = currentMedia.value
  liked.value = m.liked || false
  likeCount.value = m.likeCount || 0
  isFaved.value = m.favorited || false
  showDetails.value = false
  panelExpanded.value = false

  if (!m.id) return
  const mediaSource = isAI.value ? 'user_media' : 'submit_media'
  try {
    const [likeRes, favRes] = await Promise.all([
      likeStatusService.value(m.id, userStore.currentUser.id),
      favoriteApi.checkFavorite(m.id, mediaSource)
    ])
    if (likeRes?.code === 0) liked.value = likeRes.data?.liked || false
    if (favRes?.code === 0) isFaved.value = favRes.data?.favorited || false
  } catch (e) { /* ignore */ }
}

// 切换到新图片时同步状态并增加浏览数
watch(currentIndex, (newVal, oldVal) => {
  if (oldVal !== undefined) {
    syncCurrentState()
    incrementView()
  }
})

// 打开 lightbox 时同步状态并增加浏览数（同一图片只增一次）
watch(isVisible, (v) => {
  if (v) {
    syncCurrentState()
    const id = currentMedia.value?.id
    if (id && lastViewedId.value !== id) {
      lastViewedId.value = id
      incrementView()
    }
  }
})

function incrementView() {
  const m = currentMedia.value
  const id = m?.id
  if (id) {
    lastViewedId.value = id
    viewService.value(id).then(() => {
      if (m.viewCount != null) m.viewCount++
    }).catch(() => {})
  }
}

const showEditForm = () => {
  filename.value = currentMedia.value.filename || ''
  description.value = currentMedia.value.description || ''
  isPublic.value = currentMedia.value.isPublic !== false
  isEditVisible.value = true
}

const hideEditForm = () => {
  isEditVisible.value = false
}

const updateImage = async () => {
  try {
    const updateData = {
      userId: currentMedia.value.userId,
      filename: filename.value,
      description: description.value,
      category: currentMedia.value.category,
      isPublic: isPublic.value
    }
    if (currentMedia.value.status !== 'active') {
      isTagsVisible.value = true
      return
    } else {
      isTagsVisible.value = false
    }
    const res = await updateMediaService(currentMedia.value.id, updateData)
    if (res.code === 0) {
      ElMessage.success('更新成功')
      const m = currentMedia.value
      if (updateData.filename) m.filename = updateData.filename
      if (updateData.description) m.description = updateData.description
      if (updateData.isPublic !== undefined) m.isPublic = updateData.isPublic
      hideEditForm()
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
    const res = await deleteMediaService(currentMedia.value.id, currentMedia.value.userId)
    if (res.code === 0) {
      ElMessage.success('删除成功')
      hideEditForm()
      emit('close')
    } else {
      ElMessage.error('删除失败')
    }
  }).catch(() => {
    ElMessage.info('已取消删除')
  })
}

const toggleLike = async () => {
  const m = currentMedia.value
  if (!m?.id) return
  try {
    const res = await likeService.value(m.id, userStore.currentUser.id)
    if (res?.code === 0) {
      liked.value = !liked.value
      likeCount.value = liked.value ? likeCount.value + 1 : Math.max(0, likeCount.value - 1)
      if (m.likeCount != null) m.likeCount = likeCount.value
      if (m.liked != null) m.liked = liked.value
    }
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const toggleFavorite = async () => {
  const m = currentMedia.value
  if (!m?.id) return
  try {
    const mediaSource = isAI.value ? 'user_media' : 'submit_media'
    const res = await favoriteApi.toggleFavorite({ mediaId: m.id, userId: userStore.currentUser.id, mediaSource })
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

function open(index = 0) {
  if (props.mediaItems.length === 0) return
  currentIndex.value = Math.max(0, Math.min(index, props.mediaItems.length - 1))
  isVisible.value = true
  document.body.style.overflow = 'hidden'
  addKeyListeners()
}

function close() {
  isVisible.value = false
  document.body.style.overflow = ''
  removeKeyListeners()
  emit('close')
}

function nextMedia() {
  if (currentIndex.value < props.mediaItems.length - 1) {
    currentIndex.value++
    isLoading.value = true
    emit('update:index', currentIndex.value)
  }
}

function prevMedia() {
  if (currentIndex.value > 0) {
    currentIndex.value--
    isLoading.value = true
    emit('update:index', currentIndex.value)
  }
}

function handleLoad() {
  isLoading.value = false
}

function handleKeyDown(e) {
  switch (e.key) {
    case 'Escape': close(); break
    case 'ArrowRight': nextMedia(); break
    case 'ArrowLeft': prevMedia(); break
  }
}

function addKeyListeners() {
  window.addEventListener('keydown', handleKeyDown)
}

function removeKeyListeners() {
  window.removeEventListener('keydown', handleKeyDown)
}

onMounted(() => {
  if (props.initialIndex >= 0) {
    open(props.initialIndex)
  }
})

onBeforeUnmount(() => {
  removeKeyListeners()
  document.body.style.overflow = ''
})

defineExpose({ open, close })
</script>

<style scoped>
.lightbox {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(216, 116, 155, 0.6);
  box-shadow: 0 0 10px rgba(37, 228, 62, 0.8);
  z-index: 1000;
}

.lightbox-content {
  position: relative;
  max-width: 100%;
  max-height: 100%;
}

.lightbox-body {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.lightbox-body img {
  position: fixed;
  width: auto;
  height: 850px;
  top: 2%;
}

.caption {
  position: fixed;
  bottom: 20px;
  left: 50%;
  transform: translateX(-50%);
  background: rgba(143, 116, 116, 0.4);
  padding: 8px 16px;
  border-radius: 4px;
  max-width: 80%;
}

.lightbox-controls {
  position: fixed;
  bottom: -5px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  align-items: center;
  background: rgba(90, 74, 74, 0.1);
  padding: 8px 16px;
  border-radius: 4px;
}

.close-btn {
  position: absolute;
  top: 10px;
  right: 30px;
  background: none;
  border: none;
  color: rgb(39, 211, 159);
  font-size: 4rem;
  cursor: pointer;
}

.close-btn:hover {
  color: rgb(252, 48, 241);
}

.nav-btn {
  font-family: 'Noto Sans SC', sans-serif;
  background: rgba(255, 255, 255, 0.0001);
  border: none;
  color: rgb(214, 26, 26);
  padding: 0.5rem 1rem;
  margin: 0 1rem;
  border-radius: 4px;
  cursor: pointer;
  font-size: 2rem;
}

.nav-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.counter {
  margin: 0 1rem;
  color: rgb(229, 245, 5);
}

/* ===== 右上角工具栏 ===== */
.toolbar {
  position: fixed;
  top: 20px;
  right: 80px;
  display: flex;
  gap: 12px;
  z-index: 10;
}

.toolbar-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  background: rgba(50, 17, 236, 0.4);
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
  background: rgba(14, 216, 206, 0.5);
  transform: scale(1.1);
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
  0% { transform: scale(1); }
  50% { transform: scale(1.3); }
  100% { transform: scale(1); }
}

.like-count {
  font-size: 14px;
  font-weight: bold;
  color: #ffe4e4;
  min-width: 18px;
  text-align: center;
}

/* ===== 左侧折叠信息面板 ===== */
.side-panel {
  position: fixed;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  display: flex;
  z-index: 10;
  transition: transform 0.35s cubic-bezier(0.4, 0, 0.2, 1);
}

.side-panel:not(.is-expanded) {
  transform: translateY(-50%) translateX(calc(-100% + 28px));
}

.panel-tab {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  min-height: 80px;
  background: rgba(0, 0, 0, 0.6);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-left: none;
  border-radius: 0 8px 8px 0;
  cursor: pointer;
  flex-shrink: 0;
  transition: background 0.3s;
}

.panel-tab:hover {
  background: rgba(45, 200, 180, 0.5);
}

.panel-arrow {
  color: #42e9e0;
  font-size: 16px;
  user-select: none;
}

.panel-body {
  background: rgba(0, 0, 0, 0.75);
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-left: none;
  border-radius: 0 12px 12px 0;
  padding: 20px 24px;
  width: 280px;
  max-height: 80vh;
  overflow-y: auto;
  color: rgb(66, 206, 199);
  font-family: 'Courier New', Courier, monospace;
  font-size: 14px;
  backdrop-filter: blur(8px);
}

.panel-body h2 {
  font-size: 16px;
  margin: 0 0 8px 0;
  color: #42e9e0;
}

.panel-body .artist {
  color: #e963c1;
  margin: 0 0 8px 0;
}

.panel-body .description {
  color: #bbb;
  margin: 0 0 10px 0;
}

.detail-toggle-button {
  background: rgba(255, 255, 255, 0.15);
  color: rgb(67, 195, 218);
  border: 1px solid rgba(255, 255, 255, 0.3);
  padding: 4px 12px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 13px;
  transition: all 0.3s ease;
}

.detail-toggle-button:hover {
  background: rgba(67, 195, 218, 0.3);
}

.detail-content {
  margin-top: 10px;
  padding: 10px;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 6px;
  border-left: 3px solid #007bff;
  animation: fadeIn 0.3s ease;
}

.detail-content p {
  margin: 4px 0;
  font-size: 13px;
  color: #ccc;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(-10px); }
  to { opacity: 1; transform: translateY(0); }
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 768px) {
  .lightbox-content {
    max-width: 95%;
  }
}

/* ===== 编辑表单样式 ===== */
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
  z-index: 2000;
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
</style>
