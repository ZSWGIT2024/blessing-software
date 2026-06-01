<template>
  <div class="frame-grid">
    <div
      v-for="frame in frames"
      :key="frame.id"
      class="frame-item"
      :class="{
        'frame-unlocked': frame.unlocked,
        'frame-using': frame.isUsing,
        'frame-locked': !frame.unlocked,
        'frame-unlockable': isUnlockable(frame)
      }"
    >
      <img :src="frame.previewUrl" class="frame-preview" @click="onFrameClick(frame)" />
      <div class="frame-info">
        <div class="frame-name">{{ frame.name }}</div>
        <!-- 可解锁状态：显示解锁按钮 -->
        <button v-if="isUnlockable(frame)" class="unlock-btn" @click.stop="$emit('unlock', frame)">
          解锁
        </button>
        <!-- 未解锁且条件不足：显示解锁条件 -->
        <div v-else-if="!frame.unlocked" class="frame-requirement">
          {{ getUnlockRequirement(frame) }}
        </div>
        <el-tag v-if="frame.isUsing" type="success" size="small">使用中</el-tag>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  frames: { type: Array, default: () => [] },
  currentFrame: { type: String, default: '' },
  userLevel: { type: Number, default: 0 },
  userVipType: { type: Number, default: 0 },
  userLoginDays: { type: Number, default: 0 }
})

const emit = defineEmits(['select', 'unlock'])

const onFrameClick = (frame) => {
  if (!frame.unlocked && !isUnlockable(frame)) return
  emit('select', frame)
}

// 判断锁定的头像框是否满足解锁条件
const isUnlockable = (frame) => {
  if (frame.unlocked) return false
  if (frame.requiredLevel > 0 && props.userLevel >= frame.requiredLevel) return true
  if (frame.requiredVipType > 0 && props.userVipType >= frame.requiredVipType) return true
  if (frame.requiredDays > 0 && props.userLoginDays >= frame.requiredDays) return true
  return false
}

const getUnlockRequirement = (frame) => {
  const reqs = []
  if (frame.requiredLevel > 0) reqs.push(`Lv${frame.requiredLevel}`)
  if (frame.requiredVipType == 1) reqs.push('月度VIP会员解锁')
  if (frame.requiredVipType == 2) reqs.push('季度VIP会员解锁')
  if (frame.requiredVipType == 3) reqs.push('年度VIP会员解锁')
  if (frame.requiredVipType == 4) reqs.push('永久VIP会员解锁')
  if (frame.requiredDays > 0) reqs.push(`累计登录${frame.requiredDays}天`)
  return `需满足: ${reqs.join(' 或 ')}`
}
</script>

<style scoped>
.frame-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  gap: 20px;
  padding: 15px;
}

.frame-item {
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s;
  position: relative;
}

.frame-preview {
  width: 100%;
  aspect-ratio: 1;
  object-fit: contain;
  border: 2px solid transparent;
}

.frame-unlocked .frame-preview {
  border-color: #67c23a;
}

.frame-unlockable .frame-preview {
  border-color: #e6a23c;
  animation: pulse-border 1.5s infinite;
}

@keyframes pulse-border {
  0%, 100% { border-color: #e6a23c; box-shadow: 0 0 4px rgba(230, 162, 60, 0.4); }
  50% { border-color: #f0c78a; box-shadow: 0 0 10px rgba(230, 162, 60, 0.8); }
}

.frame-locked .frame-preview {
  filter: grayscale(80%);
  opacity: 0.7;
}

.frame-using {
  box-shadow: 0 0 10px #eb2a9a;
}

.frame-info {
  padding: 8px;
  text-align: center;
}

.frame-requirement {
  font-size: 12px;
  color: #f56c6c;
  margin-top: 4px;
}

.unlock-btn {
  margin-top: 4px;
  padding: 4px 14px;
  background: linear-gradient(135deg, #e6a23c, #f0c78a);
  color: white;
  border: none;
  border-radius: 10px;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.unlock-btn:hover {
  transform: scale(1.05);
  box-shadow: 0 2px 8px rgba(230, 162, 60, 0.5);
}
</style>
