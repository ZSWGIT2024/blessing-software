<template>
  <div v-if="hasInfo" class="generation-resources">
    <button class="gen-toggle-btn" @click="collapsed = !collapsed">
      <span class="gen-icon">{{ collapsed ? '▸' : '▾' }}</span>
      {{ collapsed ? '查看生成信息' : '收起生成信息' }}
    </button>

    <div v-if="!collapsed" class="gen-content">
      <!-- 正面提示词 -->
      <div class="gen-section">
        <div class="gen-section-header">
          <span class="gen-label">正面提示词 (Positive Prompt)</span>
          <button class="gen-copy-btn" @click="copyText(data.positivePrompt, '正面提示词')">复制</button>
        </div>
        <div class="gen-scroll-box">{{ data.positivePrompt || '（无）' }}</div>
      </div>

      <!-- 负面提示词 -->
      <div class="gen-section">
        <div class="gen-section-header">
          <span class="gen-label">负面提示词 (Negative Prompt)</span>
          <button class="gen-copy-btn" @click="copyText(data.negativePrompt, '负面提示词')">复制</button>
        </div>
        <div class="gen-scroll-box">{{ data.negativePrompt || '（无）' }}</div>
      </div>

      <!-- 参数 -->
      <div class="gen-section">
        <div class="gen-section-header">
          <span class="gen-label">生成参数</span>
          <button class="gen-copy-all-btn" @click="copyAll">一键复制全部</button>
        </div>
        <div class="gen-params-grid">
          <div v-if="data.steps != null" class="gen-param-item">
            <span class="gen-param-key">Steps</span>
            <span class="gen-param-val">{{ data.steps }}</span>
          </div>
          <div v-if="data.cfgScale != null" class="gen-param-item">
            <span class="gen-param-key">CFG Scale</span>
            <span class="gen-param-val">{{ data.cfgScale }}</span>
          </div>
          <div v-if="data.sampler" class="gen-param-item">
            <span class="gen-param-key">Sampler</span>
            <span class="gen-param-val">{{ data.sampler }}</span>
          </div>
          <div v-if="data.seed != null" class="gen-param-item">
            <span class="gen-param-key">Seed</span>
            <span class="gen-param-val">{{ data.seed }}</span>
          </div>
          <div v-if="data.size" class="gen-param-item">
            <span class="gen-param-key">Size</span>
            <span class="gen-param-val">{{ data.size }}</span>
          </div>
          <div v-if="data.model" class="gen-param-item">
            <span class="gen-param-key">Model</span>
            <span class="gen-param-val gen-param-val-long">{{ data.model }}</span>
          </div>
          <div v-if="data.modelHash" class="gen-param-item">
            <span class="gen-param-key">Model Hash</span>
            <span class="gen-param-val">{{ data.modelHash }}</span>
          </div>
          <div v-if="data.vae" class="gen-param-item">
            <span class="gen-param-key">VAE</span>
            <span class="gen-param-val gen-param-val-long">{{ data.vae }}</span>
          </div>
          <div v-if="data.version" class="gen-param-item">
            <span class="gen-param-key">Version</span>
            <span class="gen-param-val">{{ data.version }}</span>
          </div>
          <div v-if="data.hiresSteps != null" class="gen-param-item">
            <span class="gen-param-key">Hires Steps</span>
            <span class="gen-param-val">{{ data.hiresSteps }}</span>
          </div>
          <div v-if="data.hiresUpscale != null" class="gen-param-item">
            <span class="gen-param-key">Hires Upscale</span>
            <span class="gen-param-val">×{{ data.hiresUpscale }}</span>
          </div>
          <div v-if="data.hiresUpscaler" class="gen-param-item">
            <span class="gen-param-key">Hires Upscaler</span>
            <span class="gen-param-val gen-param-val-long">{{ data.hiresUpscaler }}</span>
          </div>
          <div v-if="data.denoisingStrength != null" class="gen-param-item">
            <span class="gen-param-key">Denoising</span>
            <span class="gen-param-val">{{ data.denoisingStrength }}</span>
          </div>
          <div v-if="data.clipSkip != null" class="gen-param-item">
            <span class="gen-param-key">Clip Skip</span>
            <span class="gen-param-val">{{ data.clipSkip }}</span>
          </div>
          <div v-if="data.ensd != null" class="gen-param-item">
            <span class="gen-param-key">ENSD</span>
            <span class="gen-param-val">{{ data.ensd }}</span>
          </div>
          <div v-if="data.source" class="gen-param-item">
            <span class="gen-param-key">来源工具</span>
            <span class="gen-param-val">{{ data.source }}</span>
          </div>
        </div>
        <!-- LoRA -->
        <div v-if="data.loras && data.loras.length > 0" class="gen-loras">
          <span class="gen-param-key">LoRA</span>
          <span v-for="(l, i) in data.loras" :key="i" class="gen-lora-tag">
            {{ l.name }} ({{ l.weight }})
          </span>
        </div>
      </div>
    </div>
  </div>
  <div v-else class="gen-no-info">
    <span class="gen-no-icon">ℹ</span> 无生成资源信息
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { formatParamsAsText } from '@/utils/pngMetadata'

const props = defineProps({
  generationResources: { type: [String, Object], default: null },
  startCollapsed: { type: Boolean, default: true }
})

const collapsed = ref(props.startCollapsed)

const data = computed(() => {
  if (!props.generationResources) return null
  if (typeof props.generationResources === 'string') {
    try { return JSON.parse(props.generationResources) } catch { return null }
  }
  return props.generationResources
})

const hasInfo = computed(() => {
  return data.value && (data.value.positivePrompt || data.value.negativePrompt || data.value.model || data.value.rawText)
})

async function copyText(text, label) {
  if (!text) { ElMessage.warning('没有可复制的内容'); return }
  try {
    await navigator.clipboard.writeText(String(text))
    ElMessage.success(label + ' 已复制')
  } catch {
    fallbackCopy(text)
    ElMessage.success(label + ' 已复制')
  }
}

async function copyAll() {
  if (!data.value) { ElMessage.warning('没有可复制的内容'); return }
  const text = formatParamsAsText(data.value)
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('全部生成信息已复制')
  } catch {
    fallbackCopy(text)
    ElMessage.success('全部生成信息已复制')
  }
}

function fallbackCopy(text) {
  const ta = document.createElement('textarea')
  ta.value = text
  ta.style.cssText = 'position:fixed;left:-9999px'
  document.body.appendChild(ta)
  ta.select()
  document.execCommand('copy')
  document.body.removeChild(ta)
}
</script>

<style scoped>
.generation-resources {
  margin-top: 8px;
  border-top: 1px solid var(--border-color, rgba(255,255,255,0.08));
  padding-top: 8px;
}

.gen-toggle-btn {
  width: 100%;
  background: transparent;
  border: none;
  color: var(--text-secondary, #aaa);
  cursor: pointer;
  font-size: 12px;
  padding: 4px 0;
  text-align: left;
  transition: color 0.2s;
}
.gen-toggle-btn:hover { color: var(--text-primary, #fff); }

.gen-icon { display: inline-block; width: 14px; }

.gen-content {
  margin-top: 6px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.gen-section {
  background: var(--surface-secondary, rgba(255,255,255,0.04));
  border-radius: 6px;
  padding: 6px 8px;
}

.gen-section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.gen-label {
  font-size: 11px;
  font-weight: 600;
  color: var(--text-secondary, #aaa);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.gen-copy-btn,
.gen-copy-all-btn {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 4px;
  border: 1px solid var(--border-color, rgba(255,255,255,0.1));
  background: var(--surface-primary, rgba(255,255,255,0.06));
  color: var(--text-secondary, #aaa);
  cursor: pointer;
  transition: all 0.15s;
}
.gen-copy-btn:hover,
.gen-copy-all-btn:hover {
  background: var(--surface-hover, rgba(255,255,255,0.12));
  color: var(--text-primary, #fff);
}
.gen-copy-all-btn {
  border-color: var(--color-accent, #5b9bd5);
  color: var(--color-accent, #5b9bd5);
}

.gen-scroll-box {
  max-height: 80px;
  overflow-y: auto;
  font-size: 12px;
  line-height: 1.5;
  color: var(--text-primary, #ddd);
  padding: 4px 6px;
  background: var(--surface-primary, rgba(0,0,0,0.15));
  border-radius: 4px;
  white-space: pre-wrap;
  word-break: break-word;
}

.gen-scroll-box::-webkit-scrollbar { width: 4px; }
.gen-scroll-box::-webkit-scrollbar-thumb { background: rgba(255,255,255,0.15); border-radius: 2px; }

.gen-params-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 3px 10px;
}

.gen-param-item {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  font-size: 12px;
  padding: 2px 0;
}

.gen-param-key {
  color: var(--text-tertiary, #777);
  white-space: nowrap;
  margin-right: 6px;
}

.gen-param-val {
  color: var(--text-primary, #ddd);
  text-align: right;
  font-family: 'SF Mono', 'Cascadia Code', monospace;
}

.gen-param-val-long {
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.gen-loras {
  margin-top: 6px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
}
.gen-lora-tag {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 10px;
  background: rgba(91, 155, 213, 0.15);
  color: #5b9bd5;
  font-family: monospace;
}

.gen-no-info {
  margin-top: 8px;
  border-top: 1px solid var(--border-color, rgba(255,255,255,0.08));
  padding-top: 8px;
  font-size: 12px;
  color: var(--text-tertiary, #666);
  text-align: center;
}
.gen-no-icon { margin-right: 4px; }
</style>
