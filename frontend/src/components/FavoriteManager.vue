<template>
  <div class="fav-manager-overlay" @click.self="$emit('close')">
    <div class="fav-manager">
      <div class="fav-header">
        <h3>{{ selectMode ? '选择背景图片' : '收藏管理' }}</h3>
        <button class="close-btn" @click="$emit('close')">&times;</button>
      </div>

      <div class="fav-body">
        <!-- Left: Folders sidebar -->
        <div class="fav-sidebar">
          <div class="folder-list">
            <div class="folder-item" :class="{ active: currentFolderId === null && !showAllFavs }"
              @click="showAllFavs = false; currentFolderId = null; page = 1; loadFavorites()">
              <span>📁 默认收藏夹</span>
              <span class="count">{{ unfolderCount }}</span>
            </div>
            <div class="folder-item" :class="{ active: showAllFavs }"
              @click="showAllFavs = true; currentFolderId = null">
              <span>📂 我的收藏夹</span>
            </div>
            <div v-if="showAllFavs" class="sub-folders">
              <div v-for="f in folders" :key="f.id" class="folder-item sub"
                :class="{ active: currentFolderId === f.id && !showAllFavs }"
                @click="showAllFavs = false; currentFolderId = f.id; page = 1; clearSelection(); loadFavorites()"
                @contextmenu.prevent="openFolderContext($event, f)">
                <span class="folder-name-text">{{ f.folderName }}</span>
                <span class="count">{{ f.favoriteCount || 0 }}</span>
                <span class="folder-actions" @click.stop>
                  <button class="fol-act-btn" @click="editFolderInline(f)" title="编辑名称">✎</button>
                  <button class="fol-act-btn danger" @click="deleteFolderInline(f)" title="删除">✕</button>
                </span>
              </div>
            </div>
          </div>
          <button class="new-folder-btn" @click="openCreateFolder">+ 新建收藏夹</button>

          <!-- Selected folder info -->
          <div v-if="selectedFolder && currentFolderId" class="folder-info-panel">
            <div class="fi-name">📁 {{ selectedFolder.folderName }}</div>
            <div class="fi-desc">{{ selectedFolder.description || '暂无描述' }}</div>
            <div class="fi-meta">创建于 {{ formatDate(selectedFolder.createTime) }}</div>
          </div>

          <!-- Folder right-click context menu -->
          <div v-if="contextMenu.visible" class="context-menu"
            :style="{ position: 'fixed', top: contextMenu.y + 'px', left: contextMenu.x + 'px' }">
            <div class="ctx-item" @click="editFolderStart">✎ 编辑收藏夹</div>
            <div class="ctx-item danger" @click="deleteFolderStart">✕ 删除收藏夹</div>
          </div>
        </div>

        <!-- Right: Favorites grid -->
        <div class="fav-content">
          <!-- Management toolbar -->
          <div v-if="!selectMode" class="manage-bar">
            <button class="manage-toggle-btn" @click="editMode = !editMode; clearSelection()">
              {{ editMode ? '取消操作' : '✎ 管理收藏' }}
            </button>
            <template v-if="editMode">
              <label class="select-all">
                <input type="checkbox" :checked="isAllSelected" @change="toggleSelectAll">
                <span>全选</span>
              </label>
              <span v-if="selectedIds.length > 0" class="sel-count">已选 {{ selectedIds.length }} 项</span>
              <button class="edit-btn" @click="openBatchMoveDialog" :disabled="selectedIds.length === 0">
                📁 {{ currentFolderId ? '移动到其他收藏夹' : '加入收藏夹' }}
              </button>
              <button v-if="currentFolderId" class="edit-btn" @click="batchRemoveFromFolder" :disabled="selectedIds.length === 0">
                ↩ 移出收藏夹
              </button>
              <button class="edit-btn danger" @click="batchUnfavorite" :disabled="selectedIds.length === 0">
                ⭐ 取消收藏
              </button>
            </template>
          </div>

          <div v-if="selectMode" class="select-hint">点击图片设置为背景</div>

          <div v-if="loading" class="loading-text">加载中...</div>

          <div v-else-if="favorites.length === 0" class="empty-text">
            {{ currentFolderId ? '该收藏夹暂无内容' : '暂无收藏' }}
          </div>

          <div v-else class="fav-grid">
            <div v-for="fav in favorites" :key="fav.id" class="fav-card"
              :class="{ selected: isSelected(fav.id) }"
              @click="editMode ? toggleItem(fav.id) : (selectMode ? selectBg(fav) : null)">
              <div v-if="editMode && !selectMode" class="fav-check" :class="{ checked: isSelected(fav.id) }"
                @click.stop="toggleItem(fav.id)">
                <span v-if="isSelected(fav.id)">✓</span>
              </div>
              <video v-if="isVideoFile(fav)"
                :src="fav.mediaFilePath || fav.imageUrl || fav.mediaThumbPath || ''"
                class="fav-img" autoplay muted loop playsinline />
              <img v-else :src="fav.mediaThumbPath || fav.mediaFilePath || fav.imageUrl || '/default-avatar.png'" class="fav-img" />
              <div class="fav-card-info">
                <div class="fav-name">{{ fav.mediaFilename || '未命名' }}</div>
                <div class="fav-meta">
                  <span class="fav-type">{{ fav.mediaType === 'video' ? '🎬' : '🖼️' }}</span>
                  <span v-if="!currentFolderId && fav.folderName" class="fav-folder-tag">{{ fav.folderName }}</span>
                </div>
              </div>
              <div v-if="!editMode && !selectMode" class="fav-actions" @click.stop>
                <button v-if="!currentFolderId && folders.length > 0" @click="openSingleMoveDialog(fav)"
                  class="fav-act-btn" title="移入收藏夹">📁</button>
                <button v-if="currentFolderId" @click="removeFromCurrent(fav.id)"
                  class="fav-act-btn" title="移出收藏夹">↩</button>
                <button @click="deleteFav(fav.id)" class="fav-act-btn unfav" title="取消收藏">⭐</button>
              </div>
            </div>
          </div>

          <div v-if="totalPages > 1" class="pagination">
            <button :disabled="page === 1" @click="page--; clearSelection(); loadFavorites()">上一页</button>
            <span>{{ page }} / {{ totalPages }}</span>
            <button :disabled="page >= totalPages" @click="page++; clearSelection(); loadFavorites()">下一页</button>
          </div>
        </div>
      </div>

      <!-- Create / Edit folder dialog -->
      <div v-if="showFolderForm" class="dialog-overlay" @click.self="closeFolderForm">
        <div class="dialog-box">
          <h4>{{ editingFolderId ? '编辑收藏夹' : '新建收藏夹' }}</h4>
          <input v-model="folderFormName" placeholder="收藏夹名称" maxlength="50">
          <input v-model="folderFormDesc" placeholder="描述（可选）" maxlength="200">
          <div class="dialog-actions">
            <button @click="closeFolderForm">取消</button>
            <button @click="submitFolderForm" :disabled="!folderFormName.trim()">
              {{ editingFolderId ? '保存' : '创建' }}
            </button>
          </div>
        </div>
      </div>

      <!-- Move-to-folder dialog (single + batch) -->
      <div v-if="showMoveDialog" class="dialog-overlay" @click.self="closeMoveDialog">
        <div class="dialog-box">
          <h4>{{ moveDialogTitle }}</h4>
          <div class="folder-options">
            <div v-for="f in folders" :key="f.id" class="move-option"
              @click="moveDialogIsBatch ? doBatchMove(f.id) : doSingleMove(f.id)">
              📁 {{ f.folderName }}
            </div>
            <div v-if="folders.length === 0" class="move-option empty">暂无收藏夹，请先创建</div>
          </div>
          <button @click="closeMoveDialog" class="cancel-link">取消</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as favoriteApi from '@/api/favoriteApi'

const props = defineProps({
  selectMode: { type: Boolean, default: false },
  visible: { type: Boolean, default: false }
})
const emit = defineEmits(['close', 'select'])

// ── Core state ──
const editMode = ref(false)
const folders = ref([])
const favorites = ref([])
const currentFolderId = ref(null)
const showAllFavs = ref(false)
const unfolderCount = ref(0)

const selectedFolder = computed(() =>
  currentFolderId.value ? folders.value.find(f => f.id === currentFolderId.value) : null
)

const formatDate = (d) => {
  if (!d) return ''
  const s = typeof d === 'string' ? d.replace('T', ' ').substring(0, 19) : ''
  return s || ''
}
const loading = ref(false)
const page = ref(1)
const totalPages = ref(1)
const pageSize = 20

// ── Selection ──
const selectedIds = ref([])
const isAllSelected = computed(() =>
  favorites.value.length > 0 && selectedIds.value.length === favorites.value.length
)
const isSelected = (id) => selectedIds.value.includes(id)
const toggleItem = (id) => {
  const idx = selectedIds.value.indexOf(id)
  if (idx > -1) selectedIds.value.splice(idx, 1)
  else selectedIds.value.push(id)
}
const toggleSelectAll = () => {
  if (isAllSelected.value) selectedIds.value = []
  else selectedIds.value = favorites.value.map(f => f.id)
}
const clearSelection = () => { selectedIds.value = [] }

// ── Folder context menu ──
const contextMenu = ref({ visible: false, x: 0, y: 0, folder: null })
const openFolderContext = (event, folder) => {
  const x = Math.min(event.clientX, window.innerWidth - 160)
  const y = Math.min(event.clientY, window.innerHeight - 120)
  contextMenu.value = { visible: true, x, y, folder }
  setTimeout(() => document.addEventListener('click', closeContextMenu, { once: true }), 0)
}
const closeContextMenu = () => { contextMenu.value.visible = false }

// ── Folder form (create + edit) ──
const showFolderForm = ref(false)
const editingFolderId = ref(null)
const folderFormName = ref('')
const folderFormDesc = ref('')

const openCreateFolder = () => {
  editingFolderId.value = null
  folderFormName.value = ''
  folderFormDesc.value = ''
  showFolderForm.value = true
}

const editFolderStart = () => {
  const f = contextMenu.value.folder
  if (!f) return
  editingFolderId.value = f.id
  folderFormName.value = f.folderName || ''
  folderFormDesc.value = f.description || ''
  showFolderForm.value = true
  contextMenu.value.visible = false
}

const closeFolderForm = () => {
  showFolderForm.value = false
  editingFolderId.value = null
}

const submitFolderForm = async () => {
  if (!folderFormName.value.trim()) return
  try {
    let res
    if (editingFolderId.value) {
      res = await favoriteApi.updateFolder(editingFolderId.value, {
        folderName: folderFormName.value.trim(),
        description: folderFormDesc.value
      })
    } else {
      res = await favoriteApi.createFolder({
        folderName: folderFormName.value.trim(),
        description: folderFormDesc.value
      })
    }
    if (res.code === 0) {
      ElMessage.success(editingFolderId.value ? '收藏夹已更新' : '收藏夹已创建')
      closeFolderForm()
      await loadFolders()
    } else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error('操作失败') }
}

const editFolderInline = (f) => {
  editingFolderId.value = f.id
  folderFormName.value = f.folderName || ''
  folderFormDesc.value = f.description || ''
  showFolderForm.value = true
}

const doDeleteFolder = async (f) => {
  try {
    await ElMessageBox.confirm(`确定删除收藏夹「${f.folderName}」吗？收藏夹内的文件将移回"我的收藏"。`, '提示', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    const res = await favoriteApi.deleteFolder(f.id)
    if (res.code === 0) {
      ElMessage.success('收藏夹已删除')
      if (currentFolderId.value === f.id) { currentFolderId.value = null }
      await loadFolders()
      await loadFavorites()
    } else ElMessage.error(res.msg || '删除失败')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const deleteFolderInline = (f) => doDeleteFolder(f)

const deleteFolderStart = async () => {
  const f = contextMenu.value.folder
  if (!f) return
  contextMenu.value.visible = false
  await doDeleteFolder(f)
}

// ── Move dialog (single + batch, cleanly separated) ──
const showMoveDialog = ref(false)
const moveDialogIsBatch = ref(false)
const moveTargetId = ref(null)
const moveDialogTitle = computed(() =>
  moveDialogIsBatch.value ? `移动 ${selectedIds.value.length} 项到...` : '移动到收藏夹'
)

const openSingleMoveDialog = (fav) => {
  moveTargetId.value = fav.id
  moveDialogIsBatch.value = false
  showMoveDialog.value = true
}

const openBatchMoveDialog = () => {
  moveDialogIsBatch.value = true
  showMoveDialog.value = true
}

const closeMoveDialog = () => {
  showMoveDialog.value = false
  moveDialogIsBatch.value = false
  moveTargetId.value = null
}

// ── Data loading ──
const loadFolders = async () => {
  try {
    const res = await favoriteApi.getFolders()
    if (res.code === 0) folders.value = res.data || []
  } catch (e) { console.error('加载收藏夹失败', e) }
}

const loadFavorites = async (forceRefresh = false) => {
  loading.value = true
  try {
    const params = { pageNum: page.value, pageSize, _t: forceRefresh ? Date.now() : undefined }
    if (currentFolderId.value) params.folderId = currentFolderId.value
    const res = await favoriteApi.getFavorites(params)
    if (res.code === 0) {
      favorites.value = Array.isArray(res.data?.items) ? res.data.items : []
      totalPages.value = Math.ceil((favorites.value.length) / pageSize) || 1
    }
    if (!currentFolderId.value) {
      unfolderCount.value =favorites.value.length
    }
  } catch (e) { console.error('加载收藏失败', e) }
  loading.value = false
}

const refreshAll = async () => {
  page.value = 1
  await Promise.all([loadFolders(), loadFavorites(true)])
}

// ── Single-item operations ──
const doSingleMove = async (folderId) => {
  try {
    const res = await favoriteApi.moveFavorite(moveTargetId.value, { folderId })
    if (res.code === 0) {
      ElMessage.success('已移动')
      closeMoveDialog()
      await refreshAll()
    } else ElMessage.error(res.msg || '移动失败')
  } catch (e) { ElMessage.error('移动失败') }
}

const removeFromCurrent = async (favId) => {
  try {
    const res = await favoriteApi.removeFromFolder(favId)
    if (res.code === 0) {
      ElMessage.success('已移出收藏夹')
      await refreshAll()
    } else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error('操作失败') }
}

const deleteFav = async (favId) => {
  try {
    await ElMessageBox.confirm('确定取消收藏吗？', '提示', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    const res = await favoriteApi.deleteFavorite(favId)
    if (res.code === 0) {
      ElMessage.success('已取消收藏')
      selectedIds.value = selectedIds.value.filter(id => id !== favId)
      await refreshAll()
    } else ElMessage.error(res.msg || '操作失败')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

// ── Batch operations ──
const doBatchMove = async (folderId) => {
  try {
    const res = await favoriteApi.batchMoveFavorites({ ids: [...selectedIds.value], folderId })
    if (res.code === 0) {
      ElMessage.success(`已将 ${selectedIds.value.length} 项移入收藏夹`)
      closeMoveDialog()
      clearSelection()
      await refreshAll()
    } else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error('操作失败') }
}

const batchRemoveFromFolder = async () => {
  try {
    const res = await favoriteApi.batchRemoveFromFolder([...selectedIds.value])
    if (res.code === 0) {
      ElMessage.success(`已将 ${selectedIds.value.length} 项移出收藏夹`)
      clearSelection()
      await refreshAll()
    } else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error('操作失败') }
}

const batchUnfavorite = async () => {
  try {
    await ElMessageBox.confirm(`确定取消收藏这 ${selectedIds.value.length} 项吗？`, '提示', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    const res = await favoriteApi.batchDeleteFavorites([...selectedIds.value])
    if (res.code === 0) {
      ElMessage.success(`已取消收藏 ${selectedIds.value.length} 项`)
      clearSelection()
      await refreshAll()
    } else ElMessage.error(res.msg || '操作失败')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

// ── Select mode ──
const isVideoFile = (fav) => {
  if (fav.mediaType === 'video') return true
  const url = fav.mediaFilePath || fav.mediaThumbPath || fav.imageUrl || fav.mediaUrl || ''
  return /\.(mp4|webm|mov|avi|mkv)$/i.test(url)
}

const selectBg = (fav) => {
  const url = fav.mediaFilePath || fav.mediaThumbPath
  if (url) emit('select', url)
}

onMounted(async () => {
  await loadFolders()
  await loadFavorites()
})
</script>

<style scoped>
.fav-manager-overlay { position: absolute; inset: 0; background: rgba(0,0,0,0.3); z-index: 2500; display: flex; align-items: center; justify-content: center; }
.fav-manager { width: 800px; height: 550px; background: white; border-radius: 12px; display: flex; flex-direction: column; overflow: hidden; }
.fav-header { display: flex; justify-content: space-between; align-items: center; padding: 14px 20px; border-bottom: 1px solid #eee; }
.fav-header h3 { margin: 0; color: #f1177d; font-size: 16px; }
.close-btn { background: none; border: none; font-size: 20px; cursor: pointer; color: #999; }
.fav-body { display: flex; flex: 1; overflow: hidden; position: relative; }

.fav-sidebar { width: 200px; border-right: 1px solid #eee; padding: 10px; display: flex; flex-direction: column; overflow-y: auto; }
.folder-list { flex: 1; }
.folder-item { padding: 8px 10px; cursor: pointer; border-radius: 6px; display: flex; justify-content: space-between; font-size: 13px; user-select: none; }
.folder-item:hover { background: #fff0f5; }
.folder-item.active { background: rgba(80,185,180,0.15); color: #f1177d; font-weight: 500; }
.folder-item.sub { padding-left: 24px; font-size: 12px; }
.folder-name-text { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.folder-actions { display: flex; gap: 2px; opacity: 0; transition: opacity 0.15s; }
.folder-item:hover .folder-actions { opacity: 1; }
.fol-act-btn { width: 20px; height: 20px; border-radius: 50%; border: none; background: #f0f0f0; cursor: pointer; font-size: 10px; display: flex; align-items: center; justify-content: center; color: #666; transition: all 0.15s; }
.fol-act-btn:hover { background: #e8f8f7; color: #50b9b4; }
.fol-act-btn.danger:hover { background: #ffebee; color: #ff4757; }
.count { font-size: 11px; color: #999; background: #f0f0f0; padding: 0 6px; border-radius: 8px; }
.new-folder-btn { margin-top: 8px; padding: 8px; background: #fff0f5; border: 1px dashed #ff69b4; border-radius: 6px; color: #ff69b4; cursor: pointer; font-size: 12px; text-align: center; }

/* Folder info panel */
.folder-info-panel { margin-top: 8px; padding: 10px; background: #e8f8f7; border: 1px solid #b8e8e4; border-radius: 8px; }
.fi-name { font-size: 13px; font-weight: 600; color: #333; margin-bottom: 4px; }
.fi-desc { font-size: 11px; color: #666; line-height: 1.4; margin-bottom: 4px; word-break: break-word; }
.fi-meta { font-size: 10px; color: #999; }

/* Context menu */
.context-menu { z-index: 3000; background: white; border: 1px solid #e0e0e0; border-radius: 8px; box-shadow: 0 4px 16px rgba(0,0,0,0.12); padding: 4px 0; min-width: 140px; }
.ctx-item { padding: 8px 16px; cursor: pointer; font-size: 13px; }
.ctx-item:hover { background: #f5f5f5; }
.ctx-item.danger { color: #ff4757; }
.ctx-item.danger:hover { background: #ffebee; }

.fav-content { flex: 1; padding: 12px; overflow-y: auto; }
.select-hint { text-align: center; color: #f1177d; font-size: 13px; margin-bottom: 8px; padding: 4px; background: #fff0f5; border-radius: 4px; }
.loading-text, .empty-text { text-align: center; color: #999; padding: 40px; }

.manage-bar { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; margin-bottom: 10px; padding: 8px 10px; background: #fafafa; border: 1px solid #eee; border-radius: 8px; font-size: 12px; }
.manage-toggle-btn { padding: 4px 14px; border: 1px solid #50b9b4; border-radius: 14px; background: white; color: #50b9b4; cursor: pointer; font-size: 12px; font-weight: 500; white-space: nowrap; }
.manage-toggle-btn:hover { background: #e8f8f7; }
.select-all { display: flex; align-items: center; gap: 4px; cursor: pointer; color: #666; }
.select-all input { margin: 0; cursor: pointer; }
.sel-count { color: #50b9b4; font-weight: 600; }
.edit-btn { padding: 4px 10px; border: 1px solid #ddd; border-radius: 4px; background: white; cursor: pointer; font-size: 12px; }
.edit-btn:hover { background: #e8f8f7; }
.edit-btn:disabled { opacity: 0.4; cursor: not-allowed; }
.edit-btn.danger { color: #ff4757; border-color: #ffcdd2; }
.edit-btn.danger:hover { background: #ffebee; }

.fav-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; }
.fav-card { border: 2px solid transparent; border-radius: 8px; overflow: hidden; background: #fafafa; transition: all 0.2s; position: relative; }
.fav-card:hover { border-color: #ff69b4; transform: translateY(-2px); }
.fav-card.selected { border-color: #50b9b4; box-shadow: 0 0 6px rgba(80,185,180,0.3); }
.fav-check { position: absolute; top: 4px; left: 4px; width: 22px; height: 22px; border-radius: 4px; border: 2px solid #bbb; background: rgba(255,255,255,0.95); display: flex; align-items: center; justify-content: center; font-size: 13px; color: white; z-index: 2; cursor: pointer; transition: all 0.15s; }
.fav-check.checked { background: #50b9b4; border-color: #50b9b4; }
.fav-card:hover .fav-check { border-color: #50b9b4; }
.fav-img { width: 100%; height: 120px; object-fit: cover; }
.fav-card-info { padding: 6px 8px; }
.fav-name { font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.fav-meta { display: flex; gap: 4px; margin-top: 2px; font-size: 11px; }
.fav-folder-tag { color: #ff69b4; background: #fff0f5; padding: 0 4px; border-radius: 4px; }

.fav-actions { position: absolute; top: 4px; right: 4px; display: flex; gap: 2px; }
.fav-act-btn { width: 22px; height: 22px; border-radius: 50%; border: none; background: rgba(255,255,255,0.9); cursor: pointer; font-size: 11px; display: flex; align-items: center; justify-content: center; }
.fav-act-btn:hover { background: #f0f0f0; }
.fav-act-btn.unfav { color: #f0c040; font-size: 13px; }
.fav-act-btn.unfav:hover { background: #fff8e1; color: #e6a800; }

.pagination { display: flex; justify-content: center; align-items: center; gap: 10px; margin-top: 12px; font-size: 12px; }
.pagination button { padding: 4px 12px; border: 1px solid #ddd; border-radius: 4px; background: white; cursor: pointer; font-size: 12px; }
.pagination button:disabled { opacity: 0.4; cursor: not-allowed; }

.dialog-overlay { position: absolute; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 2600; }
.dialog-box { background: white; border-radius: 10px; padding: 20px; width: 300px; }
.dialog-box h4 { margin: 0 0 12px; color: #f1177d; }
.dialog-box input { width: 100%; padding: 8px; border: 1px solid #ddd; border-radius: 6px; margin-bottom: 8px; font-size: 13px; box-sizing: border-box; }
.dialog-actions { display: flex; gap: 8px; justify-content: flex-end; }
.dialog-actions button { padding: 6px 14px; border: none; border-radius: 6px; cursor: pointer; font-size: 13px; }
.dialog-actions button:first-child { background: #f5f5f5; }
.dialog-actions button:last-child { background: #ff69b4; color: white; }
.dialog-actions button:disabled { opacity: 0.5; }
.folder-options { max-height: 200px; overflow-y: auto; }
.move-option { padding: 10px; cursor: pointer; border-radius: 6px; font-size: 13px; }
.move-option:hover { background: #fff0f5; }
.move-option.empty { color: #999; cursor: default; }
.move-option.empty:hover { background: none; }
.cancel-link { display: block; width: 100%; padding: 8px; background: none; border: none; color: #999; cursor: pointer; margin-top: 8px; font-size: 12px; }
</style>
