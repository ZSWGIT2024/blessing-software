<template>
  <div class="welcome-management">

    <div class="header-bar">
      <span class="header-title">欢迎页配置管理</span>
      <el-button type="primary" @click="openAddDialog">+ 新增配置</el-button>
    </div>

    <el-table :data="tableData" v-loading="loading" stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="welcomeTitle" label="欢迎标题" min-width="160" />
      <el-table-column label="模板" width="90">
        <template #default="{ row }">
          <el-tag size="small">{{ templateLabel(row.templateType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="媒体" width="80">
        <template #default="{ row }">
          <el-tag :type="row.mediaType==='video'?'success':'primary'" size="small">
            {{ row.mediaType==='video'?'视频':'图片' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="倒计时" width="90">
        <template #default="{ row }">
          <el-tag :type="row.eventEnabled===1?'warning':'info'" size="small">
            {{ row.eventEnabled===1?'已启用':'未启用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.isActive===1?'success':'info'" size="small">
            {{ row.isActive===1?'启用':'禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="updateTime" label="更新时间" width="155" />
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="primary" link @click="openEditDialog(row)">编辑</el-button>
          <el-button size="small" link
            :type="row.isActive===1?'warning':'success'"
            @click="toggleActive(row)">{{ row.isActive===1?'禁用':'启用' }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新增/编辑 -->
    <el-dialog v-model="dialogVisible" :title="isEdit?'编辑欢迎页配置':'新增欢迎页配置'"
      width="720px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="120px">

        <!-- ===== 基础信息 ===== -->
        <el-divider content-position="left">基础信息</el-divider>
        <el-form-item label="欢迎标题" prop="welcomeTitle">
          <el-select v-model="titleTemplate" placeholder="选择预设模板" class="template-select"
            @change="onTitleTemplateChange" clearable filterable>
            <el-option v-for="t in titleTemplates" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
          <el-input v-model="formData.welcomeTitle" placeholder="如：欢迎来到恵天下" class="template-input" />
        </el-form-item>
        <el-form-item label="欢迎副标题">
          <el-select v-model="subtitleTemplate" placeholder="选择预设模板" class="template-select"
            @change="onSubtitleTemplateChange" clearable filterable>
            <el-option v-for="t in subtitleTemplates" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
          <el-input v-model="formData.welcomeSubtitle" placeholder="如：AI绘画作品分享与讨论社区" class="template-input" />
        </el-form-item>

        <!-- ===== 模板选择 ===== -->
        <el-divider content-position="left">模板风格</el-divider>
        <el-form-item label="选择模板" prop="templateType">
          <el-radio-group v-model="formData.templateType">
            <el-radio value="anime">
              <div class="template-option">
                <span class="template-opt-label">二次元樱花粉</span>
                <span class="template-opt-desc">深色背景 + 粉色光效 + 花瓣粒子</span>
              </div>
            </el-radio>
            <el-radio value="fantasy">
              <div class="template-option">
                <span class="template-opt-label">幻想星空紫</span>
                <span class="template-opt-desc">蓝紫渐变 + 星芒粒子 + 光晕标题</span>
              </div>
            </el-radio>
            <el-radio value="minimal">
              <div class="template-option">
                <span class="template-opt-label">简约轻白粉</span>
                <span class="template-opt-desc">浅色毛玻璃 + 干净排版 + 圆点粒子</span>
              </div>
            </el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- ===== 媒体设置 ===== -->
        <el-divider content-position="left">背景媒体</el-divider>
        <el-form-item label="媒体类型">
          <el-radio-group v-model="formData.mediaType" @change="onMediaTypeChange">
            <el-radio value="image">图片</el-radio>
            <el-radio value="video">视频</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="上传文件">
          <el-upload
            :auto-upload="true"
            :show-file-list="false"
            :http-request="handleUpload"
            :before-upload="beforeUpload"
            :accept="formData.mediaType==='video'?'video/mp4,video/webm':'image/jpeg,image/png,image/webp,image/gif'"
            drag
            :disabled="uploading"
          >
            <div class="upload-area" v-loading="uploading">
              <i class="iconfont icon-shangchuan upload-icon"></i>
              <div class="upload-text">{{ uploading ? '上传中...' : `点击或拖拽上传${formData.mediaType==='video'?'视频':'图片'}` }}</div>
              <div class="upload-hint" v-if="!uploading">
                {{ formData.mediaType==='video' ? '支持 MP4/WebM，建议横屏16:9，最大500MB' : '支持 JPG/PNG/WebP/GIF，建议横屏16:9，最大10MB' }}
              </div>
            </div>
          </el-upload>
        </el-form-item>
        <!-- 预览 -->
        <el-form-item v-if="formData.mediaUrl" label="预览">
          <div class="media-preview">
            <img v-if="formData.mediaType==='image'" :src="formData.mediaUrl" class="preview-img" />
            <video v-else :src="formData.mediaUrl" controls class="preview-video" />
            <el-button size="small" type="danger" class="preview-remove" @click="removeMedia">
              <i class="iconfont icon-shanchu"></i> 移除
            </el-button>
          </div>
        </el-form-item>

        <!-- ===== 活动倒计时 ===== -->
        <el-divider content-position="left">活动倒计时</el-divider>
        <el-form-item label="启用倒计时">
          <el-switch v-model="formData.eventEnabled" :active-value="1" :inactive-value="0" />
          <span class="form-inline-tip">开启后欢迎页将显示距目标时间的倒计时</span>
        </el-form-item>
        <el-form-item label="活动标题">
          <el-input v-model="formData.eventTitle" placeholder="如：新版本上线倒计时" :disabled="!formData.eventEnabled" />
        </el-form-item>
        <el-form-item label="目标时间">
          <el-date-picker v-model="formData.eventTargetTime" type="datetime"
            placeholder="选择活动开始时间" format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss" :disabled="!formData.eventEnabled"
            style="width:100%" />
        </el-form-item>
        <el-form-item label="活动描述">
          <el-input v-model="formData.eventDescription" type="textarea" :rows="2"
            placeholder="活动补充说明（可选）" :disabled="!formData.eventEnabled" />
        </el-form-item>

        <!-- ===== 更新内容 ===== -->
        <el-divider content-position="left">最近更新</el-divider>
        <el-form-item label="更新内容">
          <el-select v-model="updateTemplate" placeholder="选择预设更新模板" class="template-select"
            @change="onUpdateTemplateChange" clearable filterable>
            <el-option v-for="t in updateTemplates" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
          <el-input v-model="formData.updateContent" type="textarea" :rows="8" class="template-input"
            placeholder="支持HTML标签，示例：&#10;<p><strong>2024-01-15</strong> 版本 v1.2</p>&#10;<ul>&#10;<li>修复登录页样式问题</li>&#10;<li>新增关于我页面</li>&#10;</ul>" />
          <div class="form-tip">支持 HTML：&lt;p&gt;、&lt;ul&gt;&lt;li&gt;、&lt;strong&gt;、&lt;br&gt; 等</div>
        </el-form-item>

        <!-- ===== 状态 ===== -->
        <el-divider content-position="left">发布设置</el-divider>
        <el-form-item label="是否启用">
          <el-switch v-model="formData.isActive" :active-value="1" :inactive-value="0" />
          <span class="form-inline-tip">同一时间只会有一条启用的配置生效</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminGetWelcomePagesService, adminGetWelcomePageService,
  adminAddWelcomePageService, adminUpdateWelcomePageService,
  activateWelcomePageService } from '@/api/welcomePage'
import { useTokenStore } from '@/stores/token'

const tableData = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const uploading = ref(false)
const titleTemplate = ref('')
const subtitleTemplate = ref('')
const updateTemplate = ref('')

const titleTemplates = [
  { label: '欢迎来到恵天下', value: '欢迎来到恵天下' },
  { label: '恵天下 — AI创意社区', value: '恵天下 — AI创意社区' },
  { label: '欢迎回来，创作从这里开始', value: '欢迎回来，创作从这里开始' },
  { label: '恵天下 · 让灵感发光', value: '恵天下 · 让灵感发光' },
  { label: '探索AI艺术的无限可能', value: '探索AI艺术的无限可能' },
  { label: '恵天下 — 连接创作者与AI', value: '恵天下 — 连接创作者与AI' },
  { label: '欢迎加入恵天下大家庭', value: '欢迎加入恵天下大家庭' },
]

const subtitleTemplates = [
  { label: 'AI绘画作品分享与讨论社区', value: 'AI绘画作品分享与讨论社区' },
  { label: '发现AI创作的无限魅力，分享每一个灵感瞬间', value: '发现AI创作的无限魅力，分享每一个灵感瞬间' },
  { label: '与志同道合的创作者一起探索AI艺术边界', value: '与志同道合的创作者一起探索AI艺术边界' },
  { label: '用AI重新定义创作，让人人都成为艺术家', value: '用AI重新定义创作，让人人都成为艺术家' },
  { label: '汇聚全球优秀AI创作者，打造灵感交流平台', value: '汇聚全球优秀AI创作者，打造灵感交流平台' },
  { label: '你的AI艺术之旅，从这里启程', value: '你的AI艺术之旅，从这里启程' },
  { label: '分享创意 · 碰撞灵感 · 发现美好', value: '分享创意 · 碰撞灵感 · 发现美好' },
]

const updateTemplates = [
  { label: '版本日志模板', value: `<p style="margin-bottom:6px;color:#333;"><strong>【版本更新】</strong></p>
<ul style="padding-left:18px;line-height:1.8;">
  <li>✨ 新增「关于我」页面，展示个性化个人信息</li>
  <li>🎨 优化欢迎页视觉效果与动画流畅度</li>
  <li>🐛 修复若干已知问题，提升系统稳定性</li>
</ul>
<p style="margin-top:8px;color:#999;">发布时间：2026-06-24</p>` },
  { label: '功能上新模板', value: `<p style="margin-bottom:6px;color:#333;"><strong>【功能上新】</strong></p>
<ul style="padding-left:18px;line-height:1.8;">
  <li>🚀 全新「会员中心」上线，解锁更多特权功能</li>
  <li>💬 聊天系统升级，支持文件传输与表情包</li>
  <li>🏅 新增积分体系，活跃即享多重好礼</li>
</ul>
<p style="margin-top:8px;color:#999;">期待你的体验与反馈！</p>` },
  { label: '优化日志模板', value: `<p style="margin-bottom:6px;color:#333;"><strong>【优化日志】</strong></p>
<ul style="padding-left:18px;line-height:1.8;">
  <li>⚡ 大幅提升首页加载速度，优化CDN加速策略</li>
  <li>🔍 搜索功能增强，支持拼音模糊搜索</li>
  <li>📱 移动端适配优化，浏览体验全面提升</li>
</ul>
<p style="margin-top:8px;color:#999;">感谢你的支持与陪伴！</p>` },
  { label: '欢迎页更新模板', value: `<p style="margin-bottom:6px;color:#333;"><strong>【欢迎页更新】</strong></p>
<ul style="padding-left:18px;line-height:1.8;">
  <li>🎉 全新欢迎页上线，视觉焕然一新</li>
  <li>🖼️ 支持自定义背景图片与视频</li>
  <li>⏰ 新增活动倒计时模块，重要时刻不容错过</li>
</ul>
<p style="margin-top:8px;color:#999;">与恵天下一起，探索更多可能。</p>` },
]

const onTitleTemplateChange = (val) => {
  if (val) formData.value.welcomeTitle = val
}

const onSubtitleTemplateChange = (val) => {
  if (val) formData.value.welcomeSubtitle = val
}

const onUpdateTemplateChange = (val) => {
  if (val) formData.value.updateContent = val
}

const formData = ref({
  id: null, mediaType: 'image', mediaUrl: '',
  welcomeTitle: '', welcomeSubtitle: '', updateContent: '',
  templateType: 'anime',
  eventEnabled: 0, eventTitle: '', eventTargetTime: '', eventDescription: '',
  isActive: 1
})

const formRules = {
  welcomeTitle: [{ required: true, message: '请输入欢迎标题', trigger: 'blur' }],
  templateType: [{ required: true, message: '请选择模板', trigger: 'change' }]
}

const templateLabel = (t) => ({ anime: '二次元', fantasy: '幻想', minimal: '简约' }[t] || t || '二次元')

const loadData = async () => {
  loading.value = true
  try {
    const res = await adminGetWelcomePagesService()
    if (res.code === 0) tableData.value = res.data || []
  } catch (e) { console.error('加载失败:', e) }
  finally { loading.value = false }
}

const openAddDialog = () => {
  isEdit.value = false
  titleTemplate.value = ''
  subtitleTemplate.value = ''
  updateTemplate.value = ''
  formData.value = {
    id: null, mediaType: 'image', mediaUrl: '',
    welcomeTitle: '', welcomeSubtitle: '', updateContent: '',
    templateType: 'anime',
    eventEnabled: 0, eventTitle: '', eventTargetTime: '', eventDescription: '',
    isActive: 1
  }
  dialogVisible.value = true
}

const openEditDialog = async (row) => {
  isEdit.value = true
  titleTemplate.value = ''
  subtitleTemplate.value = ''
  updateTemplate.value = ''
  try {
    const res = await adminGetWelcomePageService(row.id)
    if (res.code === 0 && res.data) {
      const d = res.data
      formData.value = {
        id: d.id, mediaType: d.mediaType || 'image', mediaUrl: d.mediaUrl || '',
        welcomeTitle: d.welcomeTitle || '', welcomeSubtitle: d.welcomeSubtitle || '',
        updateContent: d.updateContent || '', templateType: d.templateType || 'anime',
        eventEnabled: d.eventEnabled || 0, eventTitle: d.eventTitle || '',
        eventTargetTime: d.eventTargetTime || '', eventDescription: d.eventDescription || '',
        isActive: d.isActive
      }
    }
  } catch (e) {
    formData.value = {
      id: row.id, mediaType: row.mediaType || 'image', mediaUrl: row.mediaUrl || '',
      welcomeTitle: row.welcomeTitle || '', welcomeSubtitle: row.welcomeSubtitle || '',
      updateContent: row.updateContent || '', templateType: row.templateType || 'anime',
      eventEnabled: row.eventEnabled || 0, eventTitle: row.eventTitle || '',
      eventTargetTime: row.eventTargetTime || '', eventDescription: row.eventDescription || '',
      isActive: row.isActive != null ? row.isActive : 1
    }
  }
  dialogVisible.value = true
}

// ===== 文件上传 =====
const beforeUpload = (file) => {
  const isImage = formData.value.mediaType === 'image'
  const maxSize = isImage ? 10 : 500
  const isOverSize = file.size / 1024 / 1024 > maxSize
  if (isOverSize) {
    ElMessage.error(`文件大小不能超过 ${maxSize}MB`)
    return false
  }
  // MIME 校验 + 扩展名兜底（部分浏览器 file.type 可能为空）
  const ext = (file.name || '').split('.').pop().toLowerCase()
  const acceptTypes = isImage
    ? ['image/jpeg', 'image/png', 'image/webp', 'image/gif']
    : ['video/mp4', 'video/webm']
  const acceptExts = isImage ? ['jpg', 'jpeg', 'png', 'webp', 'gif'] : ['mp4', 'webm']
  if (!acceptTypes.includes(file.type) && !acceptExts.includes(ext)) {
    ElMessage.error(`不支持的${isImage ? '图片' : '视频'}格式`)
    return false
  }
  return true
}

const handleUpload = async (option) => {
  uploading.value = true
  try {
    const tokenStore = useTokenStore()
    const fd = new FormData()
    fd.append('file', option.file)
    fd.append('folder', 'welcome')

    const response = await fetch('/api/oss/upload/direct', {
      method: 'POST',
      headers: { 'Authorization': `Bearer ${tokenStore.accessToken}` },
      body: fd
    })

    if (response.ok) {
      const json = await response.json()
      if (json.code === 0 && json.data) {
        formData.value.mediaUrl = json.data.fileUrl
        ElMessage.success('上传成功')
        option.onSuccess(json)
      } else {
        const msg = json.msg || '上传失败'
        ElMessage.error(msg)
        option.onError(new Error(msg))
      }
    } else {
      const msg = `上传失败 (HTTP ${response.status})`
      ElMessage.error(msg)
      option.onError(new Error(msg))
    }
  } catch (e) {
    console.error('上传失败:', e)
    const msg = e.message || '网络连接失败，请检查网络'
    ElMessage.error(msg)
    option.onError(e)
  } finally {
    uploading.value = false
  }
}

const removeMedia = () => {
  formData.value.mediaUrl = ''
  ElMessage.success('已移除媒体文件')
}

const onMediaTypeChange = () => {
  formData.value.mediaUrl = ''
}

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (isEdit.value) {
      await adminUpdateWelcomePageService(formData.value)
      ElMessage.success('更新成功')
    } else {
      await adminAddWelcomePageService(formData.value)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) { console.error('提交失败:', e) }
  finally { submitting.value = false }
}

const toggleActive = async (row) => {
  const newActive = row.isActive === 1 ? 0 : 1
  try {
    if (newActive === 1) {
      await activateWelcomePageService(row.id)
    } else {
      await adminUpdateWelcomePageService({ ...row, isActive: 0 })
    }
    ElMessage.success(newActive === 1 ? '已启用' : '已禁用')
    loadData()
  } catch (e) { console.error('切换失败:', e) }
}

onMounted(() => loadData())
</script>

<style scoped>
.welcome-management { padding: 0; }

.header-bar {
  display: flex; justify-content: space-between; align-items: center;
  margin-bottom: 18px;
}

.header-title { font-size: 1rem; font-weight: 600; color: #333; }

.form-tip { font-size: 0.75rem; color: #999; margin-top: 4px; }
.form-inline-tip { font-size: 0.78rem; color: #999; margin-left: 10px; }

.template-option {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}
.template-opt-label { font-weight: 600; }
.template-opt-desc { font-size: 0.75rem; color: #999; white-space: nowrap; }

.el-divider { margin: 16px 0 12px; }

/* 模板选择 */
.template-select {
  width: 100%;
  margin-bottom: 8px;
}

.template-input {
  width: 100%;
}

/* 文件上传 */
.upload-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100px;
  padding: 20px;
}

.upload-icon {
  font-size: 2rem;
  color: #c0c4cc;
  margin-bottom: 8px;
}

.upload-text {
  font-size: 0.9rem;
  color: #606266;
  margin-bottom: 4px;
}

.upload-hint {
  font-size: 0.72rem;
  color: #c0c4cc;
}

/* 预览 */
.media-preview {
  position: relative;
  display: inline-block;
}

.preview-img {
  max-width: 320px;
  max-height: 200px;
  border-radius: 6px;
  border: 1px solid #e4e7ed;
}

.preview-video {
  max-width: 320px;
  max-height: 200px;
  border-radius: 6px;
  border: 1px solid #e4e7ed;
}

.preview-remove {
  position: absolute;
  top: 4px;
  right: 4px;
  padding: 4px 8px;
  font-size: 0.75rem;
}
</style>
