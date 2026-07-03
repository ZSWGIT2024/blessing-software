<template>
  <div class="chat-window">
    <div class="chat-header">
      <div class="chat-tabs">
        <button v-for="tab in tabs" :key="tab.id" :class="{ active: activeTab === tab.id }" @click="activeTab = tab.id">
          {{ tab.name }}
        </button>
      </div>
      <div class="header-actions">
        <button class="theme-toggle-btn" @click="showThemePanel = !showThemePanel" title="主题设置">&#x1F3A8;</button>
        <button class="chat-close-btn" @click="emit('close')" title="关闭聊天框">&#x274C;</button>
      </div>
    </div>

    <div class="chat-content">
      <SystemMessages v-if="activeTab === 'system'" :background-image="bgImage" :background-opacity="bgOpacity" />
      <WorldChat v-if="activeTab === 'world'" ref="worldChatRef" :background-image="bgImage" :background-opacity="bgOpacity" />
      <GroupChat v-if="activeTab === 'group'" :background-image="bgImage" :background-opacity="bgOpacity" />

      <!-- Theme Settings Panel -->
      <div v-if="showThemePanel" class="theme-panel-overlay" @click.self="showThemePanel = false">
        <div class="theme-panel">
          <div class="theme-panel-header">
            <h3>主题设置</h3>
            <button class="close-btn" @click="showThemePanel = false">&times;</button>
          </div>
          <div class="theme-section">
            <label>背景图片</label>
            <div class="bg-presets">
              <div v-for="(bg, idx) in presetBackgrounds" :key="idx" class="bg-preset"
                :class="{ active: bgImage === bg.url }" @click="selectBg(bg.url)">
                <img :src="bg.url" :alt="bg.name">
                <span>{{ bg.name }}</span>
              </div>
              <div class="bg-preset" :class="{ active: bgImage === '' }" @click="selectBg('')">
                <div class="no-bg">无</div>
                <span>默认</span>
              </div>
            </div>
          </div>
          <div class="theme-section">
            <label>当前背景图</label>
            <div class="current-bg-display" v-if="bgImage">
              <img :src="bgImage" class="current-bg-preview">
              <span class="current-bg-label">已设置</span>
            </div>
            <div class="bg-actions">
              <button class="favorites-btn" @click="showFavManager = true">管理收藏</button>
              <button class="favorites-btn" @click="showFavorites = true">从收藏中选择</button>
              <input type="file" ref="localBgInput" accept="image/*" style="display:none" @change="onPickLocalBg">
              <button class="local-bg-btn" @click="localBgInput.click()">选择本地图片</button>
            </div>
          </div>
          <div class="theme-section">
            <label>背景透明度: {{ Math.round(bgOpacity * 100) }}%</label>
            <input type="range" v-model.number="bgOpacity" min="0" max="1" step="0.05">
          </div>
          <button class="reset-btn" @click="resetTheme">恢复默认</button>
        </div>
      </div>

      <EmojiPicker v-if="showEmojiPicker" @select="addEmoji" @close="closeEmojiPicker" />

      <UserMenu v-if="showMenu && selectedUser" :user="selectedUser" :position="menuPosition" @close="closeUserMenu"
        @view-profile="handleViewProfile" @add-friend="handleAddFriend" @block-user="handleBlockUser"
        @private-message="handlePrivateMessage" />

      <div class="user-profile-container" v-if="showUserProfile">
        <button class="close-btn" @click="showUserProfile = false">X</button>
        <UserProfile :user="profileUser" />
      </div>
      <PrivateMessage v-if="showPrivateMessage" :target-user="messageTarget" @close="showPrivateMessage = false" />

      <!-- Favorite Manager (background picker) -->
      <FavoriteManager v-if="showFavorites" :select-mode="true" @close="showFavorites = false"
        @select="onPickFavoriteBg" />
      <!-- Favorite Manager (management mode) -->
      <FavoriteManager v-if="showFavManager" :select-mode="false" @close="showFavManager = false" />
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import UserMenu from '../views/UserMenu.vue'
import EmojiPicker from '../views/EmojiPicker.vue'
import UserProfile from '../views/UserProfile.vue'
import PrivateMessage from '../views/PrivateMessage.vue'
import SystemMessages from '@/components/SystemMessages.vue'
import WorldChat from '@/components/WorldChat.vue'
import GroupChat from '@/components/GroupChat.vue'
import FavoriteManager from '@/components/FavoriteManager.vue'

const emit = defineEmits(['close'])

const activeTab = ref('world')
const showMenu = ref(false)
const selectedUser = ref(null)
const menuPosition = ref({ x: 0, y: 0 })
const showEmojiPicker = ref(false)
const showUserProfile = ref(false)
const showPrivateMessage = ref(false)
const profileUser = ref(null)
const messageTarget = ref(null)

// Theme state
const showThemePanel = ref(false)
const bgImage = ref(localStorage.getItem('chat_bg_image') || '')
const bgOpacity = ref(parseFloat(localStorage.getItem('chat_bg_opacity') || '0.85'))
const showFavorites = ref(false)
const showFavManager = ref(false)
const localBgInput = ref(null)

const presetBackgrounds = [
  { name: '图1', url: '/images/路人女主的养成方法 (1).jpg' },
  { name: '图2', url: '/images/路人女主的养成方法 (3).jpg' },
  { name: '图3', url: '/images/路人女主的养成方法 (7).jpg' },
  { name: '图4', url: '/images/路人女主的养成方法 (8).jpg' },
  { name: '图5', url: '/images/路人女主的养成方法 (9).jpg' },
  { name: '图6', url: '/images/路人女主的养成方法 (11).jpg' },
  { name: '图7', url: '/images/路人女主的养成方法 (12).jpg' },
  { name: '图8', url: '/images/路人女主的养成方法 (13).jpg' },
  { name: '图9', url: '/images/路人女主的养成方法 (14).jpg' },
  { name: '图10', url: '/images/路人女主的养成方法 (15).jpg' },
  { name: '图11', url: '/images/路人女主的养成方法 (17).jpg' },
  { name: '图12', url: '/images/路人女主的养成方法 (19).jpg' },
  { name: '图13', url: '/images/路人女主的养成方法 (20).jpg' }
]

const selectBg = (url) => {
  bgImage.value = url
  localStorage.setItem('chat_bg_image', url)
}

const onPickFavoriteBg = (imageUrl) => {
  if (imageUrl) {
    bgImage.value = imageUrl
    localStorage.setItem('chat_bg_image', imageUrl)
  }
  showFavorites.value = false
}

const onPickLocalBg = (event) => {
  const file = event.target.files?.[0]
  if (!file) return
  const reader = new FileReader()
  reader.onload = (e) => {
    const dataUrl = e.target?.result
    if (dataUrl) {
      bgImage.value = dataUrl
      localStorage.setItem('chat_bg_image', dataUrl)
    }
  }
  reader.readAsDataURL(file)
}

const resetTheme = () => {
  bgImage.value = ''
  bgOpacity.value = 0.85
  localStorage.removeItem('chat_bg_image')
  localStorage.removeItem('chat_bg_opacity')
}

watch(bgOpacity, (val) => {
  localStorage.setItem('chat_bg_opacity', val)
})

const tabs = [
  { id: 'system', name: '系统' },
  { id: 'world', name: '世界' },
  { id: 'group', name: '群聊' }
]

const closeUserMenu = () => { showMenu.value = false; selectedUser.value = null }
const closeEmojiPicker = () => { showEmojiPicker.value = false }
const addEmoji = (emoji) => { closeEmojiPicker(); navigator.clipboard?.writeText(emoji) }
const handleViewProfile = (user) => { profileUser.value = user; showUserProfile.value = true }
const handleAddFriend = (user) => {}
const handleBlockUser = (user) => {}
const handlePrivateMessage = (user) => { messageTarget.value = user; showPrivateMessage.value = true }
</script>

<style scoped>
.chat-window {
  position: fixed;
  left: 50%;
  transform: translateX(-50%);
  bottom: 50px;
  width: 1200px;
  height: 800px;
  background: rgba(255, 240, 245, 0.9);
  border-radius: 15px 15px 0 0;
  box-shadow: 0 0 40px rgba(241, 27, 188, 0.7);
  z-index: 999;
  transition: all 0.3s ease;
}
.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 15px;
  background: linear-gradient(135deg, #fa94c3 0%, #50b9b4 100%);
  color: white;
  border-radius: 15px 15px 0 0;
  user-select: none;
}
.chat-tabs { display: flex; gap: 10px; }
.chat-tabs button {
  background: none; border: none; color: white; padding: 5px 10px;
  cursor: pointer; border-radius: 4px; font-size: 14px;
}
.chat-tabs button.active { background: rgba(255,255,255,0.3); }

.header-actions { display: flex; align-items: center; gap: 8px; }
.theme-toggle-btn {
  background: none; border: none; font-size: 18px; cursor: pointer;
  padding: 4px 8px; border-radius: 6px; transition: background 0.2s;
}
.theme-toggle-btn:hover { background: rgba(255,255,255,0.2); }
.chat-close-btn {
  background: none; border: none; font-size: 18px; cursor: pointer;
  padding: 4px 8px; border-radius: 6px; transition: background 0.2s;
}
.chat-close-btn:hover { background: rgba(255,255,255,0.2); }

.chat-content {
  height: calc(100% - 44px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  position: relative;
}

/* Theme panel */
.theme-panel-overlay { position: absolute; inset: 0; background: rgba(0,0,0,0.3); z-index: 2000; display: flex; justify-content: flex-end; }
.theme-panel {
  width: 360px; background: rgb(125, 111, 128); height: 100%; overflow-y: auto;
  padding: 20px; opacity: 0.8; box-shadow: -8px -8px 10px rgba(241, 64, 233, 0.8); transition: opacity 0.3s;
}
.theme-panel-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.theme-panel-header h3 { margin: 0; color: #f1177d; }
.close-btn { background: none; border: none; font-size: 28px; cursor: pointer; color: #0ae7dc; }
.theme-section { margin-bottom: 18px; }
.theme-section label { display: block; font-size: 13px; color: #23dfcf; margin-bottom: 6px; font-weight: 500; }
.theme-section input[type="range"] { width: 100%; }
.theme-section input[type="text"] { width: 100%; padding: 6px 10px; border: 1px solid #e436b0; border-radius: 6px; font-size: 13px; box-sizing: border-box; }

.bg-presets { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; }
.bg-preset { cursor: pointer; text-align: center; border-radius: 8px; padding: 6px; border: 2px solid transparent; transition: border 0.2s; }
.bg-preset.active { border-color: #ff69b4; }
.bg-preset img { width: 60px; height: 40px; object-fit: cover; border-radius: 4px; margin-bottom: 2px; }
.bg-preset span { font-size: 13px; color: #df4bad; display: block; }
.no-bg { width: 60px; height: 40px; background: #f0f0f0; border-radius: 4px; display: flex; align-items: center; justify-content: center; font-size: 12px; color: #999; }
.current-bg-display { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.current-bg-preview { width: 80px; height: 50px; object-fit: cover; border-radius: 6px; border: 2px solid #ffcce0; }
.current-bg-label { font-size: 11px; color: #4caf50; font-weight: bold; }
.bg-actions { display: flex; gap: 8px; }
.favorites-btn { padding: 8px 16px; background: linear-gradient(135deg, #fa94c3, #50b9b4); color: white; border: none; border-radius: 6px; cursor: pointer; font-size: 13px; flex: 1; }
.local-bg-btn { padding: 8px 16px; background: #667eea; color: white; border: none; border-radius: 6px; cursor: pointer; font-size: 13px; flex: 1; }
.local-bg-btn:hover { background: #5a6fd6; }
.scope-options label { font-size: 12px; font-weight: normal; }
.reset-btn { padding: 6px 16px; background: #24df88; border: 1px solid #ddd; border-radius: 6px; cursor: pointer; font-size: 13px; margin-top: 8px; }

.user-profile-container {
  position: absolute;
  left: 50%; top: 50%;
  width: 700px; height: auto;
  transform: translate(-50%, -50%);
  background: rgba(255,255,255,0.9);
  padding: 20px; border-radius: 10px;
  box-shadow: 0 0 10px rgba(0,0,0,0.3);
  z-index: 1000;
}
.user-profile-container .close-btn {
  position: absolute; top: 10px; right: 10px;
  font-size: 20px; background: none; border: none;
  border-radius: 50%; color: #ff69b4; cursor: pointer;
}
.user-profile-container .close-btn:hover { color: #17dae0; }

/* ========== 响应式：平板 (768-1024px) ========== */
@media (max-width: 1024px) {
  .chat-window {
    width: 96vw;
    height: 82vh;
    bottom: 30px;
    border-radius: 12px 12px 0 0;
  }
  .chat-header {
    border-radius: 12px 12px 0 0;
    padding: 8px 12px;
  }
  .chat-content { height: calc(100% - 40px); }
  .chat-tabs button { font-size: 12px; padding: 4px 8px; }
  .chat-tabs { gap: 6px; }
  .theme-panel { width: 280px; }
  .bg-presets { grid-template-columns: repeat(3, 1fr); }
  .user-profile-container { width: 90vw; }
}

/* ========== 响应式：手机 (<768px) ========== */
@media (max-width: 768px) {
  .chat-window {
    width: 100vw;
    height: 75vh;
    bottom: 0;
    border-radius: 10px 10px 0 0;
  }
  .chat-header {
    border-radius: 10px 10px 0 0;
    padding: 6px 10px;
  }
  .chat-content { height: calc(100% - 36px); }
  .chat-tabs button { font-size: 11px; padding: 3px 6px; }
  .chat-tabs { gap: 4px; }
  .header-actions { gap: 4px; }
  .theme-toggle-btn, .chat-close-btn { font-size: 15px; padding: 3px 6px; }
  .theme-panel { width: 240px; padding: 14px; }
  .bg-presets { grid-template-columns: repeat(3, 1fr); gap: 6px; }
  .bg-preset img { width: 50px; height: 34px; }
  .user-profile-container { width: 94vw; padding: 14px; }
}
</style>
