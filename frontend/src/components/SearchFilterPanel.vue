<template>
  <div class="search-panel">
    <!-- 搜索输入区域 -->
    <div class="search-section">
      <div class="search-input-wrapper">
        <input
          ref="searchInput"
          v-model="searchText"
          type="text"
          :placeholder="`搜索${mediaSource === 'user_media' ? 'AI' : ''}作品标题、描述或分类...`"
          class="search-input"
          @input="onInput"
          @keyup.enter="handleSearch(searchText)"
          @focus="onFocus"
          @keydown.escape="showSuggestions = false"
          @keydown.down.prevent="moveSuggestionDown"
          @keydown.up.prevent="moveSuggestionUp"
        />
        <button v-if="searchText" class="clear-btn" @click="clearSearch">✕</button>
        <button class="search-btn" @click="handleSearch(searchText)">
          🔍 搜索
        </button>
      </div>

      <!-- 自动补全下拉 -->
      <div v-if="showSuggestions && suggestions.length > 0" class="suggestions-dropdown">
        <div
          v-for="(item, idx) in suggestions"
          :key="idx"
          class="suggestion-item"
          :class="{ active: idx === suggestionIndex }"
          @mousedown.prevent="selectSuggestion(item)"
        >
          <span class="sug-icon">🔍</span>
          <span>{{ item }}</span>
        </div>
      </div>
    </div>

    <!-- 搜索历史 -->
    <div v-if="history.length > 0" class="history-section">
      <div class="section-header">
        <span class="section-label">🕐 搜索历史</span>
        <button class="clear-history-btn" @click="clearHistory">清空</button>
      </div>
      <div class="tag-cloud">
        <span
          v-for="(item, idx) in history"
          :key="idx"
          class="history-tag"
          @click="handleSearch(item.keyword)"
        >{{ item.keyword }}</span>
      </div>
    </div>

    <!-- 筛选面板 -->
    <div class="filter-sections">
      <!-- 按标题首字母 A-Z -->
      <div class="filter-section">
        <div class="section-toggle" @click="toggleSection('alpha')">
          <span>📖 按标题首字母查找</span>
          <span class="toggle-icon" :class="{ open: openSections.alpha }">▼</span>
        </div>
        <div v-show="openSections.alpha" class="section-body">
          <div class="alpha-grid">
            <span
              v-for="letter in alphabet"
              :key="letter"
              class="alpha-tag"
              :class="{ active: activeAlpha === letter }"
              @click="handleAlphaClick(letter)"
            >{{ letter }}</span>
          </div>
        </div>
      </div>

      <!-- 作品出处 / 游戏动漫名 -->
      <div class="filter-section">
        <div class="section-toggle" @click="toggleSection('source')">
          <span>🎮 作品出处</span>
          <span class="toggle-icon" :class="{ open: openSections.source }">▼</span>
        </div>
        <div v-show="openSections.source" class="section-body">
          <div class="tag-cloud">
            <span
              v-for="item in sourceList"
              :key="item"
              class="filter-tag source-tag"
              :class="{ active: activeSource === item }"
              @click="handleSourceClick(item)"
            >{{ item }}</span>
          </div>
        </div>
      </div>

      <!-- 角色名称 -->
      <div class="filter-section">
        <div class="section-toggle" @click="toggleSection('character')">
          <span>👤 角色名称</span>
          <span class="toggle-icon" :class="{ open: openSections.character }">▼</span>
        </div>
        <div v-show="openSections.character" class="section-body">
          <div class="tag-cloud">
            <span
              v-for="item in characterList"
              :key="item"
              class="filter-tag character-tag"
              :class="{ active: activeCharacter === item }"
              @click="handleCharacterClick(item)"
            >{{ item }}</span>
          </div>
        </div>
      </div>

      <!-- 作品分类 -->
      <div class="filter-section">
        <div class="section-toggle" @click="toggleSection('category')">
          <span>🏷️ 作品分类</span>
          <span class="toggle-icon" :class="{ open: openSections.category }">▼</span>
        </div>
        <div v-show="openSections.category" class="section-body">
          <div class="tag-cloud">
            <span
              v-for="item in categoryList"
              :key="item"
              class="filter-tag category-tag"
              :class="{ active: activeCategory === item }"
              @click="handleCategoryClick(item)"
            >{{ item }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { suggestMediaByEs } from '@/api/esSearch'
import { getSearchHistory, saveSearchHistory, clearSearchHistory } from '@/api/searchHistory'
import { ElMessage } from 'element-plus'

const props = defineProps({
  mediaSource: { type: String, default: 'user_media' }
})

const emit = defineEmits(['search'])

// 字母表
const alphabet = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.split('')

// 作品出处（硬编码）
const sourceList = [
  '英雄联盟', '原神', '鸣潮', '最终幻想',
  '路人女主的养成方法', '崩坏星穹铁道', '明日方舟', '碧蓝航线',
  '赛博朋克2077', '艾尔登法环', '黑神话悟空', '尼尔机械纪元',
  '女神异闻录5', 'FGO', '东方Project', '进击的巨人', '鬼灭之刃',
  '咒术回战', '间谍过家家', '葬送的芙莉莲', '我推的孩子',
  '刀剑神域', '约会大作战', '为美好的世界献上祝福', '无职转生',
  '紫罗兰永恒花园', '吹响吧上低音号', '轻音少女', '孤独摇滚'
]

// 角色名称（硬编码）
const characterList = [
  '加藤惠', '蒂法', '八重神子', '雷电将军', '甘雨',
  '钟离', '刻晴', '芙宁娜', '胡桃', '神里绫华',
  '可莉', '纳西妲', '温迪', '魈', '夜兰',
  '妮露', '艾尔海森', '达达利亚', '优菈', '阿贝多',
  '万叶', '心海', '宵宫', '绫人', '赛诺',
  '迪希雅', '2B', 'A2', '初音未来', '洛天依',
  '惠惠', '阿库娅', '蕾姆', '爱蜜莉雅', 'Saber',
  '远坂凛', '间桐樱', '玛奇玛', '帕瓦', '五条悟',
  '虎杖悠仁', '乙骨忧太', '炭治郎', '祢豆子', '艾莉丝'
]

// 分类列表
const categoryList = [
  '二次元', '游戏相关', '生活随拍', '自然风景', '人像摄影',
  '艺术画', '萌宠', '美食', '旅行', '运动',
  '科技', '音乐', '工作相关', '其他'
]

// 状态
const searchText = ref('')
const suggestions = ref([])
const showSuggestions = ref(false)
const suggestionIndex = ref(-1)
const history = ref([])
const openSections = reactive({
  alpha: true,
  source: false,
  character: false,
  category: false
})
const activeAlpha = ref('')
const activeSource = ref('')
const activeCharacter = ref('')
const activeCategory = ref('')
const searchInput = ref(null)

let debounceTimer = null
let requestSeq = 0  // 防止竞态条件

// 初始化：加载搜索历史
onMounted(async () => {
  try {
    const res = await getSearchHistory()
    if (res.code === 0) {
      history.value = res.data || []
    }
  } catch (_) { /* 静默失败 */ }
})

// 输入处理（防抖 300ms）
const onInput = () => {
  showSuggestions.value = true
  suggestionIndex.value = -1

  if (debounceTimer) clearTimeout(debounceTimer)
  if (!searchText.value.trim()) {
    suggestions.value = []
    return
  }

  const seq = ++requestSeq
  debounceTimer = setTimeout(async () => {
    try {
      const res = await suggestMediaByEs({
        keyword: searchText.value.trim(),
        mediaSource: props.mediaSource,
        limit: 8
      })
      // 防止竞态：丢弃过时请求的结果
      if (seq !== requestSeq) return
      if (res.code === 0 && res.data) {
        suggestions.value = res.data
      }
    } catch (_) {
      if (seq !== requestSeq) return
      suggestions.value = []
    }
  }, 300)
}

const onFocus = () => {
  if (suggestions.value.length > 0) {
    showSuggestions.value = true
  }
}

const moveSuggestionDown = () => {
  if (suggestions.value.length === 0) return
  suggestionIndex.value = (suggestionIndex.value + 1) % suggestions.value.length
}

const moveSuggestionUp = () => {
  if (suggestions.value.length === 0) return
  suggestionIndex.value = suggestionIndex.value <= 0
    ? suggestions.value.length - 1
    : suggestionIndex.value - 1
}

const selectSuggestion = (item) => {
  showSuggestions.value = false
  handleSearch(item)
}

// 搜索触发（输入框回车/点击搜索按钮）
const handleSearch = async (keyword) => {
  if (!keyword || !keyword.trim()) return
  const kw = keyword.trim()
  showSuggestions.value = false
  searchText.value = kw

  // 重置所有激活状态
  activeAlpha.value = ''
  activeSource.value = ''
  activeCharacter.value = ''
  activeCategory.value = ''

  doSearch(kw, null)
}

const clearSearch = () => {
  searchText.value = ''
  suggestions.value = []
  showSuggestions.value = false
  activeAlpha.value = ''
  activeSource.value = ''
  activeCharacter.value = ''
  activeCategory.value = ''
  emit('search', { keyword: '', category: null })
}

const clearHistory = async () => {
  try {
    await clearSearchHistory()
    history.value = []
    ElMessage.success('搜索历史已清空')
  } catch (_) {
    ElMessage.error('清空失败')
  }
}

// 统一搜索入口（保存历史 + emit，单字母不存历史）
const doSearch = async (keyword, category, firstLetter) => {
  // 只保存长度 >= 2 的关键词到历史记录
  if (keyword && keyword.trim().length >= 2) {
    const kw = keyword.trim()
    try {
      await saveSearchHistory(kw)
      history.value = history.value.filter(h => h.keyword !== kw)
      history.value.unshift({ keyword: kw, createTime: new Date().toISOString() })
      if (history.value.length > 20) history.value.pop()
    } catch (_) {}
  }
  emit('search', { keyword, category, firstLetter: firstLetter || null })
}

// 首字母点击
const handleAlphaClick = (letter) => {
  activeAlpha.value = letter
  activeSource.value = ''
  activeCharacter.value = ''
  activeCategory.value = ''
  searchText.value = ''
  doSearch(letter, null, letter)
}

// 作品出处点击
const handleSourceClick = (item) => {
  activeSource.value = item
  activeAlpha.value = ''
  activeCharacter.value = ''
  activeCategory.value = ''
  searchText.value = item
  doSearch(item, null)
}

// 角色名点击
const handleCharacterClick = (item) => {
  activeCharacter.value = item
  activeAlpha.value = ''
  activeSource.value = ''
  activeCategory.value = ''
  searchText.value = item
  doSearch(item, null)
}

// 分类点击
const handleCategoryClick = (item) => {
  activeCategory.value = item
  activeAlpha.value = ''
  activeSource.value = ''
  activeCharacter.value = ''
  searchText.value = ''
  // AI 作品分类存储时加了（AI）前缀，查询时需保持一致
  const cat = props.mediaSource === 'user_media' ? '（AI）' + item : item
  doSearch(null, cat)
}

// 折叠/展开
const toggleSection = (key) => {
  openSections[key] = !openSections[key]
}

// 点击外部关闭建议下拉
const handleClickOutside = (e) => {
  const panel = document.querySelector('.search-panel')
  if (panel && !panel.contains(e.target)) {
    showSuggestions.value = false
  }
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
})

onBeforeUnmount(() => {
  document.removeEventListener('click', handleClickOutside)
})
</script>

<style scoped>
.search-panel {
  width: 90%;
  max-width: 1400px;
  margin: 10px auto 10px;
  background: rgba(165, 226, 226, 0.6);
  border-radius: 24px;
  padding: 24px 28px;
  backdrop-filter: blur(24px) saturate(160%);
  -webkit-backdrop-filter: blur(24px) saturate(160%);
  position: relative;
  z-index: 500;
  border: 1px solid rgba(255, 255, 255, 0.35);
  box-shadow:
    0 0 0 1px rgba(255, 255, 255, 0.15) inset,
    0 0 40px rgba(120, 100, 220, 0.18),
    0 0 80px rgba(180, 140, 240, 0.08),
    0 16px 48px rgba(0, 0, 0, 0.12);
}

/* ====== 搜索输入区域 ====== */
.search-section {
  position: relative;
}

.search-input-wrapper {
  display: flex;
  align-items: center;
  gap: 10px;
  background: rgba(255, 255, 255, 0.28);
  border: 1.5px solid rgba(255, 255, 255, 0.5);
  border-radius: 50px;
  padding: 6px 6px 6px 22px;
  transition: all 0.35s cubic-bezier(0.4, 0, 0.2, 1);
  backdrop-filter: blur(8px);
}

.search-input-wrapper:focus-within {
  background: rgba(255, 255, 255, 0.45);
  border-color: rgba(140, 110, 240, 0.7);
  box-shadow:
    0 0 0 4px rgba(140, 110, 240, 0.1),
    0 0 30px rgba(140, 110, 240, 0.15),
    0 0 60px rgba(180, 140, 240, 0.1);
}

.search-input {
  flex: 1;
  border: none;
  outline: none;
  font-size: 17px;
  font-weight: 500;
  font-family: 'Noto Sans SC', -apple-system, sans-serif;
  letter-spacing: 0.3px;
  color: rgba(50, 40, 80, 0.9);
  background: transparent;
  padding: 11px 0;
}

.search-input::placeholder {
  color: rgba(120, 100, 160, 0.45);
  font-weight: 400;
  font-style: italic;
  letter-spacing: 0.5px;
  transition: all 0.3s;
}

.search-input:focus::placeholder {
  color: rgba(120, 100, 160, 0.25);
}

.clear-btn {
  background: rgba(160, 150, 200, 0.2);
  border: none;
  border-radius: 50%;
  width: 30px;
  height: 30px;
  cursor: pointer;
  font-size: 13px;
  color: rgba(100, 80, 140, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.25s;
  backdrop-filter: blur(4px);
}

.clear-btn:hover {
  background: rgba(200, 140, 160, 0.35);
  color: rgba(180, 60, 90, 0.8);
  transform: scale(1.08);
}

.search-btn {
  padding: 11px 30px;
  border: none;
  border-radius: 50px;
  background: linear-gradient(135deg, rgba(120, 100, 220, 0.85) 0%, rgba(160, 100, 200, 0.85) 100%);
  color: rgba(255, 255, 255, 0.95);
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.5px;
  cursor: pointer;
  font-family: 'Noto Sans SC', sans-serif;
  transition: all 0.35s cubic-bezier(0.4, 0, 0.2, 1);
  white-space: nowrap;
  backdrop-filter: blur(8px);
  box-shadow: 0 4px 15px rgba(120, 100, 220, 0.3);
}

.search-btn:hover {
  transform: translateY(-2px);
  box-shadow:
    0 8px 25px rgba(120, 100, 220, 0.45),
    0 0 40px rgba(160, 120, 240, 0.2);
}

.search-btn:active {
  transform: translateY(0);
}

/* ====== 自动补全下拉 ====== */
.suggestions-dropdown {
  position: absolute;
  top: calc(100% + 8px);
  left: 0;
  right: 0;
  background: rgba(255, 255, 255, 0.85);
  border-radius: 18px;
  overflow: hidden;
  z-index: 1000;
  backdrop-filter: blur(20px) saturate(180%);
  border: 1px solid rgba(255, 255, 255, 0.5);
  box-shadow:
    0 12px 48px rgba(0, 0, 0, 0.15),
    0 0 30px rgba(140, 110, 240, 0.1);
}

.suggestion-item {
  padding: 13px 22px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 15px;
  font-weight: 500;
  color: rgba(60, 50, 90, 0.85);
  transition: all 0.18s;
  font-family: 'Noto Sans SC', sans-serif;
}

.suggestion-item:hover,
.suggestion-item.active {
  background: linear-gradient(90deg, rgba(140, 110, 240, 0.12), rgba(180, 140, 240, 0.1));
  color: rgba(100, 70, 190, 0.95);
}

.sug-icon {
  font-size: 13px;
  opacity: 0.4;
}

/* ====== 搜索历史 ====== */
.history-section {
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px solid rgba(200, 180, 220, 0.3);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.section-label {
  font-size: 14px;
  font-weight: 600;
  color: rgba(100, 80, 150, 0.7);
  font-family: 'Noto Sans SC', sans-serif;
  letter-spacing: 0.3px;
}

.clear-history-btn {
  background: rgba(200, 180, 220, 0.15);
  border: 1px solid rgba(200, 180, 220, 0.35);
  border-radius: 15px;
  padding: 4px 16px;
  font-size: 12px;
  color: rgba(120, 100, 160, 0.65);
  cursor: pointer;
  transition: all 0.25s;
  font-family: 'Noto Sans SC', sans-serif;
  backdrop-filter: blur(4px);
}

.clear-history-btn:hover {
  color: rgba(220, 80, 100, 0.85);
  border-color: rgba(220, 80, 100, 0.4);
  background: rgba(220, 80, 100, 0.08);
}

.history-tag {
  display: inline-block;
  padding: 7px 18px;
  margin: 4px;
  background: rgba(140, 110, 230, 0.08);
  color: rgba(100, 70, 180, 0.8);
  border: 1px solid rgba(140, 110, 230, 0.2);
  border-radius: 20px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.25s;
  font-family: 'Noto Sans SC', sans-serif;
  backdrop-filter: blur(4px);
}

.history-tag:hover {
  background: linear-gradient(135deg, rgba(120, 100, 220, 0.55), rgba(150, 110, 220, 0.5));
  color: white;
  border-color: transparent;
  transform: translateY(-2px);
  box-shadow: 0 4px 15px rgba(120, 100, 220, 0.35);
}

/* ====== 筛选面板 ====== */
.filter-sections {
  margin-top: 14px;
}

.filter-section {
  border-top: 1px solid rgba(200, 180, 220, 0.25);
}

.section-toggle {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 13px 6px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 600;
  color: rgba(80, 60, 130, 0.7);
  font-family: 'Noto Sans SC', sans-serif;
  letter-spacing: 0.3px;
  transition: all 0.25s;
  user-select: none;
}

.section-toggle:hover {
  color: rgba(120, 90, 210, 0.9);
  text-shadow: 0 0 20px rgba(140, 110, 240, 0.2);
}

.toggle-icon {
  font-size: 11px;
  transition: transform 0.35s cubic-bezier(0.4, 0, 0.2, 1);
  color: rgba(224, 31, 137, 0.6);
}

.toggle-icon.open { transform: rotate(180deg); }

.section-body { padding: 8px 6px 16px; }

/* ====== A-Z 字母网格 ====== */
.alpha-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}

.alpha-tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.2);
  color: rgba(100, 70, 180, 0.75);
  font-size: 15px;
  font-weight: 700;
  font-family: 'SF Mono', 'Cascadia Code', 'Courier New', monospace;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  border: 1.5px solid rgba(180, 150, 220, 0.3);
  backdrop-filter: blur(6px);
}

.alpha-tag:hover {
  background: linear-gradient(135deg, rgba(140, 110, 240, 0.6), rgba(160, 120, 230, 0.55));
  color: white;
  border-color: transparent;
  transform: translateY(-3px);
  box-shadow:
    0 6px 18px rgba(120, 100, 220, 0.4),
    0 0 30px rgba(140, 110, 240, 0.15);
}

.alpha-tag.active {
  background: linear-gradient(135deg, rgba(140, 110, 240, 0.75), rgba(120, 90, 210, 0.7));
  color: white;
  border-color: rgba(180, 150, 240, 0.6);
  box-shadow:
    0 4px 18px rgba(120, 100, 220, 0.5),
    0 0 40px rgba(140, 110, 240, 0.2);
}

/* ====== 标签云 ====== */
.tag-cloud {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.filter-tag {
  display: inline-block;
  padding: 8px 18px;
  border-radius: 20px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  font-family: 'Noto Sans SC', sans-serif;
  border: 1.5px solid transparent;
  font-weight: 500;
  backdrop-filter: blur(6px);
}

/* 作品出处标签 */
.source-tag {
  background: rgba(80, 200, 120, 0.1);
  color: rgba(30, 120, 70, 0.8);
  border-color: rgba(80, 200, 120, 0.25);
}

.source-tag:hover {
  background: linear-gradient(135deg, rgba(45, 160, 80, 0.55), rgba(60, 190, 100, 0.5));
  color: white;
  border-color: transparent;
  transform: translateY(-2px);
  box-shadow: 0 4px 14px rgba(45, 160, 80, 0.35);
}

.source-tag.active {
  background: linear-gradient(135deg, rgba(45, 160, 80, 0.7), rgba(60, 190, 100, 0.65));
  color: white;
  box-shadow: 0 3px 14px rgba(45, 160, 80, 0.4);
}

/* 角色名称标签 */
.character-tag {
  background: rgba(230, 80, 140, 0.08);
  color: rgba(180, 30, 100, 0.8);
  border-color: rgba(230, 80, 140, 0.22);
}

.character-tag:hover {
  background: linear-gradient(135deg, rgba(210, 50, 120, 0.55), rgba(240, 80, 150, 0.5));
  color: white;
  border-color: transparent;
  transform: translateY(-2px);
  box-shadow: 0 4px 14px rgba(210, 50, 120, 0.35);
}

.character-tag.active {
  background: linear-gradient(135deg, rgba(210, 50, 120, 0.7), rgba(240, 80, 150, 0.65));
  color: white;
  box-shadow: 0 3px 14px rgba(210, 50, 120, 0.4);
}

/* 分类标签 */
.category-tag {
  background: rgba(40, 140, 240, 0.08);
  color: rgba(20, 100, 210, 0.8);
  border-color: rgba(40, 140, 240, 0.22);
}

.category-tag:hover {
  background: linear-gradient(135deg, rgba(30, 120, 230, 0.55), rgba(60, 160, 250, 0.5));
  color: white;
  border-color: transparent;
  transform: translateY(-2px);
  box-shadow: 0 4px 14px rgba(30, 120, 230, 0.35);
}

.category-tag.active {
  background: linear-gradient(135deg, rgba(30, 120, 230, 0.7), rgba(60, 160, 250, 0.65));
  color: white;
  box-shadow: 0 3px 14px rgba(30, 120, 230, 0.4);
}

/* ====== 响应式 ====== */
@media (max-width: 768px) {
  .search-panel {
    width: 95%;
    margin: 90px auto 10px;
    padding: 16px 18px;
    border-radius: 18px;
  }

  .search-input-wrapper {
    padding: 4px 4px 4px 14px;
  }

  .search-input { font-size: 14px; }
  .search-btn { padding: 9px 18px; font-size: 13px; }

  .alpha-tag { width: 34px; height: 34px; font-size: 13px; }
  .filter-tag { font-size: 12px; padding: 6px 13px; }
  .history-tag { font-size: 12px; padding: 5px 13px; }
}
</style>
