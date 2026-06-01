<template>
  <Teleport to="body">
    <div class="share-modal-overlay" @click.self="emit('close')" @keydown.escape="emit('close')">
      <div class="share-modal" @click.stop>
        <div class="modal-header">
          <h3>📤 分享作品</h3>
          <button class="close-btn" @click="emit('close')">✕</button>
        </div>

        <!-- 媒体预览 -->
        <div class="media-preview">
          <img :src="previewUrl" class="preview-img" />
          <div class="preview-info">
            <p class="preview-title">{{ mediaTitle }}</p>
            <p class="preview-type">{{ media.mediaType === 'video' ? '🎬 视频' : '🖼️ 图片' }}</p>
          </div>
        </div>

        <!-- 分享目标选择 -->
        <div class="target-tabs">
          <button :class="{ active: targetTab === 'friend' }" @click="targetTab = 'friend'">👤 好友</button>
          <button :class="{ active: targetTab === 'group' }" @click="targetTab = 'group'">👥 群组</button>
          <button :class="{ active: targetTab === 'world' }" @click="targetTab = 'world'">🌍 世界</button>
        </div>

        <!-- 好友/群组列表 -->
        <div v-if="targetTab !== 'world'" class="contact-list">
          <div v-if="targetTab === 'friend' && friends.length === 0" class="empty-list">暂无好友，先去添加好友吧~</div>
          <div v-if="targetTab === 'group' && groups.length === 0" class="empty-list">暂无群组</div>
          <div v-for="item in pagedContactList" :key="item.id" class="contact-item"
            :class="{ selected: selectedIds.has(item.id) }" @click="toggleSelect(item)">
            <img :src="item.avatar || '/default-avatar.png'" class="contact-avatar" />
            <span v-if="targetTab === 'friend'" class="online-dot"
              :class="item.isOnline === 'online' ? 'dot-online' : 'dot-offline'"></span>
            <div class="contact-info">
              <span class="contact-name">{{ item.displayName }}</span>
              <span v-if="item.remark" class="contact-remark">({{ item.remark }})</span>
            </div>
            <span v-if="selectedIds.has(item.id)" class="check-mark">✓</span>
          </div>


          <!-- 加载更多 -->
          <div v-if="pagedContactList.length < contactList.length" class="load-more-contacts"
            @click="contactPageSize += 20">
            显示更多 (剩余 {{ contactList.length - pagedContactList.length }})
          </div>
        </div>

        <!-- 世界聊天提示 -->
        <div v-else class="world-hint">
          <p>将直接分享到世界聊天频道，所有在线用户可见</p>
        </div>

        <!-- 分享评语 -->
        <div class="comment-section">
          <div class="comment-hint">分享评语（可选）：</div>
          <div class="quick-phrases">
            <span v-for="p in quickPhrases" :key="p" class="phrase-tag" @click="comment = p">{{ p }}</span>
          </div>
          <input v-model="comment" type="text" class="comment-input" placeholder="说点什么吧..." maxlength="200" />
        </div>

        <!-- 底部 -->
        <div class="modal-footer">
          <button class="cancel-btn" @click="emit('close')">取消</button>
          <button class="send-btn" :disabled="!canSend || sending" @click="sendShare">
            {{ sending ? '分享中...' : '分享' }}
          </button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserInfoStore } from '@/stores/userInfo'
import { useRoomStore } from '@/stores/room'
import websocketService from '@/utils/websocket'
import { sendGroupMessage as sendGroupMsg } from '@/api/groupChatApi'
import { sendWorldMessage } from '@/api/worldChatApi'
import { getMyGroups } from '@/api/groupChatApi'
import { getFriendList } from '@/api/socialApi'
import { recordExpAction } from '@/api/user'
import { useGlobalCoinToast } from '@/composables/useCoinToast'

const props = defineProps({
  media: { type: Object, required: true }
})
const emit = defineEmits(['close', 'shared'])
const userStore = useUserInfoStore()
const roomStore = useRoomStore()
const coinToast = useGlobalCoinToast()

const targetTab = ref('friend')
const selectedIds = ref(new Set())
const comment = ref('')
const sending = ref(false)
const friends = ref([])
const groups = ref([])

const quickPhrases = [
  '快看这个作品！', '这个太棒了，分享给大家看看~',
  '值得一看！', '推荐给你！', '好看！分享给你'
]

const previewUrl = computed(() => props.media.image || props.media.filePath || props.media.thumbnailPath || props.media.url)
const mediaTitle = computed(() => props.media.title || props.media.filename || '未命名作品')
const mediaType = computed(() => props.media.mediaType === 'video' ? 'video' : 'image')
const fileUrl = computed(() => props.media.image || props.media.filePath || props.media.url || props.media.thumbnailPath)
const thumbnailUrl = computed(() => props.media.thumbnailPath || props.media.image || props.media.filePath)
const defaultComment = computed(() => `分享${mediaType.value === 'video' ? '一段视频' : '一张图片'}：${mediaTitle.value}`)

const contactList = computed(() => targetTab.value === 'friend' ? friends.value : groups.value)
const contactPageSize = ref(20)
const contactPage = computed(() => Math.ceil(contactList.value.length / contactPageSize.value))
const pagedContactList = computed(() => contactList.value.slice(0, contactPageSize.value))

const canSend = computed(() => targetTab.value === 'world' || selectedIds.value.size > 0)

const toggleSelect = (item) => {
  const ids = selectedIds.value
  if (ids.has(item.id)) { ids.delete(item.id) }
  else {
    if (targetTab.value === 'friend') ids.clear()
    ids.add(item.id)
  }
}

const fetchContacts = async () => {
  try {
    // 好友列表
    const res = await getFriendList()
    if (res.code === 0 && res.data) {
      friends.value = (Array.isArray(res.data) ? res.data : []).map(f => ({
        id: f.friendId,
        avatar: f.friendAvatar || '/default-avatar.png',
        avatarFrame: f.friendAvatarFrame || null,
        displayName: f.friendNickname || f.friendUsername || '用户',
        username: f.friendUsername,
        remark: f.remark || '',
        isOnline: f.isOnline
      }))
    }
    // 群组列表
    const gRes = await getMyGroups()
    if (gRes.code === 0 && gRes.data) {
      groups.value = (Array.isArray(gRes.data) ? gRes.data : (gRes.data?.items || [])).map(g => ({
        id: g.id || g.groupId,
        avatar: g.avatar || g.groupAvatar || '/default-avatar.png',
        displayName: g.name || g.groupName || g.groupNickname || '群组',
      }))
    }
  } catch (_) { }
}

const sendShare = async () => {
  sending.value = true
  try {
    const shareMsg = comment.value || defaultComment.value
    const cid = userStore.currentUser?.id
    const msgId = cid + '_share_' + Date.now()

    // 构建通用媒体数据（所有聊天类型都需要 fileUrl 在顶层和 extraData 中都存在）
    const buildMsgData = (extra) => ({
      content: shareMsg,
      contentType: mediaType.value,
      messageId: msgId,
      fileUrl: fileUrl.value,                              // 顶层回退
      extraData: {
        type: 'file',
        fileUrl: fileUrl.value,                            // normalizeMessage 提取此字段
        fileName: mediaTitle.value,
        fileType: mediaType.value,
        fileSize: props.media.fileSize || 0,
        thumbnailUrl: thumbnailUrl.value,
        mediaId: props.media.id,
        ShareUrl: window.location.href,
        ShareMsg: shareMsg,
        ...extra
      }
    })

    if (targetTab.value === 'world') {
      // 世界聊天：HTTP POST + WebSocket 广播 + 乐观插入本地 store
      const data = buildMsgData()
      // 乐观插入（让发送方 WorldChat 立即可见）
      userStore.worldMessages.push({
        messageId: msgId,
        senderId: cid,
        senderName: userStore.currentUser?.username || '我',
        senderAvatar: userStore.currentUser?.avatar || '',
        content: shareMsg,
        contentType: mediaType.value,
        status: 'sending',
        createTime: new Date().toISOString(),
        fileUrl: fileUrl.value,
        extraData: data.extraData
      })
      const res = await sendWorldMessage(data)
      // 更新状态
      const idx = userStore.worldMessages.findIndex(m => m.messageId === msgId)
      if (idx !== -1) userStore.worldMessages[idx].status = res.code === 0 ? 'sent' : 'failed'
      if (res.code !== 0) throw new Error(res.msg || '发送失败')
      websocketService.sendWorldMessage(data)
      recordExpAction('share', '分享作品到世界聊天').then(res => {
        if (res?.code === 0 && res.data?.coinAdded) coinToast.show(res.data.coinAdded, '分享作品 +' + res.data.coinAdded + '⚡️')
      }).catch(() => {})
      ElMessage.success('已分享到世界聊天')

    } else if (targetTab.value === 'friend') {
      // 私聊：content 为图片 URL（formatMessageData fallback），shareMsg 放入 extraData.ShareMsg
      for (const id of selectedIds.value) {
        const data = {
          receiverId: id,
          content: fileUrl.value,
          contentType: mediaType.value,
          chatType: 'friend',
          messageId: msgId + '_' + id,
          extraData: {
            type: 'file',
            fileUrl: fileUrl.value,
            fileName: mediaTitle.value,
            fileType: mediaType.value,
            fileSize: props.media.fileSize || 0,
            thumbnailUrl: thumbnailUrl.value,
            ShareUrl: window.location.href,
            ShareMsg: shareMsg,
          }
        }
        await userStore.sendMessage(data)
      }
      recordExpAction('share', '分享作品给好友').then(res => {
        if (res?.code === 0 && res.data?.coinAdded) coinToast.show(res.data.coinAdded, '分享作品 +' + res.data.coinAdded + '⚡️')
      }).catch(() => {})
      ElMessage.success('已分享给 ' + selectedIds.value.size + ' 位好友')

    } else if (targetTab.value === 'group') {
      // 群聊：HTTP POST + 乐观插入本地 store
      for (const gid of selectedIds.value) {
        const data = buildMsgData()
        data.messageId = msgId + '_' + gid
        // 乐观插入（让发送方 GroupChat 立即可见）
        if (!roomStore.groupMessages[gid]) roomStore.groupMessages[gid] = []
        roomStore.groupMessages[gid].push({
          messageId: data.messageId,
          groupId: gid,
          senderId: cid,
          senderName: userStore.currentUser?.username || '我',
          senderAvatar: userStore.currentUser?.avatar || '',
          content: shareMsg,
          contentType: mediaType.value,
          status: 'sending',
          createTime: new Date().toISOString(),
          fileUrl: fileUrl.value,
          extraData: data.extraData
        })
        const res = await sendGroupMsg(gid, data)
        const msgs = roomStore.groupMessages[gid]
        const mi = msgs.findIndex(m => m.messageId === data.messageId)
        if (mi !== -1) msgs[mi].status = res.code === 0 ? 'sent' : 'failed'
        if (res.code !== 0) throw new Error(res.msg || '发送失败')
      }
      recordExpAction('share', '分享作品到群组').then(res => {
        if (res?.code === 0 && res.data?.coinAdded) coinToast.show(res.data.coinAdded, '分享作品 +' + res.data.coinAdded + '⚡️')
      }).catch(() => {})
      ElMessage.success('已分享到 ' + selectedIds.value.size + ' 个群组')
    }
    emit('shared')
    emit('close')
  } catch (e) {
    ElMessage.error('分享失败: ' + (e.message || '请重试'))
  } finally {
    sending.value = false
  }
}

onMounted(fetchContacts)
</script>

<style scoped>
.share-modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 6000;
}

.share-modal {
  width: 420px;
  max-height: 85vh;
  background: white;
  border-radius: 16px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 20px;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
}

.modal-header h3 {
  margin: 0;
  font-size: 16px;
}

.close-btn {
  background: none;
  border: none;
  font-size: 20px;
  color: white;
  cursor: pointer;
}

.media-preview {
  display: flex;
  gap: 12px;
  padding: 12px 20px;
  background: #f8f8f8;
  border-bottom: 1px solid #eee;
}

.preview-img {
  width: 60px;
  height: 60px;
  object-fit: cover;
  border-radius: 8px;
  flex-shrink: 0;
}

.preview-info {
  flex: 1;
  min-width: 0;
}

.preview-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin: 0 0 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.preview-type {
  font-size: 12px;
  color: #888;
  margin: 0;
}

.target-tabs {
  display: flex;
  padding: 8px 16px;
  gap: 6px;
  border-bottom: 1px solid #eee;
}

.target-tabs button {
  flex: 1;
  padding: 8px 0;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 13px;
  background: #f0f0f0;
  color: #555;
  transition: all 0.2s;
}

.target-tabs button.active {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
}

.contact-list {
  flex: 1;
  overflow-y: auto;
  max-height: 200px;
  padding: 8px 16px;
}

.empty-list {
  text-align: center;
  color: #999;
  padding: 30px;
  font-size: 13px;
}

.contact-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
}

.contact-item:hover {
  background: #f0f0ff;
}

.contact-item.selected {
  background: #e8e8ff;
}

.contact-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.contact-info {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
}

.contact-name {
  font-size: 13px;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.contact-remark {
  font-size: 11px;
  color: #999;
  white-space: nowrap;
}

.check-mark {
  color: #667eea;
  font-weight: bold;
  flex-shrink: 0;
}

.online-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
  margin-right: 2px;
}

.dot-online {
  background: #4caf50;
}

.dot-offline {
  background: #bbb;
}

.load-more-contacts {
  text-align: center;
  color: #667eea;
  font-size: 12px;
  cursor: pointer;
  padding: 6px;
}

.load-more-contacts:hover {
  color: #764ba2;
}

.world-hint {
  padding: 20px;
  text-align: center;
  color: #888;
  font-size: 13px;
}

.comment-section {
  padding: 10px 20px;
  border-top: 1px solid #eee;
}

.comment-hint {
  font-size: 12px;
  color: #888;
  margin-bottom: 6px;
}

.quick-phrases {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-bottom: 8px;
}

.phrase-tag {
  font-size: 11px;
  padding: 2px 8px;
  background: #f0f0f0;
  border-radius: 10px;
  cursor: pointer;
  color: #667eea;
  transition: background 0.2s;
}

.phrase-tag:hover {
  background: #e0e0ff;
}

.comment-input {
  width: 100%;
  padding: 8px 12px;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
  box-sizing: border-box;
}

.comment-input:focus {
  border-color: #667eea;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 12px 20px;
  border-top: 1px solid #eee;
}

.cancel-btn {
  padding: 8px 20px;
  border: 1px solid #ddd;
  border-radius: 8px;
  background: white;
  cursor: pointer;
  font-size: 13px;
}

.cancel-btn:hover {
  background: #f0f0f0;
}

.send-btn {
  padding: 8px 28px;
  border: none;
  border-radius: 8px;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
  cursor: pointer;
  font-size: 13px;
  font-weight: 600;
}

.send-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.send-btn:not(:disabled):hover {
  transform: translateY(-1px);
}
</style>
