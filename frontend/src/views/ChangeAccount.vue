<template>
  <div class="change-account-overlay" @click.self="$emit('close')">
    <div class="change-account-modal">
      <button class="close-btn" @click="$emit('close')">X</button>
      <h3>{{ mode === 'phone' ? (isBindMode ? '修改手机号' : '修改手机号') : (hasEmail ? '修改邮箱' : '绑定邮箱') }}</h3>

      <!-- 模式切换 -->
      <div class="mode-tabs">
        <button :class="{ active: mode === 'phone' }" @click="switchMode('phone')">
          修改手机号
        </button>
        <button :class="{ active: mode === 'email' }" @click="switchMode('email')">
          {{ hasEmail ? '修改邮箱' : '绑定邮箱' }}
        </button>
      </div>

      <!-- 身份验证 + 输入新账号 -->
      <div v-if="step === 1" class="step-content">
        <!-- 选择验证方式 -->
        <div class="verify-method">
          <p class="hint">请选择接收验证码的方式以验证身份</p>
          <div class="method-options">
            <button class="method-btn" :class="{ active: verifyMethod === 'phone' }"
              @click="verifyMethod = 'phone'" :disabled="!userPhone">
              短信验证 {{ formattedPhone ? '(' + formattedPhone + ')' : '(未绑定)' }}
            </button>
            <button class="method-btn" :class="{ active: verifyMethod === 'email' }"
              @click="verifyMethod = 'email'" :disabled="!userEmail">
              邮箱验证 {{ formattedEmail ? '(' + formattedEmail + ')' : '(未绑定)' }}
            </button>
          </div>
        </div>

        <div class="code-group">
          <input type="text" placeholder="请输入6位验证码" v-model="code" maxlength="6">
          <button class="send-btn" :disabled="isCounting || !canSendCode" @click="sendCode">
            {{ countdown > 0 ? `${countdown}s后重发` : '获取验证码' }}
          </button>
        </div>

        <div class="input-group">
          <label class="input-label">{{ mode === 'phone' ? '新手机号' : '新邮箱地址' }}</label>
          <input type="text"
            :placeholder="mode === 'phone' ? '请输入新手机号' : '请输入新邮箱地址'"
            v-model="newAccount" @blur="validateNewAccount">
          <div v-if="newAccountError" class="error-message">{{ newAccountError }}</div>
        </div>

        <button class="submit-btn" :disabled="!canSubmit" @click="submitChange">
          确认修改
        </button>
      </div>

      <!-- 完成 -->
      <div v-if="step === 2" class="step-content">
        <div class="success-message">
          <span class="success-icon">✅</span>
          <p>{{ mode === 'phone' ? '手机号更换成功！' : (hasEmail ? '邮箱更换成功！' : '邮箱绑定成功！') }}</p>
        </div>
        <button class="submit-btn" @click="handleFinish">完成</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onBeforeUnmount } from 'vue'
import { useUserInfoStore } from '@/stores/userInfo'
import { sendSMSCodeService, changeAccountService } from '@/api/user'
import { ElMessage } from 'element-plus'

const props = defineProps({
  mode: { type: String, default: 'phone' }  // 'phone' | 'email'
})

const emit = defineEmits(['close', 'updated'])

const userStore = useUserInfoStore()

const step = ref(1)
const verifyMethod = ref('phone')
const code = ref('')
const newAccount = ref('')
const isCounting = ref(false)
const countdown = ref(0)
const timer = ref(null)
const newAccountError = ref('')
const currentMode = ref(props.mode)

const userPhone = computed(() => userStore.currentUser?.phone || '')
const userEmail = computed(() => userStore.currentUser?.email || '')
const hasEmail = computed(() => !!userEmail.value && userEmail.value.indexOf('@temp.com') === -1)
const isBindMode = computed(() => !hasEmail.value && currentMode.value === 'email')

const formattedPhone = computed(() => {
  const p = userPhone.value
  return p && p.length === 11 ? p.substring(0, 3) + '****' + p.substring(7) : ''
})
const formattedEmail = computed(() => {
  const e = userEmail.value
  if (!e) return ''
  const at = e.indexOf('@')
  return at > 0 ? e.substring(0, 2) + '***' + e.substring(at) : e
})

const mode = computed(() => currentMode.value)

const canSendCode = computed(() => {
  if (isCounting.value) return false
  return verifyMethod.value === 'phone' ? !!userPhone.value : !!userEmail.value
})

const canSubmit = computed(() => {
  if (!code.value || code.value.length < 6) return false
  if (!newAccount.value) return false
  if (newAccountError.value) return false
  return true
})

const isEmail = str => /^[\w.+-]+@[\w-]+\.[\w.]+$/.test(str)

const switchMode = (m) => {
  currentMode.value = m
  code.value = ''
  newAccount.value = ''
  newAccountError.value = ''
  if (m === 'phone') {
    verifyMethod.value = userEmail.value ? 'email' : 'phone'
  } else {
    verifyMethod.value = userPhone.value ? 'phone' : 'email'
  }
}

const getVerifyTarget = () => {
  return verifyMethod.value === 'phone' ? userPhone.value : userEmail.value
}

const sendCode = async () => {
  const target = getVerifyTarget()
  if (!target) return

  try {
    const result = await sendSMSCodeService(target, 'change_account')
    if (result.code === 0) {
      isCounting.value = true
      countdown.value = 60
      timer.value = setInterval(() => {
        countdown.value--
        if (countdown.value <= 0) {
          clearInterval(timer.value)
          isCounting.value = false
        }
      }, 1000)
      ElMessage.success(isEmail(target) ? '验证码已发送至邮箱' : '验证码发送成功')
    } else {
      ElMessage.error(result.msg || '验证码发送失败')
    }
  } catch {
    ElMessage.error('验证码发送失败')
  }
}

const validateNewAccount = () => {
  if (!newAccount.value) {
    newAccountError.value = mode.value === 'phone' ? '请输入新手机号' : '请输入新邮箱地址'
  } else if (mode.value === 'phone' && !/^1[3-9]\d{9}$/.test(newAccount.value)) {
    newAccountError.value = '请输入正确的手机号'
  } else if (mode.value === 'email' && !isEmail(newAccount.value)) {
    newAccountError.value = '请输入正确的邮箱地址'
  } else {
    newAccountError.value = ''
  }
}

const submitChange = async () => {
  validateNewAccount()
  if (!canSubmit.value) return

  try {
    const requestData = {
      verifyMethod: verifyMethod.value,
      code: code.value,
      newPhone: mode.value === 'phone' ? newAccount.value : null,
      newEmail: mode.value === 'email' ? newAccount.value : null
    }

    const result = await changeAccountService(requestData)
    if (result.code === 0) {
      // 更新前端 store
      const user = userStore.currentUser
      if (result.data.phone) {
        user.phone = result.data.phone
        userStore.setInfo(user)
        localStorage.setItem('phone', result.data.phone)
        localStorage.setItem('userInfo', JSON.stringify(user))
      }
      if (result.data.email) {
        user.email = result.data.email
        userStore.setInfo(user)
        localStorage.setItem('userInfo', JSON.stringify(user))
      }
      step.value = 2
      emit('updated')
    } else {
      ElMessage.error(result.msg || '修改失败')
    }
  } catch {
    ElMessage.error('修改失败')
  }
}

const handleFinish = () => {
  emit('close')
}

onBeforeUnmount(() => {
  if (timer.value) clearInterval(timer.value)
})
</script>

<style scoped>
.change-account-overlay {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1100;
}
.change-account-modal {
  position: relative;
  background: #fff;
  border-radius: 12px;
  padding: 30px;
  width: 450px;
  max-width: 90%;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.2);
}
.close-btn {
  position: absolute;
  top: 12px; right: 15px;
  background: none;
  border: none;
  font-size: 22px;
  cursor: pointer;
  color: #999;
}
.close-btn:hover { color: #ff4d4f; }
h3 {
  text-align: center;
  color: #333;
  margin-bottom: 18px;
  font-size: 1.3rem;
}
.mode-tabs {
  display: flex;
  justify-content: center;
  gap: 10px;
  margin-bottom: 20px;
}
.mode-tabs button {
  padding: 8px 24px;
  border: 1px solid #8ec5fc;
  background: #fff;
  color: #8ec5fc;
  border-radius: 20px;
  cursor: pointer;
  font-size: 0.9rem;
  transition: all 0.2s;
}
.mode-tabs button.active {
  background: linear-gradient(120deg, #e0c3fc 0%, #8ec5fc 100%);
  color: #fff;
  border-color: transparent;
}
.step-content { margin-top: 16px; }
.verify-method { margin-bottom: 16px; }
.hint { font-size: 0.85rem; color: #666; margin-bottom: 10px; text-align: center; }
.method-options {
  display: flex;
  gap: 10px;
  justify-content: center;
}
.method-btn {
  padding: 8px 18px;
  border: 1px solid #ff85a2;
  background: #fff;
  color: #ff85a2;
  border-radius: 20px;
  cursor: pointer;
  font-size: 0.85rem;
  transition: all 0.2s;
}
.method-btn.active {
  background: #ff85a2;
  color: #fff;
}
.method-btn:disabled {
  border-color: #ddd;
  color: #ccc;
  cursor: not-allowed;
}
.code-group {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
}
.code-group input {
  flex: 1;
  padding: 10px 12px;
  border: 1px solid #ddd;
  border-radius: 6px;
  font-size: 0.95rem;
}
.send-btn {
  white-space: nowrap;
  padding: 10px 16px;
  background: #ff85a2;
  color: #fff;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 0.85rem;
  transition: background 0.2s;
}
.send-btn:disabled { background: #ccc; cursor: not-allowed; }
.send-btn:hover:not(:disabled) { background: #e83e8c; }
.input-group { margin-bottom: 16px; }
.input-label {
  display: block;
  font-size: 0.85rem;
  color: #666;
  margin-bottom: 6px;
}
.input-group input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #ddd;
  border-radius: 6px;
  font-size: 0.95rem;
  box-sizing: border-box;
}
.submit-btn {
  width: 100%;
  padding: 10px;
  background: linear-gradient(120deg, #e0c3fc 0%, #8ec5fc 100%);
  color: #fff;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 1rem;
  margin-top: 8px;
}
.submit-btn:disabled { background: #ccc; cursor: not-allowed; }
.error-message {
  color: #ff4d4f;
  font-size: 0.8rem;
  margin-top: 4px;
}
.success-message {
  text-align: center;
  padding: 20px 0;
}
.success-icon { font-size: 48px; display: block; margin-bottom: 12px; }
.success-message p { color: #333; margin: 6px 0; }
</style>
