<template>
  <div class="upload-page-overlay">
    <div class="upload-page">
      <div class="upload-header">
        <h2>上传媒体作品</h2>
        <button class="close-btn" @click="handleClose">✕</button>
      </div>

      <!-- Status Bar -->
      <div class="status-bar">
        <div class="daily-info">
          📊 今日已上传 <b>{{ dailyUsed }}</b> 张
          <span v-if="dailyLimit > 0">，剩余可上传 <b>{{ dailyRemaining }}</b> 张</span>
          <span v-if="dailyLimit < 0">（无限上传）</span>
          <span v-if="vipLabel" class="vip-tag">{{ vipLabel }}</span>
        </div>
        <div class="video-upload-info" v-if="!canUploadVideo">
          <span v-if="userLevel < 4 && !isVip">🎬 上传视频需达到 <b>Lv.4</b>（当前 Lv.{{ userLevel }}）或成为VIP</span>
          <span v-else-if="canUploadVideo" class="video-allowed">🎬 可以上传视频</span>
        </div>
        <button class="guidelines-btn" @click="showGuidelines = true">📋 上传须知</button>
      </div>

      <!-- Drop Zone -->
      <div class="drop-zone" :class="{ 'drag-over': isDragOver }"
        @dragover.prevent="isDragOver = true" @dragleave.prevent="isDragOver = false"
        @drop.prevent="handleDrop" @click="triggerFileInput">
        <input ref="fileInput" type="file" accept="image/*,video/*" multiple
               style="display:none" @change="handleFileSelect" />
        <div class="drop-content">
          <span class="drop-icon">📁</span>
          <p>拖拽文件到此处，或点击选择</p>
          <p class="drop-hint">图片支持jpg、jpeg、png等格式批量上传（单张≤30MB，一次最多10张），视频只能单独上传，支持mp4、avi、mov等格式（≤500MB）</p>
        </div>
      </div>

      <!-- File Cards -->
      <div v-if="files.length > 0" class="files-section">
        <div v-for="f in files" :key="f.id" class="file-card"
          :class="{ 'card-success': f.status === 'success', 'card-uploading': f.status === 'uploading', 'card-failed': f.status === 'failed' }">
          <div class="card-preview">
            <img v-if="f.previewUrl" :src="f.previewUrl" class="card-thumb" />
            <div v-else-if="f.isVideo" class="card-thumb-placeholder">🎬</div>
            <div v-else class="card-thumb-placeholder">⏯️</div>
            <button v-if="f.isVideo && f.status !== 'uploading' && !f.previewUrl" class="cover-upload-btn" @click.stop="handleCoverUpload(f)" title="上传视频封面">
              📷 上传封面
            </button>
            <button v-if="f.isVideo && f.status !== 'uploading' && f.previewUrl" class="cover-change-btn" @click.stop="handleCoverUpload(f)" title="更换封面">
              📷 更换封面
            </button>
            <div v-if="f.status === 'uploading'" class="card-progress">
              <div class="progress-bar"><div class="progress-fill" :style="{ width: f.progress + '%' }"></div></div>
              <div class="progress-detail">
                <span>{{ f.progress }}%</span>
                <span v-if="f.eta > 0" class="eta"> 约{{ formatEta(f.eta) }}</span>
              </div>
            </div>
            <div v-if="f.status === 'success'" class="card-badge success">✅ 已就绪</div>
            <div v-if="f.status === 'failed'" class="card-badge failed">❌ {{ f.error }}</div>
            <div v-if="f.status === 'cancelled'" class="card-badge cancelled">✕ 已取消</div>
          </div>
          <div class="card-edit">
            <div class="edit-field">
              <label>标题</label>
              <input v-model="f.editName" :placeholder="f.name" maxlength="100" />
            </div>
            <div class="edit-field">
              <label>描述</label>
              <textarea v-model="f.editDesc" placeholder="添加描述..." rows="2" maxlength="500"></textarea>
            </div>
            <div class="edit-row">
              <div class="edit-field">
                <label>分类</label>
                <select v-model="f.editCategory">
                  <option v-for="c in categoryOptions" :key="c.value" :value="c.label">{{ c.label }}</option>
                </select>
              </div>
            </div>
            <div class="card-actions">
              <template v-if="f.status === 'uploading'">
                <button class="btn-cancel" @click="cancelFile(f.id)">取消上传</button>
              </template>
              <template v-if="f.status === 'failed' || f.status === 'cancelled'">
                <button class="btn-retry" @click="retryFile(f.id)">重试</button>
              </template>
              <button class="btn-delete" @click="removeFile(f.id)">{{ f.status === 'uploading' ? '取消' : '删除' }}</button>
            </div>
          </div>
          <!-- AI生成信息 → 右侧并行展示 -->
          <div v-if="!f.isVideo" class="card-gen-side" :class="{ 'has-info': f.hasGenerationInfo }">
            <template v-if="f.hasGenerationInfo">
              <button class="gen-side-toggle" @click="f.showGenInfo = !f.showGenInfo">
                {{ f.showGenInfo ? '收起 ▲' : '查看生成信息 ▼' }}
              </button>
              <div v-if="f.showGenInfo" class="gen-side-detail">
                <div class="gen-side-field">
                  <div class="gen-side-label">正面提示词 <button class="gen-side-copy" @click="copyGenText(f.generationResources, 'positivePrompt', '正面提示词')">复制</button></div>
                  <textarea v-model="f.editPositivePrompt" class="gen-side-textarea" rows="2"></textarea>
                </div>
                <div class="gen-side-field">
                  <div class="gen-side-label">负面提示词 <button class="gen-side-copy" @click="copyGenText(f.generationResources, 'negativePrompt', '负面提示词')">复制</button></div>
                  <textarea v-model="f.editNegativePrompt" class="gen-side-textarea" rows="2"></textarea>
                </div>
                <div class="gen-side-params">
                  <span class="gen-side-params-label">参数</span>
                  <span class="gen-side-params-text" v-html="formatGenParamsSummary(f.generationResources)"></span>
                </div>
                <button class="gen-side-copy-all" @click="copyAllGenText(f.generationResources)">一键复制全部</button>
              </div>
            </template>
            <div v-else class="gen-side-empty">无生成资源信息</div>
          </div>
        </div>
      </div>

      <!-- Bottom Bar -->
      <div v-if="files.length > 0" class="bottom-bar">
      <p class="warning-tag">*同一批次的作品需统一为AI或非AI生成，请勿混合上传*</p>
        <div class="bottom-options">
          <label class="checkbox-label" @click="globalIsAI = !globalIsAI">
            <span title="全选按钮" class="checkbox-box" :class="{ checked: globalIsAI }">{{ globalIsAI ? '☑' : '☐' }}</span> 是否AI生成作品
          </label>
          <span v-if="globalIsAI" class="ai-badge">本批次将标记为AI作品</span>
          <span v-else class="non-ai-badge">本批次将标记为网络资源，AI作品请勾选左侧</span>
          <label class="checkbox-label" @click="globalIsPublic = !globalIsPublic">
            <span title="全选按钮" class="checkbox-box" :class="{ checked: globalIsPublic }">{{ globalIsPublic ? '☑' : '☐' }}</span> 是否公开展示作品
          </label>
        </div>
        <div class="bottom-right">
          <span class="file-count">{{ files.length }} 个文件，{{ successCount }} 个已就绪</span>
          <button class="btn-submit" :disabled="successCount === 0 || submitting || uploadingCount > 0" @click="submitAll">
            {{ submitting ? '提交中...' : uploadingCount > 0 ? '等待上传完成...' : '提交发布 (' + successCount + ')' }}
          </button>
        </div>
      </div>

      <div v-if="submitResult" class="submit-result" :class="{ 'result-ok': submitResult.ok, 'result-err': !submitResult.ok }">
        {{ submitResult.msg }}
      </div>

      <!-- 上传须知弹窗 -->
      <div v-if="showGuidelines" class="guidelines-overlay" @click.self="showGuidelines = false">
        <div class="guidelines-modal">
          <div class="guidelines-header">
            <h2>📋 上传须知</h2>
            <button class="gclose-btn" @click="showGuidelines = false">✕</button>
          </div>
          <div class="guidelines-body">
            <div class="guide-section">
              <h3>📌 内容规范</h3>
              <ul>
                <li>上传内容必须为原创或已获得合法授权的作品，<b>严禁侵犯他人版权</b></li>
                <li>禁止上传暴力、色情、政治敏感、赌博、诈骗等违法违规内容</li>
                <li>禁止上传包含恶意代码、病毒或钓鱼链接的文件</li>
                <li>不得冒充他人身份或盗用他人作品</li>
              </ul>
            </div>
            <div class="guide-section">
              <h3>🖼️ 图片要求</h3>
              <ul>
                <li>格式支持：JPG、JPEG、PNG、GIF、WebP、BMP、SVG</li>
                <li>单张图片最大 <b>30MB</b></li>
                <li>建议分辨率不低于 1920×1080（Full HD）</li>
                <li>请勿上传模糊、严重压缩或带水印的低质量图片</li>
                <li>一次最多上传 <b>10张</b> 图片</li>
              </ul>
            </div>
            <div class="guide-section">
              <h3>🎬 视频要求</h3>
              <ul>
                <li>格式支持：MP4、AVI、MOV、MKV、FLV、WMV、WebM</li>
                <li>单个视频最大 <b>500MB</b></li>
                <li>建议分辨率不低于 1080P，帧率 ≥24fps</li>
                <li>视频时长建议 10秒～30分钟，过长视频建议分段上传</li>
                <li>视频<b>只能单独上传</b>，不能与图片一起批量上传</li>
                <li>需 <b>Lv.4</b> 或成为 VIP 才能上传视频</li>
              </ul>
            </div>
            <div class="guide-section">
              <h3>⚖️ 审核与奖励</h3>
              <ul>
                <li>所有上传作品将进入<b>人工审核</b>，审核通过后才会公开展示</li>
                <li>超过 <b>48小时</b> 未审核的作品将自动通过</li>
                <li>审核通过后每个作品获得 <b>+5经验 +5电力</b>（每日上限10次）</li>
                <li>审核未通过的作品状态会变为「已拒绝」，不会获得奖励</li>
                <li>严禁刷上传次数获取电力，违规者将封禁账号</li>
              </ul>
            </div>
            <div class="guide-section">
              <h3>🤖 AI生成作品规范</h3>
              <ul>
                <li><b>质量要求：</b>AI生成作品需具备基本视觉质量，不得上传纯噪点、未完成的半成品或明显低质量的AI图片。建议分辨率不低于 1920×1080，避免出现明显的手指畸形、文字扭曲等常见AI生成缺陷</li>
                <li><b>隐私要求：</b>禁止上传AI生成的他人肖像（包括但不限于公众人物、普通用户的AI换脸/换装图片），未经本人同意不得使用AI生成或处理他人形象。AI生成的人物若涉及真实人物特征，需获得授权</li>
                <li><b>版权要求：</b>使用AI工具生成的作品，您需确认所使用的AI模型服务条款允许将生成内容用于公开发布。若使用了特定艺术家的风格或作品作为输入，需确保不侵犯原作者的权益。平台建议在上传时标记为"AI生成作品"</li>
                <li><b>法律合规：</b>禁止利用AI生成任何违法违规内容，包括但不限于：色情/软色情内容、暴力恐怖内容、政治敏感内容、虚假信息（如伪造的新闻图片、虚假人物肖像）、歧视性内容。违者将按违规处理条款严肃处理，情节严重者将移交相关执法部门</li>
                <li><b>标识要求：</b>根据相关法规要求，AI生成或合成的内容应当以显著方式标识。上传AI作品时请勾选"是否AI生成作品"，平台将自动添加AI标识</li>
                <li><b>批次统一：</b>同一批次上传的所有作品必须统一标记为AI作品或非AI作品，<b>无法混合上传</b>。如需同时上传AI和非AI作品，请分批操作</li>
                <li><b>智能识别：</b>平台会自动解析AI生成图片中的提示词等生成信息。若图片包含AI生成信息但未勾选"是否AI生成作品"，系统将提示警告，且作品可能在审核时被直接拒绝</li>
              </ul>
            </div>
            <div class="guide-section warning">
              <h3>⚠️ 违规处理</h3>
              <ul>
                <li>首次违规：作品下架 + 警告通知</li>
                <li>二次违规：禁言 24小时 + 清空收益</li>
                <li>严重或多次违规：永久封禁账号</li>
              </ul>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 封面裁剪弹窗 -->
    <CoverCropper :visible="showCoverCropper" :file="pendingCoverFile"
      @confirm="handleCoverCropConfirm" @cancel="showCoverCropper = false; pendingCoverFile = null; pendingCoverEntry = null" />
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserInfoStore } from '@/stores/userInfo'
import { batchMediaService } from '@/api/media'
import { batchSubmitService } from '@/api/submit'
import { compressImage } from '@/utils/compressImage'
import { useGlobalCoinToast } from '@/composables/useCoinToast'
import CoverCropper from '@/components/CoverCropper.vue'
import { useImageThumbnail } from '@/composables/useImageThumbnail'
import { extractGenerationParams } from '@/utils/pngMetadata'

const emit = defineEmits(['close', 'upload-success'])
const userInfoStore = useUserInfoStore()
const userId = ref(userInfoStore.currentUser?.id || null)

const fileInput = ref(null)
const isDragOver = ref(false)
const submitting = ref(false)
const submitResult = ref(null)
const showGuidelines = ref(false)
const coinToast = useGlobalCoinToast()
const showCoverCropper = ref(false)
const { generateThumbnail } = useImageThumbnail()
const pendingCoverFile = ref(null)
const pendingCoverEntry = ref(null)

// Category options
const categoryOptions = [
  { value: 'life', label: '生活随拍' }, { value: 'work', label: '工作相关' },
  { value: 'pet', label: '萌宠' }, { value: 'scenery', label: '自然风景' },
  { value: 'portrait', label: '人像摄影' }, { value: 'art', label: '艺术画' },
  { value: 'anime', label: '二次元' }, { value: 'game', label: '游戏相关' }, 
  { value: 'food', label: '美食' }, { value: 'travel', label: '旅行' },
  { value: 'sport', label: '运动' }, { value: 'tech', label: '科技' },
  { value: 'music', label: '音乐' }, { value: 'other', label: '其他' }
]

// Global options
const globalIsAI = ref(false)
const globalIsPublic = ref(true)

// Daily limit
const dailyUsed = ref(0)
const dailyLimit = computed(() => {
  const vt = userInfoStore.currentUser?.vipType || 0
  if (vt === 4) return -1 // lifetime unlimited
  return [20, 50, 100, 200][vt] || 20
})
const dailyRemaining = computed(() => dailyLimit.value < 0 ? -1 : Math.max(0, dailyLimit.value - dailyUsed.value))
const vipLabel = computed(() => {
  const vt = userInfoStore.currentUser?.vipType || 0
  return ['', '月度VIP', '季度VIP', '年度VIP', '终身VIP'][vt] || ''
})
const userLevel = computed(() => userInfoStore.currentUser?.level || 1)
const isVip = computed(() => (userInfoStore.currentUser?.vipType || 0) > 0)
const canUploadVideo = computed(() => isVip.value || userLevel.value >= 4)

const files = reactive([])
const successCount = computed(() => files.filter(f => f.status === 'success').length)
const uploadingCount = computed(() => files.filter(f => f.status === 'uploading').length)

let idCounter = 0

// 关闭窗口前检查是否有未完成的上传内容
const handleClose = () => {
  const hasActive = files.some(f => f.status === 'uploading' || f.status === 'pending')
  if (hasActive) {
    ElMessageBox.confirm('您有正在进行中的上传任务，关闭窗口将丢失所有未完成的内容，确定要关闭吗？', '确认关闭', {
      confirmButtonText: '确定关闭',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      emit('close')
    }).catch(() => {})
  } else {
    emit('close')
  }
}

const fetchDailyInfo = async () => {
  try {
    const tk = localStorage.getItem('accessToken') || ''
    const r = await fetch('/api/oss/upload/daily-info', { headers: { 'Authorization': 'Bearer ' + tk } })
    const d = await r.json()
    if (d.code === 0) dailyUsed.value = d.data.todayUsed || 0
  } catch (_) {}
}

onMounted(() => { fetchDailyInfo() })

// 监听 globalIsAI 开关，检测已有文件是否包含AI生成信息但未勾选
watch(globalIsAI, (newVal) => {
  if (!newVal) {
    const aiFiles = files.filter(f => f.hasGenerationInfo)
    if (aiFiles.length > 0) {
      ElMessage.warning(`检测到 ${aiFiles.length} 个文件包含AI生成信息但未勾选"是否AI生成作品"，审核时可能被拒绝，请勾选左侧复选框`)
    }
  }
})

const triggerFileInput = () => fileInput.value?.click()
const handleDrop = (e) => { isDragOver.value = false; addFiles(Array.from(e.dataTransfer.files)) }
const handleFileSelect = (e) => { addFiles(Array.from(e.target.files)); e.target.value = '' }

const addFiles = (fileList) => {
  //判断上传的是不是图片或视频，如果不是，提示用户
  if (fileList.length === 0) return
  if (dailyRemaining.value === 0) { ElMessage.error('今日上传次数已达上限'); return }
  if (files.length + fileList.length > 10) { ElMessage.error('一次最多上传10张图片'); return }
  if (fileList.some(f => !f.type.startsWith('image/') && !f.type.startsWith('video/'))) { ElMessage.error('只能上传图片或视频'); return }
  const images = fileList.filter(f => f.type.startsWith('image/'))
  const videos = fileList.filter(f => f.type.startsWith('video/'))
  for (const f of images) { if (f.size > 30 * 1024 * 1024) { ElMessage.error(`图片 ${f.name} 超过30MB`); return } }
  for (const f of videos) { if (f.size > 500 * 1024 * 1024) { ElMessage.error(`视频 ${f.name} 超过500MB`); return } }
  if (videos.length > 1 || (videos.length > 0 && images.length > 0)) { ElMessage.error('视频只能单独上传'); return }
  const all = [...images, ...videos]
  if (all.length + files.length > 10) { ElMessage.error('一次最多上传10张图片'); return }
  for (const file of all) startUpload(file)
}

const uploadCoverForVideo = async (entry) => {
  return new Promise((resolve) => {
    const input = document.createElement('input')
    input.type = 'file'
    input.accept = 'image/*'
    input.onchange = async (e) => {
      const f = e.target.files?.[0]
      if (!f) { resolve(null); return }
      if (f.size > 5 * 1024 * 1024) { ElMessage.error('封面图片不能超过5MB'); resolve(null); return }
      pendingCoverFile.value = f
      pendingCoverEntry.value = entry
      // 保存 resolve 以便裁剪完成后使用
      pendingCoverEntry.value._resolveCover = resolve
      showCoverCropper.value = true
    }
    input.click()
  })
}

const handleCoverCropConfirm = async (croppedFile) => {
  showCoverCropper.value = false
  const entry = pendingCoverEntry.value
  const resolve = entry?._resolveCover
  pendingCoverFile.value = null
  pendingCoverEntry.value = null

  if (!croppedFile || !resolve) { resolve?.(null); return }
  try {
    const result = await uploadToOss(croppedFile, new AbortController(), () => {})
    if (entry) {
      entry.previewUrl = result.fileUrl
      entry.thumbnailUrl = result.fileUrl
    }
    resolve(result.fileUrl)
  } catch (_) {
    ElMessage.error('封面上传失败')
    resolve(null)
  }
}

const startUpload = async (file) => {
  if (dailyRemaining.value === 0) { ElMessage.error('今日上传次数已达上限'); return }
  if (file.type.startsWith('video/') && !canUploadVideo.value) { ElMessage.error(`上传视频需达到Lv.4（当前Lv.${userLevel.value}）或成为VIP`); return }
  const id = 'uf_' + (++idCounter) + '_' + Date.now()
  const startTs = Date.now()
  const totalSize = file.size
  let lastBytes = 0, lastTs = startTs

  const isVideo = file.type.startsWith('video/')
  const entry = reactive({
    id, name: file.name, size: file.size, progress: 0, eta: 0,
    status: 'uploading', fileUrl: null, error: null,
    previewUrl: null, fileObj: file, controller: null,
    editName: '', editDesc: '', editCategory: '生活随拍',
    thumbnailUrl: null, isVideo,
    width: null, height: null,
    generationResources: null, hasGenerationInfo: false,
    showGenInfo: false, editPositivePrompt: '', editNegativePrompt: ''
  })
  if (file.type.startsWith('image/')) {
    entry.previewUrl = URL.createObjectURL(file)
    extractImageDimensions(file).then(dims => {
      if (dims) { entry.width = dims.width; entry.height = dims.height }
    }).catch(() => {})
    // 提取AI生成资源信息（PNG tEXt chunks）
    extractGenerationParams(file).then(params => {
      if (params) {
        entry.generationResources = JSON.stringify(params)
        entry.hasGenerationInfo = true
        entry.editPositivePrompt = params.positivePrompt || ''
        entry.editNegativePrompt = params.negativePrompt || ''
        if (!globalIsAI.value) {
          ElMessage.warning(`"${file.name}" 包含AI生成信息但未勾选"是否AI生成作品"，请勾选复选框避免审核被拒`)
        }
      }
    }).catch(() => {})
  }
  files.push(entry)

  try {
    const controller = new AbortController()
    entry.controller = controller

    const onProgress = (pct) => {
      const now = Date.now()
      if (pct > 0 && pct < 100) {
        const bytesDone = totalSize * pct / 100
        const speed = (bytesDone - lastBytes) / Math.max((now - lastTs) / 1000, 0.1)
        lastBytes = bytesDone; lastTs = now
        entry.eta = speed > 0 ? (totalSize - bytesDone) / speed : 0
      }
      entry.progress = Math.min(pct, 99)
    }

    // Maybe compress large images
    let uploadFile = file
    if (file.type.startsWith('image/') && file.size > 5 * 1024 * 1024) {
      try { uploadFile = await compressImage(file, { quality: 0.8 }) } catch (_) {}
    }

    const result = await uploadToOss(uploadFile, controller, onProgress)
    entry.status = 'success'; entry.progress = 100; entry.eta = 0
    entry.fileUrl = result.fileUrl; entry.editName = file.name.replace(/\.[^/.]+$/, '')
  } catch (e) {
    entry.status = e.name === 'CanceledError' || e.message === 'cancelled' ? 'cancelled' : 'failed'
    if (entry.status === 'failed') entry.error = e.message || '上传失败'
  }
}

const uploadToOss = async (file, controller, onProgress) => {
  const tk = localStorage.getItem('accessToken') || ''
  // Get PUT presigned URL
  const sigRes = await fetch('/api/oss/upload/signature', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + tk },
    body: JSON.stringify({ fileName: file.name, fileSize: file.size, folder: 'media', contentType: file.type || 'application/octet-stream' })
  })
  const sigData = await sigRes.json()
  if (sigData.code !== 0) throw new Error(sigData.msg || '获取签名失败')

  const host = sigData.data.host
  const { objectName, signedUrl } = sigData.data

  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest()
    xhr.open('PUT', signedUrl)
    xhr.setRequestHeader('Content-Type', file.type || 'application/octet-stream')
    xhr.upload.onprogress = (e) => { if (e.lengthComputable) onProgress(Math.round(e.loaded * 100 / e.total)) }
    xhr.onload = () => {
      if (xhr.status === 200 || xhr.status === 204) resolve({ fileUrl: host + '/' + objectName, fileSize: file.size, objectName, fileName: file.name })
      else reject(new Error('OSS error ' + xhr.status))
    }
    xhr.onerror = () => {
      // CORS fallback: try backend proxy
      uploadViaBackend(file, controller, onProgress).then(resolve).catch(reject)
    }
    xhr.onabort = () => reject(new DOMException('cancelled', 'CanceledError'))
    controller.signal.addEventListener('abort', () => xhr.abort())
    xhr.send(file)
  })
}

const uploadViaBackend = (file, controller, onProgress) => new Promise((resolve, reject) => {
  const fd = new FormData(); fd.append('file', file); fd.append('folder', 'media')
  const xhr = new XMLHttpRequest(); xhr.open('POST', '/api/oss/upload/direct')
  const tk = localStorage.getItem('accessToken') || ''
  if (tk) xhr.setRequestHeader('Authorization', 'Bearer ' + tk)
  xhr.upload.onprogress = (e) => { if (e.lengthComputable) onProgress(Math.round(e.loaded * 100 / e.total)) }
  xhr.onload = () => { try { const r = JSON.parse(xhr.responseText); r.code === 0 ? resolve(r.data) : reject(new Error(r.msg)) } catch (_) { reject(new Error('Parse error')) } }
  xhr.onerror = () => reject(new Error('Network error'))
  xhr.onabort = () => reject(new DOMException('cancelled', 'CanceledError'))
  controller.signal.addEventListener('abort', () => xhr.abort())
  xhr.send(fd)
})

const handleCoverUpload = async (entry) => {
  const url = await uploadCoverForVideo(entry)
  if (url) {
    entry.previewUrl = url
    entry.thumbnailUrl = url
  }
}

const cancelFile = (fid) => { const e = files.find(f => f.id === fid); if (e?.controller) e.controller.abort() }
const retryFile = (fid) => { const i = files.findIndex(f => f.id === fid); if (i === -1 || !files[i].fileObj) return; const f = files[i]; files.splice(i, 1); startUpload(f.fileObj) }
const removeFile = (fid) => { const i = files.findIndex(f => f.id === fid); if (i === -1) return; const f = files[i]; if (f.controller) f.controller.abort(); if (f.previewUrl) URL.revokeObjectURL(f.previewUrl); files.splice(i, 1) }

const guessMimeType = (file) => {
  if (!file) return 'application/octet-stream'
  if (file.type && file.type !== '') return file.type
  const ext = (file.name || '').split('.').pop()?.toLowerCase()
  const map = { jpg:'image/jpeg', jpeg:'image/jpeg', png:'image/png', gif:'image/gif', webp:'image/webp', bmp:'image/bmp', svg:'image/svg+xml', mp4:'video/mp4', avi:'video/x-msvideo', mov:'video/quicktime', mkv:'video/x-matroska', webm:'video/webm', flv:'video/x-flv', wmv:'video/x-ms-wmv', mp3:'audio/mpeg', wav:'audio/wav', pdf:'application/pdf' }
  return map[ext] || 'application/octet-stream'
}

function extractImageDimensions(file) {
  return new Promise((resolve) => {
    const img = new Image()
    const url = URL.createObjectURL(file)
    img.onload = () => {
      URL.revokeObjectURL(url)
      resolve({ width: img.naturalWidth, height: img.naturalHeight })
    }
    img.onerror = () => { URL.revokeObjectURL(url); resolve(null) }
    img.src = url
  })
}

// 生成信息辅助函数
function parseGenResources(raw) {
  if (!raw) return null
  try { return typeof raw === 'string' ? JSON.parse(raw) : raw } catch { return null }
}
function formatGenParamsSummary(raw) {
  const d = parseGenResources(raw)
  if (!d) return '无'
  const parts = []
  if (d.steps != null) parts.push(`Steps: ${d.steps}`)
  if (d.sampler) parts.push(`Sampler: ${d.sampler}`)
  if (d.seed != null) parts.push(`Seed: ${d.seed}`)
  if (d.model) parts.push(`Model: ${d.model}`)
  if (d.size) parts.push(`Size: ${d.size}`)
  if (d.cfgScale != null) parts.push(`CFG: ${d.cfgScale}`)
  return parts.join(' | ') || '（查看详情）'
}
function copyGenText(raw, field, label) {
  const d = parseGenResources(raw)
  if (!d || !d[field]) { ElMessage.warning('没有可复制的内容'); return }
  navigator.clipboard.writeText(String(d[field])).then(() => ElMessage.success(label + ' 已复制'))
    .catch(() => { const ta = document.createElement('textarea'); ta.value = d[field]; ta.style.cssText = 'position:fixed;left:-9999px'; document.body.appendChild(ta); ta.select(); document.execCommand('copy'); document.body.removeChild(ta); ElMessage.success(label + ' 已复制') })
}
function copyAllGenText(raw) {
  import('@/utils/pngMetadata').then(({ formatParamsAsText }) => {
    const d = parseGenResources(raw)
    if (!d) { ElMessage.warning('没有可复制的内容'); return }
    const text = formatParamsAsText(d)
    navigator.clipboard.writeText(text).then(() => ElMessage.success('全部生成信息已复制'))
      .catch(() => { const ta = document.createElement('textarea'); ta.value = text; ta.style.cssText = 'position:fixed;left:-9999px'; document.body.appendChild(ta); ta.select(); document.execCommand('copy'); document.body.removeChild(ta); ElMessage.success('全部生成信息已复制') })
  })
}

const formatEta = (s) => { if (s <= 0) return ''; if (s < 60) return Math.ceil(s) + '秒'; return Math.ceil(s / 60) + '分钟' }

const submitAll = async () => {
  const ready = files.filter(f => f.status === 'success')
  if (ready.length === 0) return
  submitting.value = true; submitResult.value = null

  try {
    // ★ 为图片自动生成并上传缩略图（直传 OSS，失败不影响主文件）
    for (const entry of ready) {
      if (!entry.isVideo && entry.fileObj?.type?.startsWith('image/') && !entry.thumbnailUrl) {
        try {
          const thumbFile = await generateThumbnail(entry.fileObj)
          const result = await uploadToOss(thumbFile, new AbortController(), () => {})
          if (result) entry.thumbnailUrl = result.fileUrl
        } catch (_) {
          // 缩略图生成或上传失败，不影响主文件
        }
      }
    }

    const items = ready.map(f => {
      let cat = f.editCategory || '生活随拍'
      if (globalIsAI.value && !cat.includes('(AI)')) cat = '(AI)' + cat
      const fObj = f.fileObj
      // 合并用户编辑后的生成资源信息
      let genRes = null
      if (f.generationResources) {
        try {
          const parsed = typeof f.generationResources === 'string' ? JSON.parse(f.generationResources) : f.generationResources
          if (f.editPositivePrompt !== undefined) parsed.positivePrompt = f.editPositivePrompt
          if (f.editNegativePrompt !== undefined) parsed.negativePrompt = f.editNegativePrompt
          genRes = JSON.stringify(parsed)
        } catch { genRes = f.generationResources }
      }
      return {
        fileUrl: f.fileUrl,
        fileName: f.editName || f.name,
        originalName: fObj?.name || f.name,
        mimeType: guessMimeType(fObj) || 'application/octet-stream',
        description: f.editDesc || '',
        category: cat,
        isPublic: globalIsPublic.value,
        mediaType: fObj?.type?.startsWith('video/') ? 'video' : 'image',
        fileSize: f.fileSize || f.size,
        width: f.width || null,
        height: f.height || null,
        wall: Math.random() > 0.5 ? 'left' : 'right',
        thumbnailPath: f.thumbnailUrl || null,
        generationResources: genRes
      }
    })

    // Route to correct endpoint based on isAI
    const apiFn = globalIsAI.value ? batchMediaService : batchSubmitService
    const res = await apiFn(items)

    if (res.code === 0) {
      const count = res.data?.length || items.length
      submitResult.value = { ok: true, msg: `成功发布 ${count} 个作品！` }
      coinToast.show(5, '上传成功，每个作品审核通过后，您将获得5⚡️')
      ready.forEach(f => { if (f.previewUrl) URL.revokeObjectURL(f.previewUrl) })
      files.splice(0, files.length, ...files.filter(f => f.status !== 'success'))
      emit('upload-success', res.data)
      dailyUsed.value += count
      setTimeout(() => { submitResult.value = null }, 3000)
    } else throw new Error(res.msg || '提交失败')
  } catch (e) {
    submitResult.value = { ok: false, msg: '提交失败: ' + (e.message || '请重试') }
  } finally { submitting.value = false }
}

onUnmounted(() => {
  files.forEach(f => { if (f.controller) f.controller.abort(); if (f.previewUrl) URL.revokeObjectURL(f.previewUrl) })
})
</script>

<style scoped>
.upload-page-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.6); display: flex; align-items: center; justify-content: center; z-index: 3000; }
.upload-page { width: 92vw; max-width: 1200px; height: 90vh; background: #fff; border-radius: 16px; display: flex; flex-direction: column; overflow: hidden; box-shadow: 0 20px 60px rgba(0,0,0,0.3); }
.upload-header { display: flex; justify-content: space-between; align-items: center; padding: 14px 24px; border-bottom: 1px solid #eee; background: linear-gradient(135deg, #fa94c3, #50b9b4); }
.upload-header h2 { margin: 0; color: white; font-size: 18px; }
.close-btn { background: none; border: none; font-size: 24px; color: white; cursor: pointer; }

.status-bar { padding: 8px 24px; background: #fff9fa; border-bottom: 1px solid #ffecef; font-size: 13px; color: #666; }
.vip-tag { background: #ff69b4; color: white; padding: 1px 8px; border-radius: 10px; font-size: 11px; margin-left: 6px; }
.video-upload-info { margin-top: 4px; font-size: 12px; color: #fa8c16; }
.video-upload-info b { color: #e83e8c; }
.video-allowed { color: #52c41a; }
.guidelines-btn {
  margin-top: 6px; padding: 3px 14px;
  background: #e6f7ff; color: #1890ff;
  border: 1px solid #91d5ff; border-radius: 14px;
  cursor: pointer; font-size: 12px;
  transition: all 0.2s;
}
.guidelines-btn:hover { background: #bae7ff; }

/* 上传须知弹窗 */
.guidelines-overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.5);
  display: flex; align-items: center; justify-content: center;
  z-index: 5000;
}
.guidelines-modal {
  background: white; border-radius: 16px; width: 90%; max-width: 700px;
  max-height: 85vh; overflow: hidden; box-shadow: 0 20px 60px rgba(0,0,0,0.3);
}
.guidelines-header {
  display: flex; justify-content: space-between; align-items: center;
  padding: 18px 24px; background: linear-gradient(135deg, #1890ff, #36cfc9);
  color: white;
}
.guidelines-header h2 { margin: 0; font-size: 18px; }
.gclose-btn { background: none; border: none; font-size: 22px; color: white; cursor: pointer; }
.guidelines-body {
  padding: 20px 24px; max-height: 65vh; overflow-y: auto;
}
.guide-section { margin-bottom: 16px; }
.guide-section h3 { font-size: 15px; color: #333; margin: 0 0 8px; }
.guide-section ul { margin: 0; padding-left: 20px; }
.guide-section li { font-size: 13px; color: #555; line-height: 1.8; }
.guide-section li b { color: #e83e8c; }
.guide-section.warning { background: #fff7e6; border: 1px solid #ffd591; border-radius: 8px; padding: 12px 16px; }
.guide-section.warning h3 { color: #fa8c16; }

.drop-zone { margin: 12px 20px; padding: 30px 20px; border: 3px dashed #ddd; border-radius: 12px; text-align: center; cursor: pointer; transition: all 0.3s; background: #fafafa; flex-shrink: 0; }
.drop-zone:hover, .drop-zone.drag-over { border-color: #ff69b4; background: #fff5f8; }
.drop-icon { font-size: 36px; }
.drop-content p { color: #888; margin: 6px 0 0; font-size: 16px; }
.drop-hint { font-weight: bold; font-size: 14px !important; color: rgba(204, 19, 133, 0.8) !important; }

.files-section { flex: 1; overflow-y: auto; padding: 0 20px 12px; display: flex; flex-wrap: wrap; gap: 12px; align-content: flex-start; }
.file-card { display: flex; gap: 12px; background: #fff; border: 1px solid #eee; border-radius: 10px; padding: 10px; width: calc(50% - 6px); min-width: 350px; transition: all 0.3s; }
.file-card.card-success { border-color: #c8e6c9; }
.file-card.card-uploading { border-color: #ffe0b2; }
.file-card.card-failed { border-color: #ffcdd2; background: #fff5f5; }

.card-preview { width: 140px; flex-shrink: 0; position: relative; }
.card-thumb { width: 100%; height: 100%; object-fit: cover; border-radius: 8px; }
.card-thumb-placeholder { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; background: #f0f0f0; border-radius: 8px; font-size: 32px; }
.card-progress { margin-top: 4px; }
.progress-bar { height: 5px; background: #e0e0e0; border-radius: 3px; overflow: hidden; }
.progress-fill { height: 100%; background: linear-gradient(90deg, #ff9800, #4caf50); transition: width 0.3s; }
.progress-detail { display: flex; justify-content: space-between; margin-top: 2px; font-size: 10px; color: #666; }
.eta { color: #ff9800; }
.card-badge { position: absolute; top: 4px; left: 4px; padding: 2px 6px; border-radius: 4px; font-size: 10px; }
.card-badge.success { background: #c8e6c9; color: #2e7d32; }
.card-badge.failed { background: #ffcdd2; color: #c62828; }
.card-badge.cancelled { background: #e0e0e0; color: #757575; }
.cover-upload-btn, .cover-change-btn {
  position: absolute; bottom: 4px; left: 4px; right: 4px;
  padding: 4px 0; border: none; border-radius: 6px;
  font-size: 11px; cursor: pointer; transition: all 0.2s;
  background: rgba(0,0,0,0.65); color: white;
}
.cover-upload-btn:hover, .cover-change-btn:hover { background: rgba(0,0,0,0.85); }
.cover-change-btn { background: rgba(76,175,80,0.7); }
.cover-change-btn:hover { background: rgba(76,175,80,0.9); }

.card-edit { flex: 1; display: flex; flex-direction: column; gap: 4px; min-width: 0; }
/* 右侧生成信息面板 */
.card-gen-side { width: 260px; flex-shrink: 0; border-left: 1px solid #eee; padding-left: 10px; margin-left: 4px; display: flex; flex-direction: column; gap: 4px; font-size: 11px; }
.card-gen-side.has-info { }
.gen-side-toggle { background: none; border: none; color: #ff69b4; cursor: pointer; font-size: 11px; padding: 2px 0; text-align: left; }
.gen-side-toggle:hover { color: #e83e8c; }
.gen-side-detail { display: flex; flex-direction: column; gap: 4px; max-height: 220px; overflow-y: auto; }
.gen-side-field { display: flex; flex-direction: column; gap: 2px; }
.gen-side-label { font-size: 9px; color: #999; display: flex; justify-content: space-between; align-items: center; }
.gen-side-textarea { padding: 2px 4px; border: 1px solid #e8e8e8; border-radius: 3px; font-size: 10px; resize: none; outline: none; font-family: monospace; line-height: 1.3; min-height: 32px; }
.gen-side-textarea:focus { border-color: #ff69b4; }
.gen-side-copy { font-size: 8px; padding: 0 4px; border-radius: 2px; border: 1px solid #e0e0e0; background: #f8f8f8; color: #999; cursor: pointer; }
.gen-side-copy:hover { background: #e8e8e8; color: #555; }
.gen-side-params { display: flex; gap: 4px; align-items: baseline; }
.gen-side-params-label { font-size: 9px; color: #999; white-space: nowrap; }
.gen-side-params-text { font-size: 10px; color: #888; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.gen-side-copy-all { font-size: 10px; padding: 2px 8px; border-radius: 4px; border: 1px solid #ff69b4; background: #fff; color: #ff69b4; cursor: pointer; align-self: flex-start; transition: all 0.15s; }
.gen-side-copy-all:hover { background: #ff69b4; color: #fff; }
.gen-side-empty { color: #ccc; font-size: 11px; text-align: center; padding: 10px 0; }
.edit-field { display: flex; flex-direction: column; gap: 1px; }
.edit-field label { font-size: 10px; color: #888; font-weight: 500; }
.edit-field input, .edit-field textarea, .edit-field select {
  padding: 4px 6px; border: 1px solid #e0e0e0; border-radius: 5px; font-size: 11px; outline: none; transition: border-color 0.2s; width: 100%; box-sizing: border-box;
}
.edit-field input:focus, .edit-field textarea:focus, .edit-field select:focus { border-color: #ff69b4; }
.edit-row { display: flex; gap: 6px; }
.edit-row .edit-field { flex: 1; }
.card-actions { display: flex; gap: 6px; margin-top: auto; padding-top: 4px; }
.btn-cancel { padding: 3px 10px; background: #ff9800; color: white; border: none; border-radius: 5px; cursor: pointer; font-size: 10px; }
.btn-retry { padding: 3px 10px; background: #4caf50; color: white; border: none; border-radius: 5px; cursor: pointer; font-size: 10px; }
.btn-delete { padding: 3px 10px; background: #f44336; color: white; border: none; border-radius: 5px; cursor: pointer; font-size: 10px; }

.bottom-bar { display: flex; justify-content: space-between; align-items: center; padding: 10px 24px; border-top: 1px solid #eee; background: #fafafa; flex-shrink: 0; }
.bottom-options { display: flex; gap: 16px; }
.warning-tag { padding: 2px 6px; border-radius: 4px; color: rgb(206, 16, 16); font-size: 15px; font-weight: bold; }
.checkbox-label { display: flex; align-items: center; gap: 4px; cursor: pointer; user-select: none; font-size: 13px; color: #555; }
.checkbox-box { font-size: 15px; color: #888; }
.checkbox-box.checked { color: #ff69b4; }
.ai-badge { font-size: 11px; color: #1890ff; background: #e6f7ff; padding: 2px 8px; border-radius: 10px; margin-left: 4px; }
.non-ai-badge { font-size: 11px; color: #fa8c16; background: #fff7e6; padding: 2px 8px; border-radius: 10px; margin-left: 4px; }
.bottom-right { display: flex; align-items: center; gap: 14px; }
.file-count { color: #666; font-size: 12px; }
.btn-submit { padding: 8px 28px; border: none; border-radius: 8px; background: linear-gradient(135deg, #fa94c3, #50b9b4); color: white; font-size: 14px; font-weight: 600; cursor: pointer; transition: all 0.3s; }
.btn-submit:disabled { opacity: 0.4; cursor: not-allowed; }
.btn-submit:not(:disabled):hover { transform: translateY(-2px); box-shadow: 0 4px 15px rgba(250,148,195,0.4); }
/* 生成信息卡片内嵌 */
.card-gen-info { margin-top: 4px; border-top: 1px dashed #e0e0e0; padding-top: 4px; }
.gen-toggle { background: none; border: none; color: #ff69b4; cursor: pointer; font-size: 11px; padding: 2px 0; }
.gen-toggle:hover { color: #e83e8c; }
.gen-detail { margin-top: 4px; display: flex; flex-direction: column; gap: 4px; }
.gen-field { display: flex; flex-direction: column; gap: 1px; }
.gen-field label { font-size: 10px; color: #888; font-weight: 500; display: flex; justify-content: space-between; align-items: center; }
.gen-textarea { padding: 3px 6px; border: 1px solid #e0e0e0; border-radius: 4px; font-size: 10px; resize: vertical; min-height: 28px; outline: none; font-family: monospace; }
.gen-textarea:focus { border-color: #ff69b4; }
.gen-copy-sm, .gen-copy-all-sm { font-size: 9px; padding: 1px 6px; border-radius: 3px; border: 1px solid #ddd; background: #f5f5f5; color: #888; cursor: pointer; }
.gen-copy-sm:hover, .gen-copy-all-sm:hover { background: #e0e0e0; color: #333; }
.gen-copy-all-sm { border-color: #ff69b4; color: #ff69b4; }
.gen-params-compact { font-size: 10px; color: #666; padding: 2px 4px; background: #fafafa; border-radius: 4px; white-space: nowrap; overflow-x: auto; }
.submit-result { padding: 6px 24px; text-align: center; font-size: 13px; }
.result-ok { background: #e8f5e9; color: #2e7d32; }
.result-err { background: #ffebee; color: #c62828; }

@media (max-width: 768px) {
  .upload-page { width: 96vw; height: 96vh; }
  .file-card { width: 100%; flex-direction: column; }
  .card-preview { width: 100%; }
  .card-thumb { width: 100%; height: 140px; }
  .bottom-bar { flex-direction: column; gap: 8px; }
}
</style>
