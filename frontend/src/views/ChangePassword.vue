<template>
  <Teleport to="body">
    <div class="change-password-overlay" @click.self="onOverlayClick">
      <el-form v-if="!completed" ref="passwordFormRef" class="password-form" :model="passwordForm"
        :rules="passwordRules">
        <el-form-item :label="isLoggedIn ? '手机号' : '账号'" prop="account">
          <el-input v-model="passwordForm.account"
            :placeholder="isLoggedIn ? '请输入与账号相同的手机号' : '请输入手机号或邮箱'"
            :disabled="isLoggedIn">
          </el-input>
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="passwordForm.newPassword" type="password"
            placeholder="只能包含数字,字母,下划线,点"></el-input>
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmNewPassword">
          <el-input v-model="passwordForm.confirmNewPassword" type="password"
            placeholder="请确认新密码"></el-input>
        </el-form-item>
        <el-form-item label="验证码" prop="code">
          <el-input v-model="passwordForm.code" placeholder="请输入验证码"></el-input>
        </el-form-item>
        <el-button class="getCodeBtn" type="primary" @click="getCode" :disabled="isCounting">
          {{ countdown > 0 ? `${countdown}s后重发` : '获取验证码' }}
        </el-button>
        <el-form-item>
          <el-button type="primary" @click="submitPasswordForm()">提交</el-button>
          <el-button type="danger" @click="resetPasswordForm()">重置</el-button>
          <el-button type="info" @click="cancelForm()">关闭</el-button>
        </el-form-item>
      </el-form>

      <!-- 完成提示 -->
      <div v-else class="password-form success-form">
        <div class="success-message">
          <span class="success-icon">✅</span>
          <p>密码重置成功！</p>
          <p v-if="!isLoggedIn">请使用新密码登录</p>
        </div>
        <el-button type="primary" @click="handleFinish">确认</el-button>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { ref, computed, onBeforeUnmount, watch } from 'vue'
import { useUserInfoStore } from '@/stores/userInfo'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import { useUpdatePasswordService, sendSMSCodeService, useResetPwdByCodeService } from '@/api/user'
import { useTokenStore } from '@/stores/token'

const props = defineProps({
  isLoggedIn: { type: Boolean, default: true }
})

const emit = defineEmits(['close'])

const tokenStore = useTokenStore()
const userStore = useUserInfoStore()
const router = useRouter()

const passwordFormRef = ref(null)
const completed = ref(false)

const isCounting = ref(false)
const countdown = ref(0)
const timer = ref(null)

const passwordForm = ref({
  account: '',
  code: '',
  newPassword: '',
  confirmNewPassword: ''
})

// 登录态下自动填充当前用户手机号
if (props.isLoggedIn) {
  const phone = userStore.currentUser?.phone || ''
  if (phone) {
    passwordForm.value.account = phone
  }
}

const isEmail = str => /^[\w.+-]+@[\w-]+\.[\w.]+$/.test(str)

const passwordRules = computed(() => {
  const rules = {
    account: [
      { required: true, message: props.isLoggedIn ? '请输入手机号' : '请输入手机号或邮箱', trigger: 'blur' },
      {
        validator: (rule, value, callback) => {
          if (props.isLoggedIn) {
            if (!/^1[3-9]\d{9}$/.test(value)) {
              callback(new Error('请输入正确的手机号'))
            } else if (value !== userStore.currentUser?.phone) {
              callback(new Error('请输入与注册账号相同的手机号'))
            } else {
              callback()
            }
          } else {
            if (/^1[3-9]\d{9}$/.test(value) || isEmail(value)) {
              callback()
            } else {
              callback(new Error('请输入正确的手机号或邮箱'))
            }
          }
        },
        trigger: 'blur'
      }
    ],
    code: [
      { required: true, message: '请输入验证码', trigger: 'blur' },
      { pattern: /^\d{6}$/, message: '请输入6位数字验证码', trigger: 'blur' }
    ],
    newPassword: [
      { required: true, message: '请输入新密码', trigger: 'blur' },
      {
        pattern: /^[a-zA-Z0-9_.]{5,16}$/,
        message: '密码需为5-16位字母、数字、下划线或小数点',
        trigger: 'blur'
      }
    ],
    confirmNewPassword: [
      { required: true, message: '请确认新密码', trigger: 'blur' },
      {
        validator: (rule, value, callback) => {
          if (value !== passwordForm.value.newPassword) {
            callback(new Error('两次输入密码不一致'))
          } else {
            callback()
          }
        },
        trigger: 'blur'
      }
    ]
  }
  return rules
})

const getCode = async () => {
  const account = passwordForm.value.account
  if (isCounting.value) return
  if (!account) {
    ElMessage.error(props.isLoggedIn ? '请输入手机号' : '请输入手机号或邮箱')
    return
  }
  if (props.isLoggedIn) {
    if (!/^1[3-9]\d{9}$/.test(account)) {
      ElMessage.error('请输入正确的手机号')
      return
    }
    if (account !== userStore.currentUser?.phone) {
      ElMessage.error('请输入与注册账号相同的手机号')
      return
    }
  } else {
    if (!/^1[3-9]\d{9}$/.test(account) && !isEmail(account)) {
      ElMessage.error('请输入正确的手机号或邮箱')
      return
    }
  }

  try {
    const result = await sendSMSCodeService(account, 'reset')
    if (result.code === 0) {
      ElMessage.success(isEmail(account) ? '验证码已发送至邮箱' : '验证码发送成功')
      isCounting.value = true
      countdown.value = 60
      timer.value = setInterval(() => {
        countdown.value--
        if (countdown.value <= 0) {
          clearInterval(timer.value)
          isCounting.value = false
        }
      }, 1000)
    } else {
      ElMessage.error(result.msg || '验证码发送失败')
    }
  } catch (error) {
    ElMessage.error(error.message || '验证码发送失败')
  }
}

const submitPasswordForm = () => {
  passwordFormRef.value.validate((valid) => {
    if (valid) {
      const doSubmit = props.isLoggedIn
        ? useUpdatePasswordService({
            newPassword: passwordForm.value.newPassword,
            confirmNewPassword: passwordForm.value.confirmNewPassword,
            code: passwordForm.value.code
          })
        : useResetPwdByCodeService({
            account: passwordForm.value.account,
            code: passwordForm.value.code,
            newPwd: passwordForm.value.newPassword,
            rePwd: passwordForm.value.confirmNewPassword
          })

      doSubmit.then(res => {
        if (res.code === 0) {
          completed.value = true
        } else {
          ElMessage.error(res.msg || '密码修改失败')
        }
      }).catch(() => {
        ElMessage.error('密码修改失败')
      })
    } else {
      ElMessage.error('请检查表单输入')
    }
  })
}

const resetPasswordForm = () => {
  passwordForm.value = {
    account: props.isLoggedIn ? (userStore.currentUser?.phone || '') : '',
    code: '',
    newPassword: '',
    confirmNewPassword: ''
  }
}

const cancelForm = () => {
  if (Object.values(passwordForm.value).every(value => !value)) {
    emit('close')
    return
  }
  ElMessageBox.confirm('取消将丢失未编辑信息，是否继续？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    resetPasswordForm()
    emit('close')
  }).catch(() => {
    ElMessage({ type: 'info', message: '已取消' })
  })
}

const onOverlayClick = () => {
  cancelForm()
}

const handleFinish = () => {
  if (props.isLoggedIn) {
    userStore.removeInfo()
    tokenStore.removeToken()
    router.push('/login')
    window.location.reload()
  } else {
    emit('close')
  }
}

onBeforeUnmount(() => {
  if (timer.value) clearInterval(timer.value)
})
</script>

<style scoped>
.change-password-overlay {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1100;
}

.password-form {
  width: 600px;
  height: 850px;
  border: 2px solid #35bdcf;
  box-shadow: 0 15px 25px rgba(96, 230, 56, 0.7);
  border-radius: 20px;
  background-image: url('../assets/images/changePasswordBG.jpg');
  background-size: cover;
  opacity: 0.9;
  z-index: 1000;
  position: relative;
}

:deep(.el-form-item) {
  position: relative;
  margin: 30px auto;
  width: 270px;
  top: 430px;
  left: 120px;
}

:deep(.el-form-item__label) {
  color: #333;
  font-weight: 500;
}

:deep(.password-form .el-form-item .el-input__inner) {
  border-radius: 25px !important;
}

:deep(.userInfo-form .el-form-item .el-input__inner:focus) {
  border-color: #ff69b4;
}

:deep(.el-form-item__error) {
  color: #ff4d4f;
  font-size: 0.8rem;
  text-align: center;
}

.getCodeBtn {
  position: relative;
  top: 410px;
  left: 470px;
  font-size: 10px;
  margin-left: -10px;
}

.getCodeBtn:hover {
  background-color: #ff69b4;
}

.password-form :deep(button) {
  background-color: #ff85a2;
  color: white;
  border: none;
  padding: 8px 15px;
  border-radius: 20px;
  cursor: pointer;
  transition: background-color 0.3s;
}

.password-form :deep(button):hover {
  background-color: #e83e8c;
}

/* 完成提示样式 */
.success-form {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding-top: 300px;
}
.success-message {
  text-align: center;
  margin-bottom: 24px;
}
.success-icon {
  font-size: 48px;
  display: block;
  margin-bottom: 12px;
}
.success-message p {
  color: #333;
  margin: 6px 0;
  font-size: 1rem;
}
</style>
