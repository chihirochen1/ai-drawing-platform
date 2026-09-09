<template>
  <div class="login-page">
    <!-- 粒子动画画布 -->
    <canvas ref="particleCanvas" class="particles-canvas"></canvas>

    <!-- 登录卡片 -->
    <div class="login-card">
      <div class="login-card-inner">
        <!-- Logo / 头部 -->
        <div class="login-header">
          <h1>Welcome !</h1>
          <p>请登录以继续使用 AI Drawing</p>
        </div>

        <!-- 登录/注册标签切换 -->
        <el-tabs v-model="activeTab" class="login-tabs" :stretch="true">
          <el-tab-pane label="登录" name="login">
            <form class="login-form" @submit.prevent="handleLogin">
              <!-- 邮箱/账号 -->
              <div
                class="form-field"
                :class="{
                  active: loginFocus.username || loginForm.username,
                  invalid: loginSubmitted && !loginForm.username
                }"
              >
                <input
                  id="login-username"
                  v-model="loginForm.username"
                  type="text"
                  class="form-input"
                  @focus="loginFocus.username = true"
                  @blur="loginFocus.username = false"
                />
                <label for="login-username">账号</label>
                <span v-if="loginSubmitted && !loginForm.username" class="error-message">
                  请输入账号
                </span>
              </div>

              <!-- 密码 -->
              <div
                class="form-field"
                :class="{
                  active: loginFocus.password || loginForm.password,
                  invalid: loginSubmitted && !loginForm.password
                }"
              >
                <input
                  id="login-password"
                  v-model="loginForm.password"
                  :type="showLoginPassword ? 'text' : 'password'"
                  class="form-input"
                  @focus="loginFocus.password = true"
                  @blur="loginFocus.password = false"
                />
                <label for="login-password">密码</label>
                <button
                  type="button"
                  class="toggle-password"
                  :aria-label="showLoginPassword ? '隐藏密码' : '显示密码'"
                  @click="showLoginPassword = !showLoginPassword"
                >
                  <el-icon v-if="showLoginPassword"><View /></el-icon>
                  <el-icon v-else><Hide /></el-icon>
                </button>
              </div>

              <!-- 记住登录 & 忘记密码 -->
              <div class="form-options">
                <label class="remember-me">
                  <input v-model="loginForm.remember" type="checkbox" />
                  <span class="checkmark"></span>
                  记住登录
                </label>
                <a class="forgot-password" @click="showForgotDialog = true">忘记密码？</a>
              </div>

              <!-- 登录按钮 -->
              <button
                type="submit"
                class="login-button"
                :disabled="loginLoading"
              >
                <span v-if="loginLoading" class="btn-loading">
                  <span class="spinner"></span>
                  登录中...
                </span>
                <span v-else>登 录</span>
              </button>
            </form>
          </el-tab-pane>

          <el-tab-pane label="注册" name="register">
            <form class="login-form" @submit.prevent="handleRegister">
              <!-- 账号 -->
              <div
                class="form-field"
                :class="{
                  active: registerFocus.username || registerForm.username,
                  invalid: registerSubmitted && !registerForm.username
                }"
              >
                <input
                  id="reg-username"
                  v-model="registerForm.username"
                  type="text"
                  class="form-input"
                  @focus="registerFocus.username = true"
                  @blur="registerFocus.username = false"
                />
                <label for="reg-username">账号</label>
                <span v-if="registerSubmitted && !registerForm.username" class="error-message">
                  请输入账号（至少3位）
                </span>
              </div>

              <!-- 昵称 -->
              <div
                class="form-field"
                :class="{
                  active: registerFocus.nickname || registerForm.nickname,
                  invalid: registerSubmitted && !registerForm.nickname
                }"
              >
                <input
                  id="reg-nickname"
                  v-model="registerForm.nickname"
                  type="text"
                  class="form-input"
                  @focus="registerFocus.nickname = true"
                  @blur="registerFocus.nickname = false"
                />
                <label for="reg-nickname">昵称</label>
                <span v-if="registerSubmitted && !registerForm.nickname" class="error-message">
                  请输入昵称
                </span>
              </div>

              <!-- 密码 -->
              <div
                class="form-field"
                :class="{
                  active: registerFocus.password || registerForm.password,
                  invalid: registerSubmitted && (!registerForm.password || registerForm.password.length < 6)
                }"
              >
                <input
                  id="reg-password"
                  v-model="registerForm.password"
                  :type="showRegPassword ? 'text' : 'password'"
                  class="form-input"
                  @focus="registerFocus.password = true"
                  @blur="registerFocus.password = false"
                />
                <label for="reg-password">密码</label>
                <button
                  type="button"
                  class="toggle-password"
                  :aria-label="showRegPassword ? '隐藏密码' : '显示密码'"
                  @click="showRegPassword = !showRegPassword"
                >
                  <el-icon v-if="showRegPassword"><View /></el-icon>
                  <el-icon v-else><Hide /></el-icon>
                </button>
              </div>

              <!-- 确认密码 -->
              <div
                class="form-field"
                :class="{
                  active: registerFocus.confirmPassword || registerForm.confirmPassword,
                  invalid: registerSubmitted && registerForm.confirmPassword !== registerForm.password
                }"
              >
                <input
                  id="reg-confirm"
                  v-model="registerForm.confirmPassword"
                  :type="showRegConfirm ? 'text' : 'password'"
                  class="form-input"
                  @focus="registerFocus.confirmPassword = true"
                  @blur="registerFocus.confirmPassword = false"
                />
                <label for="reg-confirm">确认密码</label>
                <button
                  type="button"
                  class="toggle-password"
                  :aria-label="showRegConfirm ? '隐藏密码' : '显示密码'"
                  @click="showRegConfirm = !showRegConfirm"
                >
                  <el-icon v-if="showRegConfirm"><View /></el-icon>
                  <el-icon v-else><Hide /></el-icon>
                </button>
                <span
                  v-if="registerSubmitted && registerForm.confirmPassword !== registerForm.password"
                  class="error-message"
                >
                  两次输入的密码不一致
                </span>
              </div>

              <!-- 注册按钮 -->
              <button
                type="submit"
                class="login-button register-btn"
                :disabled="registerLoading"
              >
                <span v-if="registerLoading" class="btn-loading">
                  <span class="spinner"></span>
                  注册中...
                </span>
                <span v-else>注 册</span>
              </button>
            </form>
          </el-tab-pane>
        </el-tabs>

        <!-- 社交账号登录 -->
        <div class="separator">
          <span>或通过以下方式登录</span>
        </div>

        <div class="social-login">
          <button class="social-button github" aria-label="GitHub登录">
            <svg viewBox="0 0 24 24" fill="currentColor" width="18" height="18">
              <path d="M12 0C5.374 0 0 5.373 0 12c0 5.302 3.438 9.8 8.207 11.387.599.111.793-.261.793-.577v-2.234c-3.338.726-4.033-1.416-4.033-1.416-.546-1.387-1.333-1.756-1.333-1.756-1.089-.745.083-.729.083-.729 1.205.084 1.839 1.237 1.839 1.237 1.07 1.834 2.807 1.304 3.492.997.107-.775.418-1.305.762-1.604-2.665-.305-5.467-1.334-5.467-5.931 0-1.311.469-2.381 1.236-3.221-.124-.303-.535-1.524.117-3.176 0 0 1.008-.322 3.301 1.23A11.509 11.509 0 0112 5.803c1.02.005 2.047.138 3.006.404 2.291-1.552 3.297-1.23 3.297-1.23.653 1.653.242 2.874.118 3.176.77.84 1.235 1.911 1.235 3.221 0 4.609-2.807 5.624-5.479 5.921.43.372.823 1.102.823 2.222v3.293c0 .319.192.694.801.576C20.566 21.797 24 17.3 24 12c0-6.627-5.373-12-12-12z"/>
            </svg>
          </button>
          <button class="social-button twitter" aria-label="Twitter登录">
            <svg viewBox="0 0 24 24" fill="currentColor" width="18" height="18">
              <path d="M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231zm-1.161 17.52h1.833L7.084 4.126H5.117z"/>
            </svg>
          </button>
          <button class="social-button wechat" aria-label="微信登录">
            <svg viewBox="0 0 24 24" fill="currentColor" width="18" height="18">
              <path d="M8.691 2.188C3.891 2.188 0 5.476 0 9.53c0 2.212 1.17 4.203 3.002 5.55a.59.59 0 01.213.665l-.39 1.48c-.019.07-.048.141-.048.213 0 .163.13.295.29.295a.326.326 0 00.167-.054l1.903-1.114a.864.864 0 01.717-.098 10.16 10.16 0 002.837.403c.276 0 .543-.027.811-.05-.857-2.578.157-4.972 1.932-6.446 1.703-1.415 3.882-1.98 5.853-1.838-.576-3.583-4.196-6.348-8.596-6.348zM5.785 5.991c.642 0 1.162.529 1.162 1.18a1.17 1.17 0 01-1.162 1.178A1.17 1.17 0 014.623 7.17c0-.651.52-1.18 1.162-1.18zm5.813 0c.642 0 1.162.529 1.162 1.18a1.17 1.17 0 01-1.162 1.178 1.17 1.17 0 01-1.162-1.178c0-.651.52-1.18 1.162-1.18zm5.34 2.867c-1.797-.052-3.746.512-5.28 1.786-1.72 1.428-2.687 3.72-1.78 6.22.942 2.453 3.666 4.229 6.884 4.229.826 0 1.622-.12 2.361-.336a.722.722 0 01.598.082l1.584.926a.272.272 0 00.14.047c.134 0 .24-.111.24-.247 0-.06-.023-.12-.038-.177l-.327-1.233a.582.582 0 01-.023-.156.49.49 0 01.201-.398C23.024 18.48 24 16.82 24 14.98c0-3.21-2.931-5.952-7.062-6.122zm-3.998 2.526c.53 0 .962.44.962.982a.972.972 0 01-.962.98.972.972 0 01-.962-.98c0-.542.432-.982.962-.982zm4.724 0c.531 0 .963.44.963.982a.972.972 0 01-.963.98.972.972 0 01-.963-.98c0-.542.432-.982.963-.982z"/>
            </svg>
          </button>
        </div>

        <p class="signup-prompt">
          还没有账号？
          <a @click="activeTab = 'register'">立即注册</a>
        </p>
      </div>
    </div>

    <!-- 忘记密码弹窗 -->
    <el-dialog v-model="showForgotDialog" title="忘记密码" width="400px" :close-on-click-modal="false">
      <el-form :model="forgotForm" label-position="top">
        <el-form-item label="请输入注册时使用的账号">
          <el-input v-model="forgotForm.username" placeholder="请输入账号" />
        </el-form-item>
        <el-alert
          v-if="forgotMsg"
          :title="forgotMsg"
          type="info"
          :closable="false"
          style="margin-bottom: 8px"
        />
      </el-form>
      <template #footer>
        <el-button @click="showForgotDialog = false">取消</el-button>
        <el-button type="primary" @click="handleForgot">重置密码</el-button>
      </template>
    </el-dialog>

    <!-- 底部版权 -->
    <div class="login-footer">
      <span>AI Drawing Platform © 2026</span>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import { View, Hide } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()

// ===== Tab & 提交状态 =====
const activeTab = ref('login')
const loginLoading = ref(false)
const registerLoading = ref(false)
const loginSubmitted = ref(false)
const registerSubmitted = ref(false)
const showForgotDialog = ref(false)
const forgotMsg = ref('')

// ===== 焦点状态（浮动标签） =====
const loginFocus = reactive({ username: false, password: false })
const registerFocus = reactive({ username: false, nickname: false, password: false, confirmPassword: false })

// ===== 密码可见性 =====
const showLoginPassword = ref(false)
const showRegPassword = ref(false)
const showRegConfirm = ref(false)

// ===== 表单数据 =====
const loginForm = reactive({
  username: '',
  password: '',
  remember: false
})

const registerForm = reactive({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: ''
})

const forgotForm = reactive({
  username: ''
})

// ===== Canvas 粒子系统 =====
const particleCanvas = ref(null)
let animationId = null
let particles = []
let ctx = null

class Particle {
  constructor(canvas) {
    this.x = Math.random() * canvas.width
    this.y = Math.random() * canvas.height
    this.size = Math.random() * 3 + 1
    this.speedX = (Math.random() - 0.5) * 0.5
    this.speedY = (Math.random() - 0.5) * 0.5
    const alpha = Math.random() * 0.15 + 0.03
    const hue = Math.random() > 0.5 ? 230 : 250
    this.color = `hsla(${hue}, 80%, 50%, ${alpha})`
    this.canvas = canvas
  }

  update() {
    this.x += this.speedX
    this.y += this.speedY
    if (this.x > this.canvas.width) this.x = 0
    else if (this.x < 0) this.x = this.canvas.width
    if (this.y > this.canvas.height) this.y = 0
    else if (this.y < 0) this.y = this.canvas.height
  }

  draw(ctx) {
    ctx.fillStyle = this.color
    ctx.beginPath()
    ctx.arc(this.x, this.y, this.size, 0, Math.PI * 2)
    ctx.fill()
  }
}

const initParticles = () => {
  const canvas = particleCanvas.value
  if (!canvas) return
  ctx = canvas.getContext('2d')
  resizeCanvas()
  window.addEventListener('resize', resizeCanvas)

  const particleCount = Math.min(100, Math.floor((canvas.width * canvas.height) / 15000))
  particles = Array.from({ length: particleCount }, () => new Particle(canvas))

  const animate = () => {
    if (!ctx) return
    ctx.clearRect(0, 0, canvas.width, canvas.height)
    for (const p of particles) {
      p.update()
      p.draw(ctx)
    }
    animationId = requestAnimationFrame(animate)
  }
  animate()
}

const resizeCanvas = () => {
  const canvas = particleCanvas.value
  if (!canvas) return
  canvas.width = window.innerWidth
  canvas.height = window.innerHeight
}

const destroyParticles = () => {
  if (animationId) cancelAnimationFrame(animationId)
  window.removeEventListener('resize', resizeCanvas)
  particles = []
  ctx = null
}

// ===== 表单校验 =====
const validateLoginForm = () => {
  loginSubmitted.value = true
  return loginForm.username.trim() && loginForm.password.trim()
}

const validateRegisterForm = () => {
  registerSubmitted.value = true
  const { username, nickname, password, confirmPassword } = registerForm
  return (
    username.trim().length >= 3 &&
    nickname.trim() &&
    password.trim().length >= 6 &&
    confirmPassword === password
  )
}

// ===== 登录 =====
const handleLogin = async () => {
  if (!validateLoginForm()) return

  loginLoading.value = true
  try {
    await userStore.doLogin({
      username: loginForm.username,
      password: loginForm.password,
      remember: loginForm.remember
    })
    ElMessage.success('登录成功，欢迎回来！')
    router.push('/square')
  } catch {
    // 错误已在拦截器中处理
  } finally {
    loginLoading.value = false
  }
}

// ===== 注册 =====
const handleRegister = async () => {
  if (!validateRegisterForm()) return

  registerLoading.value = true
  try {
    await userStore.doRegister({
      username: registerForm.username,
      password: registerForm.password,
      nickname: registerForm.nickname,
      remember: loginForm.remember
    })
    ElMessage.success('注册成功，欢迎加入！')
    router.push('/square')
  } catch {
    // 错误已在拦截器中处理
  } finally {
    registerLoading.value = false
  }
}

// ===== 忘记密码（演示逻辑） =====
const handleForgot = () => {
  if (!forgotForm.username) {
    forgotMsg.value = '请输入账号'
    return
  }
  forgotMsg.value = `演示：账号「${forgotForm.username}」的密码已重置为默认密码「123456」，请登录后修改。`
}

// ===== 清除校验状态 =====
watch(activeTab, () => {
  loginSubmitted.value = false
  registerSubmitted.value = false
})

// ===== 生命周期 =====
onMounted(() => {
  nextTick(() => {
    initParticles()
  })
})

onUnmounted(() => {
  destroyParticles()
})
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

// ===== 页面容器 =====
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #f0f4ff 0%, #f8f9fc 50%, #eef1ff 100%);
  position: relative;
  overflow: hidden;
  font-family: $font-family;
}

// ===== 粒子画布 =====
.particles-canvas {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
}

// ===== 卡片 =====
.login-card {
  width: 460px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border-radius: 24px;
  padding: 48px 44px 32px;
  box-shadow:
    0 4px 24px rgba(67, 97, 238, 0.06),
    0 12px 48px rgba(0, 0, 0, 0.06),
    0 0 0 1px rgba(255, 255, 255, 0.8);
  position: relative;
  z-index: 1;
  animation: cardIn 0.7s cubic-bezier(0.22, 1, 0.36, 1);
}

@keyframes cardIn {
  from {
    opacity: 0;
    transform: translateY(24px) scale(0.97);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

@keyframes fadeSlideUp {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.login-card-inner {
  animation: fadeSlideUp 0.5s 0.15s both;
}

// ===== 头部 =====
.login-header {
  text-align: center;
  margin-bottom: 12px;

  h1 {
    font-size: 30px;
    font-weight: 700;
    background: linear-gradient(135deg, $primary-color, $accent-color);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
    letter-spacing: -0.5px;
  }

  p {
    font-size: $font-size-sm;
    color: $text-secondary;
    margin-top: 6px;
  }
}

// ===== Tabs =====
.login-tabs {
  :deep(.el-tabs__nav-wrap::after) {
    height: 1px;
  }

  :deep(.el-tabs__item) {
    font-size: $font-size-lg;
    font-weight: 500;
  }
}

// ===== 表单字段（浮动标签） =====
.login-form {
  display: flex;
  flex-direction: column;
  gap: 4px; // 由 .form-field 的 padding-top 提供主要间距，避免叠加导致过大
}

.form-field {
  position: relative;
  // 顶部预留浮动标签空间，输入框整体下移，避免聚焦时标签被遮挡
  padding-top: 20px;

  label {
    position: absolute;
    left: 14px;
    top: calc(20px + 25px); // 20px 顶部留白 + 50px 输入框高度的一半
    transform: translateY(-50%);
    font-size: $font-size-md;
    color: $text-placeholder;
    pointer-events: none;
    transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
    background: transparent;
    padding: 0 4px;
  }

  &.active label {
    top: 20px; // 正好压在输入框上边框（顶部留白 20px 处），形成缺口效果
    transform: translateY(-50%);
    font-size: $font-size-xs;
    color: $primary-color;
    background: #fff;
  }

  &.invalid label {
    color: $danger-color;
  }
}

.form-input {
  width: 100%;
  height: 50px;
  padding: 0 48px 0 16px;
  font-size: $font-size-md;
  font-family: $font-family;
  color: $text-primary;
  background: transparent;
  border: 1.5px solid $border-color;
  border-radius: 12px;
  outline: none;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;

  &:hover {
    border-color: $primary-light;
  }

  &:focus {
    border-color: $primary-color;
    box-shadow: 0 0 0 3px rgba(67, 97, 238, 0.08);
  }

  .form-field.invalid & {
    border-color: $danger-color;
    box-shadow: 0 0 0 3px rgba(239, 68, 68, 0.06);
  }
}

// 密码可见性切换
.toggle-password {
  position: absolute;
  right: 12px;
  top: calc(20px + 25px); // 与输入框垂直中心对齐（20px 顶部留白 + 输入框高度一半）
  transform: translateY(-50%);
  background: none;
  border: none;
  cursor: pointer;
  color: $text-placeholder;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 4px;
  border-radius: 6px;
  transition: color 0.15s, background 0.15s;

  &:hover {
    color: $text-secondary;
    background: $bg-color;
  }
}

// 错误提示
.error-message {
  position: absolute;
  bottom: -18px;
  left: 4px;
  font-size: $font-size-xs;
  color: $danger-color;
  animation: fadeSlideUp 0.2s ease;
}

// ===== 记住登录 & 忘记密码 =====
.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 20px; // 与输入框浮动标签留白对齐，统一垂直节奏（gap 4px + 20px = 24px）
}

.remember-me {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: $font-size-sm;
  color: $text-secondary;
  cursor: pointer;
  user-select: none;

  input[type="checkbox"] {
    display: none;
  }

  .checkmark {
    width: 18px;
    height: 18px;
    border: 1.5px solid $border-color;
    border-radius: 5px;
    display: flex;
    align-items: center;
    justify-content: center;
    transition: all 0.15s ease;
    flex-shrink: 0;

    &::after {
      content: '';
      width: 5px;
      height: 9px;
      border: solid #fff;
      border-width: 0 2px 2px 0;
      transform: rotate(45deg) scale(0);
      transition: transform 0.12s ease;
      margin-top: -2px;
    }
  }

  input:checked + .checkmark {
    background: $primary-color;
    border-color: $primary-color;

    &::after {
      transform: rotate(45deg) scale(1);
    }
  }
}

.forgot-password {
  font-size: $font-size-sm;
  color: $primary-color;
  cursor: pointer;
  transition: color 0.15s;

  &:hover {
    color: $primary-dark;
    text-decoration: underline;
  }
}

// ===== 提交按钮 =====
.login-button {
  width: 100%;
  height: 48px;
  margin-top: 20px; // 与上方元素统一 24px 间距（gap 4px + 20px）
  border: none;
  border-radius: 12px;
  background: linear-gradient(135deg, $primary-color, $accent-color);
  color: #fff;
  font-size: $font-size-lg;
  font-weight: 600;
  letter-spacing: 4px;
  cursor: pointer;
  box-shadow: 0 4px 16px rgba(67, 97, 238, 0.25);
  transition: all 0.25s ease;
  position: relative;
  overflow: hidden;

  &:hover:not(:disabled) {
    transform: translateY(-1px);
    box-shadow: 0 6px 24px rgba(67, 97, 238, 0.35);
  }

  &:active:not(:disabled) {
    transform: translateY(0);
  }

  &:disabled {
    opacity: 0.7;
    cursor: not-allowed;
    transform: none;
  }
}

.register-btn {
  background: linear-gradient(135deg, $success-color, #34d399);
  box-shadow: 0 4px 16px rgba(16, 185, 129, 0.25);

  &:hover:not(:disabled) {
    box-shadow: 0 6px 24px rgba(16, 185, 129, 0.35);
  }
}

.btn-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  letter-spacing: 2px;
}

// 旋转动画
.spinner {
  width: 18px;
  height: 18px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

// ===== 分隔线 =====
.separator {
  display: flex;
  align-items: center;
  margin: 24px 0 20px;

  &::before,
  &::after {
    content: '';
    flex: 1;
    height: 1px;
    background: linear-gradient(
      to right,
      transparent,
      $border-color,
      transparent
    );
  }

  span {
    padding: 0 14px;
    font-size: $font-size-xs;
    color: $text-placeholder;
    white-space: nowrap;
  }
}

// ===== 社交登录按钮 =====
.social-login {
  display: flex;
  justify-content: center;
  gap: 16px;
}

.social-button {
  width: 44px;
  height: 44px;
  border: 1.5px solid $border-color;
  border-radius: 12px;
  background: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s ease;
  color: $text-secondary;

  &:hover {
    transform: translateY(-2px);
  }

  &.github:hover {
    border-color: #333;
    color: #333;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  }

  &.twitter:hover {
    border-color: #1da1f2;
    color: #1da1f2;
    box-shadow: 0 4px 12px rgba(29, 161, 242, 0.15);
  }

  &.wechat:hover {
    border-color: #07c160;
    color: #07c160;
    box-shadow: 0 4px 12px rgba(7, 193, 96, 0.15);
  }
}

// ===== 注册提示 =====
.signup-prompt {
  text-align: center;
  margin-top: 20px;
  font-size: $font-size-sm;
  color: $text-secondary;

  a {
    color: $primary-color;
    cursor: pointer;
    font-weight: 500;
    transition: color 0.15s;

    &:hover {
      color: $primary-dark;
      text-decoration: underline;
    }
  }
}

// ===== 底部版权 =====
.login-footer {
  position: absolute;
  bottom: 28px;
  z-index: 1;
  color: $text-placeholder;
  font-size: $font-size-xs;
}
</style>
