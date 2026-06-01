<template>
  <div class="fav-picker" v-if="visible">
    <div class="fav-picker-inner">
      <!-- Tabs: favorites list + folder nav -->
      <div class="fav-picker-sidebar">
        <div class="fp-folder-item" :class="{ active: currentFolderId === null }"
          @click="currentFolderId = null; loadFavorites()">
          <span>⭐ 默认收藏夹</span>
        </div>
        <div v-for="f in folders" :key="f.id" class="fp-folder-item"
          :class="{ active: currentFolderId === f.id }"
          @click="currentFolderId = f.id; loadFavorites()">
          <span>📁 {{ f.folderName }}</span>
          <span class="fp-count">{{ f.favoriteCount || 0 }}</span>
        </div>
      </div>
      <div class="fav-picker-grid">
        <div v-if="loading" class="fp-loading">加载中...</div>
        <div v-else-if="favorites.length === 0" class="fp-empty">暂无收藏</div>
        <div v-else class="fp-items">
          <div v-for="fav in favorites" :key="fav.id" class="fp-item"
            @click="selectFav(fav)">
            <video v-if="isVideoFile(fav)"
              :src="fav.mediaFilePath || fav.imageUrl || fav.mediaThumbPath || ''"
              class="fp-img" autoplay muted loop playsinline />
            <img v-else
              :src="fav.mediaThumbPath || fav.mediaFilePath || fav.imageUrl || '/default-avatar.png'"
              class="fp-img" />
            <div class="fp-name">{{ fav.mediaFilename || '未命名' }}</div>
            <div class="fp-type">{{ fav.mediaType === 'video' ? '🎬' : '🖼️' }}</div>
          </div>
        </div>
        <div class="fp-pagination" v-if="totalPages > 1">
          <button :disabled="page === 1" @click="page--; loadFavorites()">‹</button>
          <span>{{ page }}/{{ totalPages }}</span>
          <button :disabled="page >= totalPages" @click="page++; loadFavorites()">›</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import * as favoriteApi from '@/api/favoriteApi'

const props = defineProps({
  visible: { type: Boolean, default: false }
})
const emit = defineEmits(['select', 'close'])

const folders = ref([])
const favorites = ref([])
const currentFolderId = ref(null)
const loading = ref(false)
const page = ref(1)
const totalPages = ref(1)
const pageSize = 24

const loadFolders = async () => {
  try {
    const res = await favoriteApi.getFolders()
    if (res.code === 0) folders.value = res.data || []
  } catch (_) {}
}

const loadFavorites = async () => {
  loading.value = true
  try {
    const params = { pageNum: page.value, pageSize }
    if (currentFolderId.value) params.folderId = currentFolderId.value
    const res = await favoriteApi.getFavorites(params)
    if (res.code === 0) {
      favorites.value = res.data?.items || res.data || []
      totalPages.value = Math.ceil((res.data?.total || favorites.value.length) / pageSize) || 1
    }
  } catch (_) {}
  loading.value = false
}

const isVideoFile = (fav) => {
  if (fav.mediaType === 'video') return true
  const url = fav.mediaFilePath || fav.mediaThumbPath || fav.imageUrl || fav.mediaUrl || ''
  return /\.(mp4|webm|mov|avi|mkv)$/i.test(url)
}

const selectFav = (fav) => {
  emit('select', {
    id: fav.id,
    url: fav.mediaFilePath || fav.mediaThumbPath,
    thumbnail: fav.mediaThumbPath || fav.mediaFilePath,
    name: fav.mediaFilename || '收藏图片',
    type: fav.mediaType || 'image',
    imageUrl: fav.mediaFilePath || fav.mediaThumbPath || fav.mediaUrl || ''
  })
  emit('close')
}

onMounted(async () => {
  await loadFolders()
  await loadFavorites()
})

watch(() => props.visible, (v) => { if (v) { loadFolders(); loadFavorites() } })
</script>

<style scoped>
.fav-picker { position: absolute; top: 10px; left: 0; z-index: 1000; margin-bottom: 4px; }
.fav-picker-inner { display: flex; width: 480px; height: 400px; background: white; border: 1px solid #e0e0e0; border-radius: 12px; box-shadow: 0 8px 30px rgba(0,0,0,0.15); overflow: hidden; }
.fav-picker-sidebar { width: 130px; height: 100%; border-right: 1px solid #f0f0f0; padding: 8px; overflow-y: auto; flex-shrink: 0; }
.fp-folder-item { padding: 6px 8px; cursor: pointer; border-radius: 6px; font-size: 12px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 2px; }
.fp-folder-item:hover { background: #fff0f5; }
.fp-folder-item.active { background: rgba(80,185,180,0.15); color: #f1177d; font-weight: 500; }
.fp-count { font-size: 10px; color: #999; background: #f0f0f0; padding: 0 4px; border-radius: 6px; }
.fav-picker-grid { flex: 1; padding: 8px; overflow-y: auto; height: 100%; }
.fp-loading, .fp-empty { text-align: center; padding: 60px 20px; color: #999; font-size: 13px; }
.fp-items { display: grid; grid-template-columns: repeat(4, 1fr); gap: 6px; }
.fp-item { border-radius: 8px; overflow: hidden; cursor: pointer; border: 2px solid transparent; transition: all 0.2s; background: #fafafa; }
.fp-item:hover { border-color: #ff69b4; transform: translateY(-2px); }
.fp-img { width: 100%; height: 70px; object-fit: cover; display: block; }
.fp-name { font-size: 10px; padding: 2px 4px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.fp-type { font-size: 10px; padding: 0 4px 2px; color: #999; }
.fp-pagination { display: flex; justify-content: center; gap: 8px; margin-top: 8px; font-size: 11px; }
.fp-pagination button { padding: 2px 8px; border: 1px solid #ddd; border-radius: 4px; background: white; cursor: pointer; }
.fp-pagination button:disabled { opacity: 0.4; }
</style>
