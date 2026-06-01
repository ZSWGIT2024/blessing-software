<template>
  <img
    v-if="imageUrl"
    :src="imageUrl"
    :alt="emoji"
    :style="{ width: size + 'px', height: size + 'px', verticalAlign: 'middle', display: 'inline-block' }"
    @error="onError"
    class="emoji-img"
  />
  <span v-else class="emoji-fallback" :style="{ fontSize: size + 'px' }">{{ emoji }}</span>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { emojiToImageUrl } from '@/composables/emojiUtils'

const props = defineProps({
  emoji: { type: String, required: true },
  size: { type: Number, default: 20 }
})

const imageUrl = ref('')
const loadFailed = ref(false)

const loadImage = () => {
  loadFailed.value = false
  if (props.emoji) {
    imageUrl.value = emojiToImageUrl(props.emoji)
  } else {
    imageUrl.value = ''
  }
}

const onError = () => {
  loadFailed.value = true
  imageUrl.value = ''
}

watch(() => props.emoji, loadImage, { immediate: true })
</script>

<style scoped>
.emoji-img {
  pointer-events: none;
  user-select: none;
}
.emoji-fallback {
  /* 当图片加载失败时回退到文字渲染 */
}
</style>
