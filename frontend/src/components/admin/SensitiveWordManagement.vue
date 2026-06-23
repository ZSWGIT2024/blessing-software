<template>
  <div class="sensitive-mgmt">
    <!-- 统计 -->
    <div class="stats-row">
      <div class="stat-card"><div class="stat-num">{{ stats.customWordCount || 0 }}</div><div class="stat-label">自定义词库</div></div>
      <div class="stat-card"><div class="stat-num">{{ stats.memoryWordCount || 0 }}</div><div class="stat-label">内存词数</div></div>
    </div>

    <!-- 操作区 -->
    <div class="action-bar">
      <div class="input-group">
        <input v-model="newWord" placeholder="输入敏感词..." @keyup.enter="doAddWord" />
        <button class="btn primary" @click="doAddWord" :disabled="!newWord.trim()">添加</button>
      </div>
      <button class="btn outline" @click="showBatch = !showBatch">批量添加</button>
      <button class="btn outline" @click="doReload">重载词库</button>
    </div>

    <!-- 批量添加 -->
    <div v-if="showBatch" class="batch-section">
      <textarea v-model="batchWords" rows="5" placeholder="每行一个敏感词"></textarea>
      <button class="btn primary" @click="doBatchAdd" :disabled="!batchWords.trim()">提交批量添加</button>
    </div>

    <!-- 测试区 -->
    <div class="test-section">
      <h4>过滤测试</h4>
      <div class="test-row">
        <input v-model="testText" placeholder="输入测试文本..." @keyup.enter="doTest" />
        <button class="btn primary" @click="doTest">测试</button>
      </div>
      <div v-if="testResult !== null" class="test-result">
        <div><strong>原文：</strong>{{ testResult.original }}</div>
        <div><strong>过滤后：</strong>{{ testResult.filtered }}</div>
        <div><strong>命中词：</strong><span v-for="w in testResult.sensitiveWords" :key="w" class="word-tag">{{ w }}</span></div>
      </div>
    </div>

    <!-- 词库列表 -->
    <div class="word-list-section">
      <div class="list-header">
        <h4>词库列表</h4>
        <input v-model="searchWord" placeholder="搜索敏感词..." class="search-input" />
      </div>
      <div class="word-tags">
        <span v-for="word in filteredWords" :key="word" class="word-item">
          {{ word }}
          <button class="del-btn" @click="doRemoveWord(word)" title="删除">×</button>
        </span>
        <div v-if="filteredWords.length === 0" class="empty-hint">暂无敏感词</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as sensitiveApi from '@/api/sensitiveApi'

const newWord = ref('')
const batchWords = ref('')
const showBatch = ref(false)
const searchWord = ref('')
const testText = ref('')
const testResult = ref(null)
const allWords = ref([])

const stats = reactive({ customWordCount: 0, memoryWordCount: 0 })

const filteredWords = computed(() => {
  if (!searchWord.value.trim()) return allWords.value
  return allWords.value.filter(w => w.includes(searchWord.value.trim()))
})

const loadStats = async () => {
  try {
    const res = await sensitiveApi.getStatistics()
    if (res.code === 0) Object.assign(stats, res.data)
  } catch (_) {}
}

const loadWords = async () => {
  try {
    const res = await sensitiveApi.getSensitiveWords()
    if (res.code === 0) allWords.value = res.data || []
  } catch (_) {}
}

const doAddWord = async () => {
  const word = newWord.value.trim()
  if (!word) return
  try {
    const res = await sensitiveApi.addSensitiveWord(word)
    if (res.code === 0) {
      ElMessage.success('添加成功')
      newWord.value = ''
      loadStats()
      loadWords()
    } else {
      ElMessage.error(res.msg)
    }
  } catch (_) {
    ElMessage.error('添加失败')
  }
}

const doBatchAdd = async () => {
  const words = batchWords.value.split('\n').map(s => s.trim()).filter(Boolean)
  if (words.length === 0) return
  try {
    const res = await sensitiveApi.batchAddSensitiveWords(words)
    if (res.code === 0) {
      ElMessage.success(`已添加 ${words.length} 个敏感词`)
      batchWords.value = ''
      showBatch.value = false
      loadStats()
      loadWords()
    } else {
      ElMessage.error(res.msg)
    }
  } catch (_) {
    ElMessage.error('批量添加失败')
  }
}

const doRemoveWord = async (word) => {
  try {
    await ElMessageBox.confirm(`确定删除敏感词 "${word}"？`, '确认删除', { type: 'warning' })
  } catch (_) {
    return // 用户取消
  }
  try {
    const res = await sensitiveApi.removeSensitiveWord(word)
    if (res.code === 0) {
      ElMessage.success('已删除')
      loadStats()
      loadWords()
    } else {
      ElMessage.error(res.msg)
    }
  } catch (_) {
    ElMessage.error('删除失败')
  }
}

const doReload = async () => {
  try {
    const res = await sensitiveApi.reloadSensitiveWords()
    if (res.code === 0) { ElMessage.success('词库已重载'); loadStats(); loadWords() }
    else ElMessage.error(res.msg)
  } catch (_) { ElMessage.error('重载失败') }
}

const doTest = async () => {
  const text = testText.value.trim()
  if (!text) return
  try {
    const res = await sensitiveApi.testFilter({ text, strategy: 'replace' })
    if (res.code === 0) testResult.value = res.data
    else ElMessage.error(res.msg)
  } catch (_) { ElMessage.error('测试失败') }
}

onMounted(() => { loadStats(); loadWords() })
</script>

<style scoped>
.stats-row { display: flex; gap: 12px; margin-bottom: 16px; }
.stat-card { flex: 1; background: white; border-radius: 10px; padding: 14px; text-align: center; }
.stat-num { font-size: 28px; font-weight: bold; color: #ff69b4; }
.stat-label { font-size: 13px; color: #888; margin-top: 4px; }

.action-bar { display: flex; gap: 10px; margin-bottom: 12px; align-items: center; }
.input-group { display: flex; gap: 8px; flex: 1; }
.input-group input { flex: 1; padding: 8px 12px; border: 1px solid #ddd; border-radius: 6px; }
.btn { padding: 8px 16px; border: none; border-radius: 6px; cursor: pointer; font-size: 13px; color: white; }
.btn.primary { background: #ff69b4; }
.btn.primary:disabled { opacity: 0.5; cursor: not-allowed; }
.btn.outline { background: white; color: #ff69b4; border: 1px solid #ff69b4; }

.batch-section { background: white; border-radius: 10px; padding: 14px; margin-bottom: 12px; }
.batch-section textarea { width: 100%; border: 1px solid #ddd; border-radius: 6px; padding: 8px; box-sizing: border-box; margin-bottom: 8px; resize: vertical; }

.test-section { background: white; border-radius: 10px; padding: 14px; margin-bottom: 12px; }
.test-section h4 { margin: 0 0 8px; color: #333; }
.test-row { display: flex; gap: 8px; }
.test-row input { flex: 1; padding: 8px 12px; border: 1px solid #ddd; border-radius: 6px; }
.test-result { margin-top: 10px; padding: 10px; background: #fafafa; border-radius: 6px; font-size: 13px; line-height: 1.8; }
.word-tag { display: inline-block; background: #ff4757; color: white; padding: 1px 8px; border-radius: 10px; font-size: 11px; margin: 0 4px; }

.word-list-section { background: white; border-radius: 10px; padding: 14px; }
.list-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.list-header h4 { margin: 0; color: #333; }
.search-input { padding: 6px 12px; border: 1px solid #ddd; border-radius: 6px; width: 200px; }
.word-tags { min-height: 60px; }
.word-item { display: inline-flex; align-items: center; gap: 4px; background: #fff0f5; color: #ff69b4; padding: 4px 10px; border-radius: 12px; margin: 0 6px 6px 0; font-size: 13px; }
.del-btn { background: none; border: none; color: #999; cursor: pointer; font-size: 16px; padding: 0 2px; line-height: 1; }
.del-btn:hover { color: #ff4757; }
.empty-hint { color: #999; font-size: 13px; text-align: center; padding: 20px; }
</style>
