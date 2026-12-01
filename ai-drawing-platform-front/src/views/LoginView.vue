<template>
  <div class="login-page">
    <!-- 粒子动画画布 -->
    <canvas ref="particleCanvas" class="particles-canvas"></canvas>

    <!-- 登录卡片 -->
    <div class="login-card" :class="{ 'register-mode': activeTab === 'register' }">
      <div class="login-card-inner">
        <!-- Logo / 头部 -->
        <div class="login-header">
          <h1>{{ activeTab === 'login' ? '欢迎回来' : '创建账号' }}</h1>
          <!-- 注册页不显示副标题，用空段落保持标题与 Tab 的间距稳定 -->
          <p>{{ activeTab === 'login' ? '登录以继续使用 AI Drawing' : '创建你的账号' }}</p>
        </div>

        <!-- 登录/注册标签切换 -->
        <el-tabs v-model="activeTab" class="login-tabs">
          <el-tab-pane label="登录" name="login">
            <form class="login-form" @submit.prevent="handleLogin">
              <!-- 邮箱 -->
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
                <label for="login-username">邮箱</label>
                <span v-if="loginSubmitted && !loginForm.username" class="error-message">
                  请输入邮箱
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
                <span v-else>登录</span>
              </button>
            </form>
          </el-tab-pane>

          <el-tab-pane label="注册" name="register">
            <form class="login-form" @submit.prevent="handleRegister">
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

              <!-- 邮箱（即登录账号） -->
              <div
                class="form-field"
                :class="{
                  active: registerFocus.email || registerForm.email,
                  invalid: registerSubmitted && !registerForm.email
                }"
              >
                <input
                  id="reg-email"
                  v-model="registerForm.email"
                  type="email"
                  class="form-input"
                  @focus="registerFocus.email = true"
                  @blur="registerFocus.email = false"
                />
                <label for="reg-email">邮箱</label>
                <span v-if="registerSubmitted && !registerForm.email" class="error-message">
                  请输入邮箱
                </span>
              </div>

              <!-- 邮箱验证码 -->
              <div
                class="form-field"
                :class="{
                  active: registerFocus.code || registerForm.code,
                  invalid: registerSubmitted && !registerForm.code
                }"
              >
                <input
                  id="reg-code"
                  v-model="registerForm.code"
                  type="text"
                  maxlength="6"
                  class="form-input code-input"
                  @focus="registerFocus.code = true"
                  @blur="registerFocus.code = false"
                />
                <label for="reg-code">验证码</label>
                <button
                  type="button"
                  class="send-code-btn"
                  :disabled="codeCountdown > 0 || sendingCode"
                  @click="handleSendCode"
                >
                  {{ codeCountdown > 0 ? `${codeCountdown}s` : (sendingCode ? '发送中...' : '获取验证码') }}
                </button>
                <span v-if="registerSubmitted && !registerForm.code" class="error-message">
                  请输入验证码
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
                <span v-else>注册</span>
              </button>
            </form>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>

    <!-- 忘记密码弹窗 -->
    <el-dialog v-model="showForgotDialog" title="忘记密码" width="400px" :close-on-click-modal="false">
      <el-form :model="forgotForm" label-position="top">
        <el-form-item label="请输入注册时使用的邮箱">
          <el-input v-model="forgotForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="验证码">
          <el-input v-model="forgotForm.code" placeholder="请输入验证码" maxlength="6">
            <template #append>
              <el-button
                :disabled="forgotCountdown > 0 || forgotSending"
                @click="handleSendForgotCode"
              >
                {{ forgotCountdown > 0 ? `${forgotCountdown}s` : (forgotSending ? '发送中' : '获取验证码') }}
              </el-button>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="forgotForm.newPassword" type="password" show-password placeholder="至少6位" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showForgotDialog = false">取消</el-button>
        <el-button type="primary" :loading="forgotLoading" @click="handleForgot">重置密码</el-button>
      </template>
    </el-dialog>

    <!-- 滑块安全验证 -->
    <SliderCaptcha v-model:visible="sliderVisible" @success="onSliderSuccess" />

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
import { sendRegisterCode, resetPassword } from '@/api/auth'
import SliderCaptcha from '@/components/SliderCaptcha.vue'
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
const forgotLoading = ref(false)
const forgotSending = ref(false)
const forgotCountdown = ref(0)
let forgotTimer = null

// ===== 焦点状态（浮动标签） =====
const loginFocus = reactive({ username: false, password: false })
const registerFocus = reactive({ email: false, code: false, nickname: false, password: false, confirmPassword: false })

// 验证码发送状态与倒计时
const sendingCode = ref(false)
const codeCountdown = ref(0)
let codeTimer = null

// 滑块验证：发送验证码前必须通过
const sliderVisible = ref(false)
let pendingSend = null   // 滑块通过后要执行的发送函数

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
  email: '',
  code: '',
  nickname: '',
  password: '',
  confirmPassword: ''
})

const forgotForm = reactive({
  email: '',
  code: '',
  newPassword: ''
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
  const { email, code, nickname, password, confirmPassword } = registerForm
  const emailOk = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)
  return (
    emailOk &&
    code.trim().length === 6 &&
    nickname.trim() &&
    password.trim().length >= 6 &&
    confirmPassword === password
  )
}

// 发送注册验证码
const handleSendCode = () => {
  const email = registerForm.email.trim()
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    ElMessage.warning('请先填写正确的邮箱')
    return
  }
  pendingSend = async (captcha) => {
    sendingCode.value = true
    try {
      await sendRegisterCode({ email, ...captcha })
      ElMessage.success('验证码已发送，请查收邮件')
      codeCountdown.value = 60
      codeTimer = setInterval(() => {
        codeCountdown.value--
        if (codeCountdown.value <= 0) {
          clearInterval(codeTimer)
          codeTimer = null
        }
      }, 1000)
    } catch {
      // 错误已在拦截器中处理
    } finally {
      sendingCode.value = false
    }
  }
  sliderVisible.value = true
}

// 滑块验证通过 → 执行待发送的验证码请求
const onSliderSuccess = (captcha) => {
  sliderVisible.value = false
  if (pendingSend) {
    const fn = pendingSend
    pendingSend = null
    fn(captcha)
  }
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
      email: registerForm.email.trim(),
      code: registerForm.code.trim(),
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
const handleSendForgotCode = () => {
  const email = forgotForm.email.trim()
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    ElMessage.warning('请先填写正确的邮箱')
    return
  }
  pendingSend = async (captcha) => {
    forgotSending.value = true
    try {
      await sendRegisterCode({ email, ...captcha })
      ElMessage.success('验证码已发送，请查收邮件')
      forgotCountdown.value = 60
      forgotTimer = setInterval(() => {
        forgotCountdown.value--
        if (forgotCountdown.value <= 0) {
          clearInterval(forgotTimer)
          forgotTimer = null
        }
      }, 1000)
    } catch {
      // 错误已在拦截器中处理
    } finally {
      forgotSending.value = false
    }
  }
  sliderVisible.value = true
}

const handleForgot = async () => {
  const email = forgotForm.email.trim()
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    ElMessage.warning('请输入正确的邮箱')
    return
  }
  if (forgotForm.code.trim().length !== 6) {
    ElMessage.warning('请输入6位验证码')
    return
  }
  if (forgotForm.newPassword.length < 6) {
    ElMessage.warning('新密码不能少于6位')
    return
  }
  forgotLoading.value = true
  try {
    await resetPassword({
      email,
      code: forgotForm.code.trim(),
      newPassword: forgotForm.newPassword
    })
    ElMessage.success('密码重置成功，请用新密码登录')
    showForgotDialog.value = false
    forgotForm.email = ''
    forgotForm.code = ''
    forgotForm.newPassword = ''
  } catch {
    // 错误已在拦截器中处理
  } finally {
    forgotLoading.value = false
  }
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
  if (codeTimer) {
    clearInterval(codeTimer)
    codeTimer = null
  }
  if (forgotTimer) {
    clearInterval(forgotTimer)
    forgotTimer = null
  }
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
  // 奶油底 + 极淡的斜向纹理，替代原来的蓝紫渐变
  background-color: #FAF8F3;
  background-image: repeating-linear-gradient(
    45deg,
    rgba(20, 24, 28, 0.014) 0,
    rgba(20, 24, 28, 0.014) 1px,
    transparent 1px,
    transparent 9px
  );
  position: relative;
  overflow: hidden;
  font-family: $font-family;
}

// 粒子画布不再使用，保留节点以免脚本报错
.particles-canvas {
  display: none;
}

// ===== 卡片 =====
.login-card {
  // 主题色变量：注册面板切换为绿色系，其余保持默认紫色
  --ui-primary: #{$brand-sky};
  --ui-accent: #{$brand-sky};
  --ui-primary-dark: #{$primary-dark};
  --ui-glow: 19, 135, 192;
  --el-color-primary: #{$brand-sky};

  // 注册态改用暖橙光（色卡唯一强调色），与登录的海蓝形成区分
  &.register-mode {
    --ui-primary: #{$brand-orange};
    --ui-accent: #{$brand-orange};
    --ui-primary-dark: #BE3F09;
    --ui-glow: 244, 82, 13;
    --el-color-primary: #{$brand-orange};
  }

  width: 400px;
  background: #FFFFFF;
  border-radius: $border-radius-xl;
  border: 1px solid $border-color;
  padding: 36px 36px 28px;
  box-shadow: 0 1px 2px rgba(20, 24, 28, 0.04);
  position: relative;
  z-index: 1;
  animation: cardIn 0.35s ease-out;
}

@keyframes cardIn {
  from {
    opacity: 0;
    transform: translateY(8px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.login-card-inner {
  // 去掉了二级入场动画，避免层层浮现的"AI 感"
}

// ===== 头部 =====
.login-header {
  text-align: left;
  margin-bottom: 8px;

  h1 {
    font-size: 22px;
    font-weight: 600;
    color: $text-primary;
    letter-spacing: -0.3px;
    line-height: 1.3;
  }

  p {
    font-size: $font-size-sm;
    color: $text-secondary;
    margin-top: 4px;
  }
}

// ===== Tabs =====
.login-tabs {
  :deep(.el-tabs__nav-wrap::after) {
    height: 1px;
  }

  :deep(.el-tabs__item) {
    font-size: $font-size-md;
    font-weight: 500;
    height: 40px;
    line-height: 40px;
  }

  // 激活下划线颜色跟随主题变量（注册模式为绿色）
  :deep(.el-tabs__active-bar) {
    // 项目全局样式用 background 渐变覆盖了 active-bar，这里必须覆盖简写才能变色
    background: var(--ui-primary) !important;
  }

  :deep(.el-tabs__item.is-active) {
    color: var(--ui-primary) !important;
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
    left: 12px;
    top: calc(20px + 22px); // 20px 顶部留白 + 44px 输入框高度的一半
    transform: translateY(-50%);
    font-size: $font-size-md;
    color: $text-placeholder;
    pointer-events: none;
    transition: all $transition-fast;
    background: transparent;
    padding: 0 4px;
  }

  &.active label {
    top: 20px; // 正好压在输入框上边框（顶部留白 20px 处），形成缺口效果
    transform: translateY(-50%);
    font-size: $font-size-xs;
    color: var(--ui-primary);
    background: #fff;
  }

  &.invalid label {
    color: $danger-color;
  }
}

.form-input {
  width: 100%;
  height: 44px;
  padding: 0 44px 0 12px;
  font-size: $font-size-md;
  font-family: $font-family;
  color: $text-primary;
  background: #FFFFFF;
  border: 1px solid $border-color;
  border-radius: $border-radius-md;
  outline: none;
  transition: border-color $transition-fast, box-shadow $transition-fast;

  &:hover {
    border-color: #CFCBC2;
  }

  &:focus {
    border-color: var(--ui-primary);
    box-shadow: 0 0 0 3px rgba(var(--ui-glow), 0.12);
  }

  .form-field.invalid & {
    border-color: $danger-color;
    box-shadow: 0 0 0 3px rgba(188, 61, 46, 0.08);
  }
}

// 验证码输入框：右侧留出发送按钮空间
.code-input {
  padding-right: 116px;
}

// 发送验证码按钮
.send-code-btn {
  position: absolute;
  right: 12px;
  top: calc(20px + 22px);
  transform: translateY(-50%);
  background: none;
  border: none;
  cursor: pointer;
  color: var(--ui-primary);
  font-size: $font-size-sm;
  font-weight: 500;
  padding: 4px 8px;
  border-radius: 6px;
  transition: color 0.15s, background 0.15s;

  &:hover:not(:disabled) {
    background: rgba(var(--ui-glow), 0.08);
  }

  &:disabled {
    color: $text-placeholder;
    cursor: not-allowed;
  }
}

// 密码可见性切换
.toggle-password {
  position: absolute;
  right: 12px;
  top: calc(20px + 22px); // 与输入框垂直中心对齐（20px 顶部留白 + 44px 输入框高度一半）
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
    width: 16px;
    height: 16px;
    border: 1px solid #CFCBC2;
    border-radius: 3px;
    display: flex;
    align-items: center;
    justify-content: center;
    transition: background-color 0.12s, border-color 0.12s;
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
    background: var(--ui-primary);
    border-color: var(--ui-primary);

    &::after {
      transform: rotate(45deg) scale(1);
    }
  }
}

.forgot-password {
  font-size: $font-size-sm;
  color: var(--ui-primary);
  cursor: pointer;
  transition: color 0.15s;

  &:hover {
    color: var(--ui-primary-dark);
    text-decoration: underline;
  }
}

// ===== 提交按钮 =====
.login-button {
  width: 100%;
  height: 42px;
  margin-top: 20px;
  border: 1px solid $brand-sky;
  border-radius: $border-radius-md;
  background: $brand-sky;
  color: #fff;
  font-size: $font-size-md;
  font-weight: 500;
  letter-spacing: 0;
  cursor: pointer;
  transition: background-color $transition-fast, border-color $transition-fast;
  position: relative;
  overflow: hidden;

  &:hover:not(:disabled) {
    background: #0F6D9C;
    border-color: #0F6D9C;
  }

  &:active:not(:disabled) {
    background: #0C5B83;
    border-color: #0C5B83;
  }

  &:disabled {
    opacity: 0.6;
    cursor: not-allowed;
  }
}

// 注册按钮用暖橙光：与登录形成明确区分，也是色卡里唯一的强调色
.register-btn {
  background: $brand-orange;
  border-color: $brand-orange;

  &:hover:not(:disabled) {
    background: #D8480B;
    border-color: #D8480B;
  }

  &:active:not(:disabled) {
    background: #BE3F09;
    border-color: #BE3F09;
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

// ===== 底部版权 =====
.login-footer {
  position: absolute;
  bottom: 28px;
  z-index: 1;
  color: $text-placeholder;
  font-size: $font-size-xs;
}
</style>
