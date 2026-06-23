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
        :duration="video?.duration"
      />

      <!-- 右上角工具栏 -->
      <div class="toolbar">
        <button v-if="!video?.local" class="toolbar-btn like-btn" @click="toggleLike"
          :disabled="isOwnMedia" :title="isOwnMedia ? '不能给自己的作品点赞' : (liked ? '取消点赞' : '点赞')"
          :class="{ 'disabled-btn': isOwnMedia }">
          <span class="toolbar-icon" :class="{ 'liked': liked }">❤</span>
          <span class="like-count">{{ likeCount }}</span>
        </button>
        <button v-if="!video?.local" class="toolbar-btn fav-btn" @click="toggleFavorite"
          :title="isFaved ? '取消收藏' : '收藏'">
          <span class="toolbar-icon" :class="{ 'faved': isFaved }">{{ isFaved ? '⭐' : '☆' }}</span>
        </button>
        <button v-if="video?.userId === userStore.currentUser.id" class="toolbar-btn edit-btn"
          @click="showEditForm" title="编辑">
          <span class="toolbar-icon">✏️</span>
        </button>
        <a v-if="video?.filePath && isVip" :href="video.filePath" download class="toolbar-btn download-btn"
          title="VIP免费下载" @click="trackVipDownload">
          <span class="toolbar-icon">⬇</span>
          <span class="download-badge vip-badge-free">VIP</span>
        </a>
        <button v-else-if="video?.filePath" class="toolbar-btn download-btn coin-download"
          title="下载需消耗电力" @click="handleCoinDownload">
          <span class="toolbar-icon">⬇</span>
          <span class="download-badge coin-badge">100⚡️</span>
        </button>
      </div>

      <!-- 左侧折叠信息面板（含评论区，仅点击箭头展开/折叠） -->
      <div v-if="!video?.local" class="side-panel" :class="{ 'is-expanded': panelExpanded }">
        <div class="panel-body">
          <div class="panel-info">
            <p class="title">作品标题:
              <span class="title-text">{{ video?.title || video?.filename }}</span>
            </p>
            <p class="artist">作者:
              <span class="artist-name">{{ video?.artist || userStore.currentUser.username }}</span>
            </p>
            <p class="description">作品描述:
              <span class="description-text">{{ video?.description || '暂无描述' }}</span>
            </p>
            <button class="detail-toggle-button" @click="showDetails = !showDetails">
              {{ showDetails ? '收起详情 ▲' : '显示详情 ▼' }}
            </button>
            <div v-if="showDetails" class="detail-content">
              <p>分类: {{ video?.category }}</p>
              <p>分辨率: {{ ((video?.width !== 0 && video?.width !== undefined) ? video.width + 'x' + video.height : '未知') }}</p>
              <p>文件大小: {{ video?.fileSize || '未知' }}</p>
              <p>浏览量: {{ currentViewCount }}</p>
              <p>点赞量: {{ likeCount }}</p>
              <p>上传时间: {{ video?.uploadTime || video?.year }}</p>
            </div>
          </div>
          <!-- 评论区 -->
          <div class="panel-comments">
            <CommentPanel v-if="video?.id" :key="video.id"
              :mediaId="video.id" :media-source="mediaSource" />
          </div>
        </div>
        <div class="panel-tab" @click="panelExpanded = !panelExpanded">
          <span class="panel-arrow">{{ panelExpanded ? '◁' : '▷' }}</span>
        </div>
      </div>
    </div>
  </div>

  <!-- 编辑表单 -->
  <div v-if="isEditVisible" class="edit-modal-overlay" @click.self="handleCloseEdit">
    <div class="edit-form-container">
      <form class="edit-form" @submit.prevent="updateVideo">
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
            <strong class="form-category">{{ video?.category }}</strong>
          </label>
        </div>
        <div class="form-group">
          <label class="privacy-label">
            <input type="checkbox" v-model="isPublic" class="privacy-checkbox">
            <span class="privacy-text">公开分享</span>
          </label>
        </div>
        <div class="form-buttons">
          <button type="submit" class="form-submit">保存修改</button>
          <button type="button" class="form-cancel" @click="handleCloseEdit">取消</button>
          <button type="button" class="form-delete" @click="deleteVideo"
            v-if="video?.userId === userStore.currentUser.id">删除视频</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import VideoPlayer from './VideoPlayer.vue'
import CommentPanel from '@/components/CommentPanel.vue'
import { useUserInfoStore } from '@/stores/userInfo'
import { ElMessage, ElMessageBox } from 'element-plus'
import { toggleLikeService, incrementMediaViewService, checkMediaLikeStatusService, updateMediaService, deleteMediaService } from '@/api/media'
import { toggleLikeSubmitService, incrementSubmitViewService, checkSubmitLikeStatusService, updateSubmitService, deleteSubmitService } from '@/api/submit'
import * as favoriteApi from '@/api/favoriteApi'
import { spendPointsService, recordDownloadService, recordExpAction } from '@/api/user'
import { useGlobalCoinToast } from '@/composables/useCoinToast'

const props = defineProps({
  mediaItems: { type: Array, validator: items => items.every(item => item.url) },
  show: Boolean,
  video: Object
})

const emit = defineEmits(['close', 'deleted', 'updated', 'like-updated'])
const videoPlayerRef = ref(null)
const userStore = useUserInfoStore()
const coinToast = useGlobalCoinToast()

const isVip = computed(() => {
  const vt = userStore.currentUser?.vipType
  return vt && vt > 0
})

const showDetails = ref(false)
const panelExpanded = ref(false)
const liked = ref(false)
const likeCount = ref(0)
const isFaved = ref(false)
const currentViewCount = ref(0)
const isOwnMedia = computed(() => props.video?.userId != null && props.video?.userId === userStore.currentUser?.id)

const isAI = computed(() => {
  const src = props.video?._src
  if (src === 'media') return true
  if (src === 'submit') return false
  return (props.video?.category || '').includes('（AI）')
})
const mediaSource = computed(() => isAI.value ? 'user_media' : 'submit_media')
const likeService = computed(() => isAI.value ? toggleLikeService : toggleLikeSubmitService)
const viewService = computed(() => isAI.value ? incrementMediaViewService : incrementSubmitViewService)
const likeStatusService = computed(() => isAI.value ? checkMediaLikeStatusService : checkSubmitLikeStatusService)
const updateService = computed(() => isAI.value ? updateMediaService : updateSubmitService)
const deleteService = computed(() => isAI.value ? deleteMediaService : deleteSubmitService)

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
        recordExpAction('watch_video', '观看视频').then(res => {
          if (res?.code === 0 && res.data?.coinAdded) coinToast.show(res.data.coinAdded, '观看视频 +' + res.data.coinAdded + '⚡️')
        }).catch(() => {})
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
        recordExpAction('watch_video', '观看视频').then(res => {
          if (res?.code === 0 && res.data?.coinAdded) coinToast.show(res.data.coinAdded, '观看视频 +' + res.data.coinAdded + '⚡️')
        }).catch(() => {})
      } catch (e) { /* ignore */ }
    }
  }
})

function close() {
  if (videoPlayerRef.value) videoPlayerRef.value.pause()
  emit('close')
}

const toggleLike = async () => {
  if (isOwnMedia.value) { ElMessage.warning('不能给自己的作品点赞'); return }
  const v = props.video
  if (!v?.id) return
  try {
    const res = await likeService.value(v.id, userStore.currentUser.id)
    if (res?.code === 0) {
      liked.value = !liked.value
      likeCount.value = liked.value ? likeCount.value + 1 : Math.max(0, likeCount.value - 1)
      if (v.likeCount != null) v.likeCount = likeCount.value
      if (v.liked != null) v.liked = liked.value
      emit('like-updated', { id: v.id, liked: liked.value, likeCount: likeCount.value })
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

// 追踪VIP下载
const trackVipDownload = () => {
  recordDownloadService('vip', props.video?.id, mediaSource.value, 'video', 'VIP免费下载视频').catch(() => {})
}

/** 非VIP用户电力下载 */
const handleCoinDownload = async () => {
  const cost = 100
  const balance = userStore.currentUser?.coinBalance || 0

  try {
    await ElMessageBox.confirm(
      `下载此视频需要消耗 ${cost}⚡️ 电力。\n当前电力余额：${balance}⚡️\n确定要继续吗？`,
      '电力下载确认',
      { confirmButtonText: '确认下载', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }

  try {
    const res = await spendPointsService(cost, 'download', props.video?.id,
      '下载视频', { mediaId: props.video?.id, mediaSource: mediaSource.value, mediaType: 'video',
        ownerId: props.video?.userId, mediaTitle: props.video?.title || props.video?.filename })
    if (res.code === 0) {
      if (userStore.currentUser) userStore.currentUser.coinBalance = (balance - cost)
      ElMessage.success(`下载成功，消耗 ${cost}⚡️，剩余 ${balance - cost}⚡️`)
      const a = document.createElement('a')
      a.href = props.video.filePath
      a.download = ''
      a.click()
    } else {
      ElMessage.error(res.msg || '电力不足，下载失败')
    }
  } catch (e) {
    ElMessage.error(e?.message || '下载失败')
  }
}

const showEditForm = () => {
  filename.value = props.video?.title || props.video?.filename || ''
  description.value = props.video?.description || ''
  isPublic.value = props.video?.isPublic !== false
  isEditVisible.value = true
}

const hideEditForm = () => { isEditVisible.value = false }

const hasEditChanges = () => {
  return filename.value !== (props.video?.title || props.video?.filename || '') ||
    description.value !== (props.video?.description || '') ||
    isPublic.value !== (props.video?.isPublic !== false)
}

const handleCloseEdit = () => {
  if (hasEditChanges()) {
    ElMessageBox.confirm('内容已修改，关闭将丢失所有更改，确定要关闭吗？', '确认关闭', {
      confirmButtonText: '确定关闭',
      cancelButtonText: '继续编辑',
      type: 'warning'
    }).then(() => {
      hideEditForm()
    }).catch(() => {})
  } else {
    hideEditForm()
  }
}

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
      emit('updated', { id: v.id, title: v.title || v.filename, filename: v.filename, description: v.description, isPublic: v.isPublic })
      emit('close')
    } else {
      ElMessage.error('更新失败')
    }
  } catch (e) { ElMessage.error('更新失败') }
}

/** 删除视频 */
const deleteVideo = async () => {
  try {
    await ElMessageBox.confirm('确定要删除这个视频吗？删除后不可恢复。', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch { return }

  try {
    const deletedId = props.video.id
    const res = await deleteService.value(deletedId, props.video.userId)
    if (res.code === 0) {
      ElMessage.success('删除成功')
      hideEditForm()
      emit('deleted', deletedId)
      emit('close')
    } else {
      ElMessage.error(res.msg || '删除失败')
    }
  } catch (e) { ElMessage.error('删除失败') }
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
.video-modal-close { position: absolute; top: 10px; right: 0; background: none; border: none; color: rgb(37, 238, 171); font-size: 50px; cursor: pointer; z-index: 10000; opacity: 0.8; transition: opacity 0.3s; }
.video-modal-close:hover { opacity: 1; color: rgb(226, 66, 173); }

/* ===== 右上角工具栏 ===== */
.toolbar { position: fixed; top: 20px; right: 60px; display: flex; gap: 10px; z-index: 10001; }
.toolbar-btn { display: flex; align-items: center; gap: 4px; background: rgba(0,0,0,0.5); border: 1px solid rgba(255,255,255,0.25); border-radius: 8px; padding: 8px 12px; cursor: pointer; text-decoration: none; transition: all 0.3s ease; color: #fff; backdrop-filter: blur(4px); }
.toolbar-btn:hover { background: rgba(255,255,255,0.2); transform: scale(1.1); }
.toolbar-btn:disabled, .disabled-btn { opacity: 0.35; cursor: not-allowed; }
.toolbar-btn:disabled:hover, .disabled-btn:hover { transform: none; background: rgba(0,0,0,0.5); }
.toolbar-icon { font-size: 20px; line-height: 1; }
.toolbar-icon.liked { color: #ff4757; animation: heartBeat 0.3s ease; }
.toolbar-icon.faved { filter: drop-shadow(0 0 4px gold); }

@keyframes heartBeat {
  0% { transform: scale(1); }
  50% { transform: scale(1.3); }
  100% { transform: scale(1); }
}

.like-count { font-size: 14px; font-weight: bold; color: #ffe4e4; min-width: 18px; text-align: center; }

/* ===== 左侧折叠信息面板（全高，含评论区） ===== */
.side-panel {
  position: fixed; left: 0; top: 3%; bottom: 3%;
  display: flex; z-index: 10001;
  transition: transform 0.35s cubic-bezier(0.4, 0, 0.2, 1);
}
.side-panel:not(.is-expanded) { transform: translateX(calc(-100% + 28px)); }

.panel-tab {
  display: flex; align-items: center; justify-content: center;
  width: 28px; min-height: 80px;
  background: rgba(45, 200, 180, 0.7);
  border: 2px solid rgba(66, 233, 224, 0.6); border-left: none;
  border-radius: 8px 0 0 8px; cursor: pointer; flex-shrink: 0;
  transition: background 0.3s;
}
.panel-tab:hover { background: rgba(66, 233, 224, 0.8); }
.panel-arrow { color: #42e9e0; font-size: 16px; user-select: none; }

.panel-body {
  display: flex; flex-direction: column;
  background: rgba(0, 0, 0, 0.85);
  border: 1px solid rgba(255, 255, 255, 0.15); border-left: none;
  border-radius: 0 12px 12px 0;
  width: 340px; height: 100%;
  overflow: hidden; backdrop-filter: blur(8px);
}

.panel-info {
  flex-shrink: 0;
  padding: 16px 20px 8px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.panel-info .title { color: #c01f50; font-size: 15px; font-weight: bold; margin: 0 0 4px 0; font-family: 'Courier New', Courier, monospace; }
.title-text { font-size: 15px; margin: 0 0 6px 0; color: #42e9e0; font-family: 'Courier New', Courier, monospace; }
.panel-info .artist { color: #c01f50; margin: 0 0 4px 0; font-size: 13px; }
.artist-name { color: #d62d81; font-size: 13px; font-weight: bold; margin-left: 4px; cursor: pointer; }
.artist-name:hover { text-decoration: underline; }
.panel-info .description { color: #d42020; margin: 0 0 6px 0; font-size: 13px; line-height: 1.4; }
.description-text { color: #b3d617; }

.detail-toggle-button { background: rgba(255,255,255,0.15); color: rgb(67,195,218); border: 1px solid rgba(255,255,255,0.3); padding: 3px 10px; border-radius: 8px; cursor: pointer; font-size: 12px; transition: all 0.3s ease; }
.detail-toggle-button:hover { background: rgba(67,195,218,0.3); }

.detail-content { margin-top: 6px; padding: 8px; background: rgba(255,255,255,0.08); border-radius: 6px; border-left: 3px solid #007bff; animation: fadeIn 0.3s ease; }
.detail-content p { margin: 3px 0; font-size: 12px; color: #ccc; }

.panel-comments { flex: 1; overflow: hidden; display: flex; flex-direction: column; min-height: 0; }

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
.form-delete { flex: 1; padding: 12px; background: #ff6b6b; color: white; border: none; border-radius: 8px; font-size: 12px; font-weight: 600; cursor: pointer; transition: all 0.3s; }
.form-delete:hover { background: #e05757; transform: translateY(-2px); }

/* 下载按钮标识 */
.download-badge { font-size: 9px; padding: 1px 4px; border-radius: 6px; margin-left: 4px; vertical-align: super; }
.vip-badge-free { background: #52c41a; color: white; }
.coin-badge { background: #fa8c16; color: white; }
.coin-download:hover { background: rgba(250, 140, 22, 0.15); }
</style>
