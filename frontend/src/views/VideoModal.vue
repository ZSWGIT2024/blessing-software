<template>
  <div class="video-modal" v-show="show" @click.self="close">
    <div class="video-modal-content">
      <button class="video-modal-close" @click="close">×</button>

      <VideoPlayer
        ref="videoPlayerRef"
        :src="video?.filePath"
        :poster="video?.thumbnailPath"
        :autoplay="true"
        :visible="show"
        :video-id="video?.id"
        :media-source="mediaSource"
      />

      <!-- 右上角工具栏 -->
      <div class="toolbar">
        <!-- <button class="toolbar-btn like-btn" @click="toggleLike" :title="liked ? '取消点赞' : '点赞'">
          <span class="toolbar-icon" :class="{ 'liked': liked }">❤</span>
          <span class="like-count">{{ likeCount }}</span>
        </button>
        <button class="toolbar-btn fav-btn" @click="toggleFavorite" :title="isFaved ? '取消收藏' : '收藏'">
          <span class="toolbar-icon" :class="{ 'faved': isFaved }">{{ isFaved ? '⭐' : '☆' }}</span>
        </button> -->
        <button v-if="video?.userId === userStore.currentUser.id" class="toolbar-btn edit-btn" @click="showEditForm" title="编辑">
          <span class="toolbar-icon">✏️</span>
        </button>
        <a v-if="video?.filePath" :href="video.filePath" download class="toolbar-btn download-btn" title="下载">
          <span class="toolbar-icon">⬇</span>
        </a>
      </div>

      <!-- 左侧折叠信息面板 -->
      <div class="side-panel" :class="{ 'is-expanded': panelExpanded }"
        @mouseenter="panelExpanded = true" @mouseleave="panelExpanded = false">
        <div class="panel-tab" @click="panelExpanded = !panelExpanded">
          <span class="panel-arrow">{{ panelExpanded ? '◁' : '▷' }}</span>
        </div>
        <div class="panel-body">
          <h2>作品标题: {{ video?.title || video?.filename }}</h2>
          <p class="artist">作者: {{ video?.artist || userStore.currentUser.username }}</p>
          <p class="description">作品描述: {{ video?.description }}</p>
          <button v-if="video?.userId === userStore.currentUser.id" class="detail-toggle-button" @click="showDetails = !showDetails">
            {{ showDetails ? '收起详情' : '显示详情' }}
          </button>
          <div v-if="showDetails" class="detail-content">
            <p class="category">作品分类: {{ video?.category }}</p>
            <p class="resolution">分辨率: {{ video?.resolution || (video?.width && video?.height ? video.width + 'x' + video.height : '') }}</p>
            <p class="size">文件大小: {{ video?.fileSize }}</p>
            <p class="views">浏览量: {{ currentViewCount }}</p>
            <p class="year">上传时间: {{ video?.uploadTime || video?.year }}</p>
          </div>
        </div>
      </div>
    </div>
  </div>

  <!-- 编辑表单 -->
  <div v-if="isEditVisible" class="edit-modal-overlay" @click.self="hideEditForm">
    <div class="edit-form-container">
      <form class="edit-form" @submit.prevent="updateVideo">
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
          <label class="form-label">分类: <strong class="form-category">{{ video?.category }}</strong></label>
        </div>
        <div class="form-group">
          <label class="privacy-label">
            <input type="checkbox" v-model="isPublic" class="privacy-checkbox">
            <span class="privacy-text">公开分享</span>
          </label>
        </div>
        <div class="form-buttons">
          <button type="submit" class="form-submit">保存修改</button>
          <button type="button" class="form-cancel" @click="hideEditForm">取消</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import VideoPlayer from './VideoPlayer.vue'
import { useUserInfoStore } from '@/stores/userInfo'
import { ElMessage } from 'element-plus'
import { toggleLikeService, incrementMediaViewService, checkMediaLikeStatusService, updateMediaService } from '@/api/media'
import { toggleLikeSubmitService, incrementSubmitViewService, checkSubmitLikeStatusService, updateSubmitService } from '@/api/submit'
import * as favoriteApi from '@/api/favoriteApi'

const props = defineProps({
  mediaItems: { type: Array, validator: items => items.every(item => item.url) },
  show: Boolean,
  video: Object
})

const emit = defineEmits(['close'])
const videoPlayerRef = ref(null)
const userStore = useUserInfoStore()

const showDetails = ref(false)
const panelExpanded = ref(false)
const liked = ref(false)
const likeCount = ref(0)
const isFaved = ref(false)
const currentViewCount = ref(0)

const isAI = computed(() => (props.video?.category || '').includes('AI'))
const mediaSource = computed(() => isAI.value ? 'user_media' : 'submit_media')
const likeService = computed(() => isAI.value ? toggleLikeService : toggleLikeSubmitService)
const viewService = computed(() => isAI.value ? incrementMediaViewService : incrementSubmitViewService)
const likeStatusService = computed(() => isAI.value ? checkMediaLikeStatusService : checkSubmitLikeStatusService)
const updateService = computed(() => isAI.value ? updateMediaService : updateSubmitService)

let viewIncremented = false

const syncState = async () => {
  const v = props.video
  if (!v?.id) return
  liked.value = v.liked || false
  likeCount.value = v.likeCount || 0
  isFaved.value = v.favorited || false
  currentViewCount.value = v.viewCount || 0
  showDetails.value = false
  panelExpanded.value = false

  try {
    const [likeRes, favRes] = await Promise.all([
      likeStatusService.value(v.id, userStore.currentUser.id),
      favoriteApi.checkFavorite(v.id, mediaSource.value)
    ])
    if (likeRes?.code === 0) liked.value = likeRes.data?.liked || false
    if (favRes?.code === 0) isFaved.value = favRes.data?.favorited || false
  } catch (e) { /* ignore */ }
}

watch(() => props.show, async (val) => {
  if (val && props.video?.id) {
    viewIncremented = false
    await syncState()
    if (!viewIncremented) {
      viewIncremented = true
      try {
        await viewService.value(props.video.id)
        currentViewCount.value++
      } catch (e) { /* ignore */ }
    }
  }
}, { immediate: true })

watch(() => props.video, async (newVideo, oldVideo) => {
  if (newVideo && newVideo !== oldVideo && props.show) {
    viewIncremented = false
    await syncState()
    if (!viewIncremented) {
      viewIncremented = true
      try {
        await viewService.value(newVideo.id)
        currentViewCount.value++
      } catch (e) { /* ignore */ }
    }
  }
})

function close() {
  if (videoPlayerRef.value) videoPlayerRef.value.pause()
  emit('close')
}

const toggleLike = async () => {
  const v = props.video
  if (!v?.id) return
  try {
    const res = await likeService.value(v.id, userStore.currentUser.id)
    if (res?.code === 0) {
      liked.value = !liked.value
      likeCount.value = liked.value ? likeCount.value + 1 : Math.max(0, likeCount.value - 1)
      if (v.likeCount != null) v.likeCount = likeCount.value
      if (v.liked != null) v.liked = liked.value
    }
  } catch (e) { ElMessage.error('操作失败') }
}

const toggleFavorite = async () => {
  const v = props.video
  if (!v?.id) return
  try {
    const res = await favoriteApi.toggleFavorite({ mediaId: v.id, userId: userStore.currentUser.id, mediaSource: mediaSource.value })
    if (res.code === 0) {
      isFaved.value = !isFaved.value
      ElMessage.success(isFaved.value ? '已收藏' : '已取消收藏')
    } else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error('操作失败') }
}

// 编辑表单
const isEditVisible = ref(false)
const filename = ref('')
const description = ref('')
const isPublic = ref(true)

const showEditForm = () => {
  filename.value = props.video?.title || props.video?.filename || ''
  description.value = props.video?.description || ''
  isPublic.value = props.video?.isPublic !== false
  isEditVisible.value = true
}

const hideEditForm = () => { isEditVisible.value = false }

const updateVideo = async () => {
  try {
    const updateData = {
      userId: props.video.userId,
      filename: filename.value,
      description: description.value,
      isPublic: isPublic.value
    }
    const res = await updateService.value(props.video.id, updateData)
    if (res.code === 0) {
      ElMessage.success('更新成功')
      const v = props.video
      if (updateData.filename) {
        v.filename = updateData.filename
        if (v.title !== undefined) v.title = updateData.filename
      }
      if (updateData.description) v.description = updateData.description
      if (updateData.isPublic !== undefined) v.isPublic = updateData.isPublic
      hideEditForm()
      emit('close')
    } else {
      ElMessage.error('更新失败')
    }
  } catch (e) { ElMessage.error('更新失败') }
}
</script>

<style scoped>
.video-modal {
  position: fixed; top: 0; left: 0; right: 0; bottom: 0;
  background-color: rgba(0, 0, 0, 0.9);
  z-index: 9999; display: flex; align-items: center; justify-content: center;
  opacity: 0; animation: fadeIn 0.3s forwards;
}
@keyframes fadeIn { to { opacity: 1; } }
.video-modal-content { position: relative; width: 90vw; height: 90vh; max-width: 1600px; max-height: 900px; display: flex; flex-direction: column; }
.video-modal-close { position: absolute; top: -50px; right: 0; background: none; border: none; color: rgb(37, 238, 171); font-size: 50px; cursor: pointer; z-index: 10000; opacity: 0.8; transition: opacity 0.3s; }
.video-modal-close:hover { opacity: 1; color: rgb(226, 66, 173); }

.toolbar { position: absolute; top: 16px; right: 60px; display: flex; gap: 10px; z-index: 10001; }
.toolbar-btn { display: flex; align-items: center; gap: 4px; background: rgba(0,0,0,0.5); border: 1px solid rgba(255,255,255,0.25); border-radius: 8px; padding: 6px 10px; cursor: pointer; text-decoration: none; transition: all 0.3s ease; color: #fff; backdrop-filter: blur(4px); }
.toolbar-btn:hover { background: rgba(255,255,255,0.2); transform: scale(1.1); }
.toolbar-icon { font-size: 18px; line-height: 1; }
.toolbar-icon.liked { color: #ff4757; }
.toolbar-icon.faved { filter: drop-shadow(0 0 4px gold); }
.like-count { font-size: 13px; font-weight: bold; color: #ffe4e4; min-width: 16px; text-align: center; }

.side-panel { position: absolute; left: 0; top: 50%; transform: translateY(-50%); display: flex; z-index: 10001; transition: transform 0.35s cubic-bezier(0.4, 0, 0.2, 1); }
.side-panel:not(.is-expanded) { transform: translateY(-50%) translateX(calc(-100% + 28px)); }
.panel-tab { display: flex; align-items: center; justify-content: center; width: 28px; min-height: 80px; background: rgba(0,0,0,0.6); border: 1px solid rgba(255,255,255,0.2); border-left: none; border-radius: 0 8px 8px 0; cursor: pointer; flex-shrink: 0; transition: background 0.3s; }
.panel-tab:hover { background: rgba(45,200,180,0.5); }
.panel-arrow { color: #42e9e0; font-size: 16px; user-select: none; }
.panel-body { background: rgba(0,0,0,0.75); border: 1px solid rgba(255,255,255,0.15); border-left: none; border-radius: 0 12px 12px 0; padding: 20px 24px; width: 280px; max-height: 80vh; overflow-y: auto; color: rgb(66,206,199); font-family: 'Courier New', Courier, monospace; font-size: 14px; backdrop-filter: blur(8px); }
.panel-body h2 { font-size: 16px; margin: 0 0 8px 0; color: #42e9e0; }
.panel-body .artist { color: #e963c1; margin: 0 0 8px 0; }
.panel-body .description { color: #bbb; margin: 0 0 10px 0; }
.detail-toggle-button { background: rgba(255,255,255,0.15); color: rgb(67,195,218); border: 1px solid rgba(255,255,255,0.3); padding: 4px 12px; border-radius: 8px; cursor: pointer; font-size: 13px; transition: all 0.3s ease; }
.detail-toggle-button:hover { background: rgba(67,195,218,0.3); }
.detail-content { margin-top: 10px; padding: 10px; background: rgba(255,255,255,0.08); border-radius: 6px; border-left: 3px solid #007bff; animation: fadeIn 0.3s ease; }
.detail-content p { margin: 4px 0; font-size: 13px; color: #ccc; }

.edit-modal-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.5); display: flex; justify-content: center; align-items: center; z-index: 20000; }
.edit-form-container { width: 450px; max-height: 80vh; overflow-y: auto; }
.edit-form { background: #da96bb; padding: 25px; border-radius: 12px; box-shadow: 0 0 30px rgba(22,230,230,0.7); }
.form-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; padding-bottom: 15px; border-bottom: 1px solid #eee; }
.form-header h3 { margin: 0; color: #3edfd7; }
.close-edit-btn { background: white; border: 1px solid #50bddf; font-size: 40px; color: #f12df1; cursor: pointer; width: 30px; height: 30px; border-radius: 50%; display: flex; align-items: center; justify-content: center; }
.close-edit-btn:hover { background: #f0f0f0; color: #333; }
.form-group { margin-bottom: 20px; }
.form-label { display: block; margin-bottom: 8px; color: #bbdf58; font-weight: 500; }
.form-input { width: 95%; padding: 12px; border: 2px solid #e0e0e0; border-radius: 8px; font-size: 14px; transition: border-color 0.3s; }
.form-input:focus { outline: none; border-color: #4a90e2; }
.input-counter { text-align: right; margin-top: 5px; font-size: 15px; color: #3ee768; }
.form-textarea { width: 95%; padding: 12px; border: 2px solid #e0e0e0; border-radius: 8px; font-size: 14px; resize: vertical; transition: border-color 0.3s; }
.form-textarea:focus { outline: none; border-color: #4a90e2; }
.textarea-counter { text-align: right; margin-top: 5px; font-size: 15px; color: #3ee768; }
.form-category { margin-left: 20px; font-size: 18px; font-family: 'Courier New', Courier, monospace; font-style: italic; color: #fd1187; font-weight: bold; text-shadow: 1px 5px 5px rgba(227,25,245,0.5); }
.privacy-label { display: flex; align-items: center; cursor: pointer; margin-bottom: 5px; }
.privacy-checkbox { margin-right: 10px; width: 18px; height: 18px; cursor: pointer; }
.privacy-text { color: #333; font-weight: 500; }
.form-buttons { display: flex; gap: 15px; margin-top: 25px; }
.form-submit { flex: 1; padding: 12px; background: #4a90e2; color: white; border: none; border-radius: 8px; font-size: 12px; font-weight: 600; cursor: pointer; transition: all 0.3s; }
.form-submit:hover { background: #357abd; transform: translateY(-2px); }
.form-cancel { flex: 1; padding: 12px; background: #f0f0f0; color: #666; border: none; border-radius: 8px; font-size: 12px; cursor: pointer; transition: all 0.3s; }
.form-cancel:hover { background: #e0e0e0; color: #333; }
</style>
