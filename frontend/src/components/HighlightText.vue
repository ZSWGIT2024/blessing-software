<template>
  <span v-if="html" v-html="html" class="highlight-text" />
  <span v-else>{{ text }}</span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  /** 高亮 HTML 列表（ES 返回的 highlight 字段） */
  highlights: {
    type: Array,
    default: () => []
  },
  /** 原始文本（无高亮时显示） */
  text: {
    type: String,
    default: ''
  }
})

const html = computed(() => {
  if (props.highlights && props.highlights.length > 0) {
    return props.highlights[0]
  }
  return ''
})
</script>

<style scoped>
.highlight-text :deep(em.highlight) {
  background: #e7ee8e;
  color: #f50b0b;
  font-style: normal;
  font-weight: 600;
  padding: 1px 2px;
  border-radius: 2px;
}
</style>
