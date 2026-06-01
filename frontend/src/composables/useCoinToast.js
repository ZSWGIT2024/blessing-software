import { ref } from 'vue'

/** 全局CoinToast状态（跨组件共享） */
const visible = ref(false)
const message = ref('')
const amount = ref(0)
let hideTimer = null

/**
 * 电力获得提示弹窗 Composable
 * 调用 showCoinToast(50) 在右下角弹出蓝色提示：恭喜获得50⚡️
 */
export function useCoinToast() {
  const show = (coinAmount, customMsg) => {
    amount.value = coinAmount
    message.value = customMsg || `恭喜获得 ${coinAmount}⚡️`
    visible.value = true

    if (hideTimer) clearTimeout(hideTimer)
    hideTimer = setTimeout(() => {
      visible.value = false
    }, 3000)
  }

  const hide = () => {
    visible.value = false
    if (hideTimer) clearTimeout(hideTimer)
  }

  return { visible, message, amount, show, hide }
}

/** 全局单例（多个组件可共享同一弹窗状态） */
let globalInstance = null
export function useGlobalCoinToast() {
  if (!globalInstance) {
    globalInstance = useCoinToast()
  }
  return globalInstance
}
