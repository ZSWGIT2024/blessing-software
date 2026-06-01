<template>
  <span class="emoji-text">
    <template v-for="(part, i) in parts" :key="i">
      <img
        v-if="part.isEmoji"
        :src="part.url"
        :alt="part.text"
        class="emoji-img"
        :style="{ width: size + 'px', height: size + 'px' }"
        @error="part.failed = true"
      />
      <span v-else-if="part.text" class="plain-text" v-text="part.text" />
    </template>
  </span>
</template>

<script setup>
import { computed } from 'vue'
import { emojiToImageUrl } from '@/composables/emojiUtils'

const props = defineProps({
  text: { type: String, default: '' },
  size: { type: Number, default: 20 }
})

// 匹配所有 emoji 序列（含 ZWJ 组合序列、国旗区域指示符号对）
const EMOJI_REGEX = /(\p{Extended_Pictographic}(?:[‍️]\p{Extended_Pictographic})*|[\u{1f1e6}-\u{1f1ff}]{2})/gu

const parts = computed(() => {
  if (!props.text) return []
  const result = []
  let lastIndex = 0

  for (const match of props.text.matchAll(EMOJI_REGEX)) {
    // 匹配前的纯文本
    if (match.index > lastIndex) {
      result.push({ text: props.text.slice(lastIndex, match.index), isEmoji: false, url: '', failed: false })
    }
    // emoji 字符
    const emoji = match[0]
    result.push({ text: emoji, isEmoji: true, url: emojiToImageUrl(emoji), failed: false })
    lastIndex = match.index + emoji.length
  }

  // 剩余纯文本
  if (lastIndex < props.text.length) {
    result.push({ text: props.text.slice(lastIndex), isEmoji: false, url: '', failed: false })
  }

  return result
})
</script>

<style scoped>
.emoji-text {
  word-break: break-word;
}
.emoji-img {
  display: inline-block;
  vertical-align: middle;
  pointer-events: none;
  user-select: none;
  margin: 0 1px;
}
.plain-text {
  /* 保持原样 */
}
</style>
