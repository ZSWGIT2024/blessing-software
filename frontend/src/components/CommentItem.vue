<template>
  <div class="comment-item" :class="{ 'is-reply': depth > 0 }">
    <div class="comment-main">
      <img :src="comment.user?.avatar || '/default-avatar.png'" class="comment-avatar" />
      <div class="comment-body">
        <div class="comment-header">
          <span class="comment-username">{{ comment.user?.username || comment.user?.nickname || '用户' }}</span>
          <span v-if="comment.user?.avatarFrame" class="avatar-frame-badge" :style="{ backgroundImage: `url(${comment.user.avatarFrame})` }"></span>
          <span v-if="comment.isTop" class="top-badge">置顶</span>
          <span v-if="comment.isHot" class="hot-badge">热门</span>
          <span class="comment-time">{{ formatTime(comment.createTime) }}</span>
        </div>
        <div class="comment-content">
          <span v-if="comment.replyToUser && depth > 0" class="reply-to-tag">@{{ comment.replyToUser?.nickname || comment.replyToUser?.username }}</span>
          {{ comment.content }}
        </div>
        <div class="comment-actions">
          <span class="action-btn" :class="{ active: comment.isLiked }" @click="toggleLike">
            👍 {{ comment.likeCount || 0 }}
          </span>
          <span class="action-btn" @click="emit('reply', comment)">💬 回复</span>
          <span class="action-btn report-btn" @click="handleReport">👎 举报</span>
          <span v-if="isOwner" class="action-btn delete-btn" @click="handleDelete">🗑️</span>
        </div>
        <!-- 回复线程 -->
        <div v-if="comment.replies && comment.replies.length > 0" class="replies-section">
          <div v-if="!showAllReplies && comment.replies.length > 2" class="show-replies-btn" @click="toggleReplies">
            展开 {{ comment.replies.length }} 条回复 ▼
          </div>
          <template v-if="showAllReplies || comment.replies.length <= 2">
            <CommentItem
              v-for="r in visibleReplies"
              :key="r.id"
              :comment="r"
              :mediaId="mediaId"
              :depth="depth + 1"
              @reply="emit('reply', $event)"
              @deleted="onChildDeleted"
            />
            <div v-if="hasMoreReplies" class="show-replies-btn" @click="loadMoreReplies">
              加载更多回复 (剩余 {{ comment.replies.length - displayedReplyCount }}) ▼
            </div>
          </template>
        </div>
        <div v-else-if="comment.replyCount > 0 && depth === 0 && (!comment.replies || comment.replies.length === 0)" class="show-replies-btn" @click="fetchReplies">
          查看 {{ comment.replyCount }} 条回复 ▼
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserInfoStore } from '@/stores/userInfo'
import { likeComment as likeApi, unlikeComment as unlikeApi, deleteComment as deleteApi, reportComment as reportApi, getCommentReplies } from '@/api/commentApi'

const props = defineProps({
  comment: { type: Object, required: true },
  mediaId: { type: [Number, String], required: true },
  mediaSource: { type: String, default: 'user_media' },
  depth: { type: Number, default: 0 }
})

const emit = defineEmits(['reply', 'deleted'])
const userStore = useUserInfoStore()
const showAllReplies = ref(false)
const replyPage = ref(1)
const replySize = ref(5)
const loadedReplies = ref(null)

const isOwner = computed(() => {
  const uid = userStore.currentUser?.id
  return uid && (props.comment.userId === uid || props.comment.user?.id === uid)
})

const visibleReplies = computed(() => {
  if (loadedReplies.value) return loadedReplies.value
  return (props.comment.replies || []).slice(0, replySize.value)
})

const displayedReplyCount = computed(() => visibleReplies.value.length)
const hasMoreReplies = computed(() => {
  const total = loadedReplies.value ? loadedReplies.value.length : (props.comment.replies || []).length
  return displayedReplyCount.value < total
})

const toggleReplies = () => {
  showAllReplies.value = !showAllReplies.value
}

const fetchReplies = async () => {
  try {
    const res = await getCommentReplies(props.comment.id)
    const replies = res?.replies || res?.data || (Array.isArray(res) ? res : null)
    if (replies && Array.isArray(replies)) {
      props.comment.replies = replies
      loadedReplies.value = replies
      showAllReplies.value = true
    }
  } catch (_) {}
}

const loadMoreReplies = () => {
  replyPage.value++
  replySize.value += 10
}

const toggleLike = async () => {
  const c = props.comment
  try {
    if (c.isLiked) {
      await unlikeApi(c.id)
      c.isLiked = false
      c.likeCount = Math.max(0, (c.likeCount || 0) - 1)
    } else {
      await likeApi(c.id)
      c.isLiked = true
      c.likeCount = (c.likeCount || 0) + 1
    }
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const handleReport = async () => {
  try {
    const { value: reason } = await ElMessageBox.prompt('请输入举报原因', '举报评论', {
      confirmButtonText: '提交举报',
      cancelButtonText: '取消',
      inputPlaceholder: '请描述违规原因...',
      inputValidator: (v) => v && v.trim() ? true : '请输入举报原因'
    })
    if (!reason || !reason.trim()) return
    const res = await reportApi(props.comment.id, reason.trim())
    if (res && res.success) {
      ElMessage.success('举报已提交，管理员将进行审核')
    } else {
      ElMessage.error(res?.message || '举报失败，请稍后重试')
    }
  } catch (_) {}
}

const handleDelete = async () => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '确认删除', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteApi(props.comment.id)
    ElMessage.success('评论已删除')
    emit('deleted', props.comment.id)
  } catch (_) {}
}

const onChildDeleted = (id) => {
  if (props.comment.replies) {
    props.comment.replies = props.comment.replies.filter(r => r.id !== id)
    props.comment.replyCount = Math.max(0, (props.comment.replyCount || 0) - 1)
  }
}

const formatTime = (t) => {
  if (!t) return ''
  const d = new Date(t)
  const now = new Date()
  const diff = now - d
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  if (diff < 604800000) return Math.floor(diff / 86400000) + '天前'
  return d.toLocaleDateString()
}
</script>

<style scoped>
.comment-item { padding: 4px 0; }
.comment-item.is-reply { padding-left: 12px; border-left: 2px solid #f0f0f0; margin-left: 8px; }
.comment-main { display: flex; gap: 8px; }
.comment-avatar { width: 28px; height: 28px; border-radius: 50%; object-fit: cover; flex-shrink: 0; }
.comment-body { flex: 1; min-width: 0; }
.comment-header { display: flex; align-items: center; gap: 4px; font-size: 11px; margin-bottom: 2px; }
.comment-username { font-weight: bold; color: #d450c9; text-shadow: #23da5a;}
.avatar-frame-badge { width: 16px; height: 16px; background-size: contain; background-repeat: no-repeat; border-radius: 2px; }
.top-badge { background: #ff6b6b; color: white; font-size: 9px; padding: 1px 4px; border-radius: 3px; }
.hot-badge { background: #ffa940; color: white; font-size: 9px; padding: 1px 4px; border-radius: 3px; }
.comment-time { color: #999; font-size: 10px; margin-left: auto; }
.comment-content { font-size: 13px; color: #b8b7b7; line-height: 1.5; word-break: break-word; }
.reply-to-tag { color: #667eea; font-size: 12px; }
.comment-actions { display: flex; gap: 12px; margin-top: 4px; }
.action-btn { font-size: 11px; color: #999; cursor: pointer; transition: color 0.2s; user-select: none; }
.action-btn:hover { color: #667eea; }
.action-btn.active { color: #ff6b6b; }
.action-btn.report-btn:hover { color: #fa8c16; }
.action-btn.delete-btn:hover { color: #f44336; }
.replies-section { margin-top: 4px; }
.show-replies-btn { font-size: 11px; color: #667eea; cursor: pointer; padding: 4px 0; }
.show-replies-btn:hover { color: #764ba2; }
</style>
