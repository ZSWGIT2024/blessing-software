<template>
  <Transition name="coin-toast">
    <div v-if="visible" class="coin-toast" @click="hide">
      <span class="coin-icon">⚡️</span>
      <span class="coin-message">{{ message }}</span>
    </div>
  </Transition>
</template>

<script setup>
import { useGlobalCoinToast } from '@/composables/useCoinToast'

const { visible, message, show, hide } = useGlobalCoinToast()
</script>

<style scoped>
.coin-toast {
  position: fixed;
  bottom: 60px;
  right: 30px;
  z-index: 9999;
  background: linear-gradient(135deg, #1890ff, #36cfc9);
  color: white;
  padding: 14px 24px;
  border-radius: 12px;
  font-size: 16px;
  font-weight: bold;
  box-shadow: 0 4px 20px rgba(24, 144, 255, 0.4);
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 10px;
  user-select: none;
}

.coin-toast:hover {
  transform: scale(1.02);
}

.coin-icon {
  font-size: 22px;
}

/* 入场/离场动画 */
.coin-toast-enter-active {
  transition: all 0.4s cubic-bezier(0.16, 1, 0.3, 1);
}
.coin-toast-leave-active {
  transition: all 0.3s ease-in;
}
.coin-toast-enter-from {
  opacity: 0;
  transform: translateY(30px) scale(0.8);
}
.coin-toast-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}
</style>
