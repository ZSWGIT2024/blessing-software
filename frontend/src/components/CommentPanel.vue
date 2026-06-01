<template>
  <div class="comment-panel">
    <!-- 评论列表（可滚动） -->
    <div class="comments-scroll" ref="commentsScrollRef">
      <!-- 热门评论 -->
      <div v-if="hotComments.length > 0" class="hot-section">
        <div class="section-title">🔥 热门评论</div>
        <CommentItem
          v-for="c in hotComments" :key="'hot-' + c.id"
          :comment="c" :mediaId="mediaId" :mediaSource="mediaSource"
          @reply="startReply" @deleted="onCommentDeleted"
        />
      </div>

      <!-- 最新评论 -->
      <div class="latest-section">
        <div class="section-title">💬 最新评论 ({{ total }})</div>
        <div v-if="comments.length === 0" class="empty-hint">暂无评论，快来发表第一条评论吧~</div>
        <CommentItem
          v-for="c in comments" :key="c.id"
          :comment="c" :mediaId="mediaId" :mediaSource="mediaSource"
          @reply="startReply" @deleted="onCommentDeleted"
        />
        <!-- 加载更多 -->
        <div v-if="hasMore" class="load-more" @click="loadMore">显示更多评论...</div>
      </div>
    </div>

    <!-- 评论输入区（固定在底部） -->
    <div class="comment-input-area">
      <div v-if="replyTarget" class="reply-to-bar">
        回复 @{{ replyTarget.username || replyTarget.user?.nickname || replyTarget.user?.username }}：
        <span class="cancel-reply" @click="cancelReply">✕ 取消</span>
      </div>
      <div class="input-row">
        <img :src="currentAvatar" class="input-avatar" />
        <div class="input-wrapper">
          <input
            v-model="inputText"
            type="text"
            :placeholder="replyTarget ? '输入回复内容...' : '发表评论...'"
            maxlength="1000"
            class="comment-input"
            @keyup.enter="submitComment"
          />
          <button class="emoji-btn" @click="showEmoji = !showEmoji" title="表情">😊</button>
          <button class="send-btn" :disabled="!inputText.trim()" @click="submitComment">发送</button>
        </div>
      </div>
      <!-- Emoji 选择器 -->
      <div v-if="showEmoji" class="emoji-picker">
        <span v-for="e in emojiList" :key="e" class="emoji-item" @click="insertEmoji(e)">{{ e }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserInfoStore } from '@/stores/userInfo'
import { getMediaComments, addComment, replyComment, getCommentReplies } from '@/api/commentApi'
import { useGlobalCoinToast } from '@/composables/useCoinToast'
import CommentItem from '@/components/CommentItem.vue'

const props = defineProps({
  mediaId: { type: [Number, String], required: true },
  mediaSource: { type: String, default: 'user_media' }
})

const userStore = useUserInfoStore()
const coinToast = useGlobalCoinToast()

const comments = ref([])
const hotComments = ref([])
const total = ref(0)
const page = ref(1)
const hasMore = ref(false)
const replyTarget = ref(null)
const inputText = ref('')
const showEmoji = ref(false)
const commentsScrollRef = ref(null)

const currentAvatar = computed(() => userStore.currentUser?.avatar || userStore.currentUser?.user?.avatar || '/default-avatar.png')
const currentUserId = computed(() => userStore.currentUser?.id)

const emojiList = ['😀','😂','🤣','😊','😍','🥰','😘','😜','😎','🤩','😭','😤','😡','👍','👎','💬','❤️','🔥','⭐','🎉','💯','✨','🙏','🤔','💪','🌟','🎨','📷','🎬']

const fetchComments = async (reset = false) => {
  if (!props.mediaId) return
  try {
    const res = await getMediaComments(props.mediaId, props.mediaSource, reset ? 1 : page.value)
    if (res.success === true && res.comments) {
      if (reset) {
        comments.value = res.comments || []
        hotComments.value = res.hotComments || []
        total.value = res.total || 0
        page.value = 1
        hasMore.value = (res.comments || []).length < (res.total || 0)
      } else {
        comments.value.push(...(res.comments || []))
        hasMore.value = comments.value.length < (res.total || 0)
      }
    } else if (res.success === false) {
      ElMessage.error(res.message || '获取评论失败')
    }
  } catch (e) {
    console.error('获取评论失败:', e)
  }
}

const loadMore = () => {
  page.value++
  fetchComments(false)
}

const submitComment = async () => {
  const txt = inputText.value.trim()
  if (!txt || !props.mediaId) return
  const isReply = !!replyTarget.value
  try {
    const body = {
      mediaId: Number(props.mediaId),
      mediaSource: props.mediaSource,
      content: txt,
      parentId: 0,
      rootId: 0
    }
    if (isReply) {
      body.parentId = replyTarget.value.id
      body.rootId = replyTarget.value.rootId || replyTarget.value.id
      body.replyToUserId = replyTarget.value.userId || replyTarget.value.user?.id
      body.replyToCommentId = replyTarget.value.id
    }
    const res = isReply
      ? await replyComment(body)
      : await addComment(body)

    if (res.success === true) {
      const coinAdded = res.coinAdded || 0
      if (coinAdded > 0) {
        coinToast.show(coinAdded, '评论成功 +' + coinAdded + '⚡️')
      }
      inputText.value = ''
      replyTarget.value = null
      showEmoji.value = false
      fetchComments(true)
    } else {
      ElMessage.error(res.message || (isReply ? '回复失败' : '评论失败'))
    }
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const startReply = (comment) => {
  replyTarget.value = comment
  inputText.value = ''
  showEmoji.value = false
}

const cancelReply = () => {
  replyTarget.value = null
  inputText.value = ''
}

const insertEmoji = (e) => {
  inputText.value += e
}

const onCommentDeleted = (commentId) => {
  comments.value = comments.value.filter(c => c.id !== commentId)
  hotComments.value = hotComments.value.filter(c => c.id !== commentId)
  total.value = Math.max(0, total.value - 1)
}

onMounted(() => fetchComments(true))
watch(() => props.mediaId, () => fetchComments(true))
</script>

<style scoped>
.comment-panel { display: flex; flex-direction: column; height: 100%; }
.comments-scroll { flex: 1; overflow-y: auto; padding: 0 4px 8px; min-height: 0; }
.section-title { font-size: 12px; font-weight: 600; color: #666; padding: 8px 0 4px; border-bottom: 1px solid #f0f0f0; margin-bottom: 4px; }
.empty-hint { text-align: center; color: #999; font-size: 12px; padding: 20px 0; }
.load-more { text-align: center; color: #667eea; font-size: 12px; cursor: pointer; padding: 8px; margin-top: 4px; }
.load-more:hover { color: #764ba2; }

.comment-input-area { flex-shrink: 0; border-top: 1px solid #eee; padding: 8px 12px 10px; background: #fafafa; }
.reply-to-bar { font-size: 11px; color: #667eea; padding-bottom: 4px; }
.cancel-reply { color: #999; cursor: pointer; margin-left: 8px; }
.cancel-reply:hover { color: #f44336; }

.input-row { display: flex; align-items: center; gap: 8px; }
.input-avatar { width: 28px; height: 28px; border-radius: 50%; object-fit: cover; flex-shrink: 0; }
.input-wrapper { flex: 1; display: flex; align-items: center; gap: 4px; background: white; border: 1px solid #e0e0e0; border-radius: 20px; padding: 0 8px; }
.comment-input { flex: 1; border: none; outline: none; font-size: 13px; padding: 6px 0; background: transparent; }
.emoji-btn { background: none; border: none; cursor: pointer; font-size: 16px; padding: 2px 4px; }
.emoji-btn:hover { transform: scale(1.2); }
.send-btn { background: #667eea; color: white; border: none; border-radius: 14px; padding: 4px 14px; font-size: 12px; cursor: pointer; white-space: nowrap; }
.send-btn:disabled { opacity: 0.4; cursor: not-allowed; }
.send-btn:not(:disabled):hover { background: #764ba2; }

.emoji-picker { display: flex; flex-wrap: wrap; gap: 2px; padding: 6px 0 0 36px; max-height: 100px; overflow-y: auto; }
.emoji-item { cursor: pointer; font-size: 18px; padding: 2px; transition: transform 0.15s; }
.emoji-item:hover { transform: scale(1.3); }
</style>
