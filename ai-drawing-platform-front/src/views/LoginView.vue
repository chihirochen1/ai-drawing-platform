<template>
  <div class="login-page">
    <!-- 粒子动画画布 -->
    <canvas ref="particleCanvas" class="particles-canvas"></canvas>

    <!-- 登录卡片 -->
    <div class="login-card" :class="{ 'register-mode': activeTab === 'register' }">
      <div class="login-card-inner">
        <!-- Logo / 头部 -->
        <div class="login-header">
          <h1 class="welcome-title">
            <svg class="title-logo" viewBox="0 0 200 200" fill="none">
              <path d="M52 132 C30 112 34 72 62 60 C88 49 122 60 138 82 C154 104 158 130 140 142 C122 154 96 142 82 122 C70 104 74 84 92 76 C108 69 126 78 130 94" stroke="url(#title-logo-arta)" stroke-width="18" stroke-linecap="round"/>
              <circle cx="132" cy="96" r="11" fill="#22d3ee"/>
              <circle cx="132" cy="96" r="4" fill="#ffffff"/>
              <defs>
                <linearGradient id="title-logo-arta" x1="0" y1="0" x2="200" y2="200" gradientUnits="userSpaceOnUse">
                  <stop offset="0" stop-color="#4361ee"/>
                  <stop offset="0.5" stop-color="#8b5cf6"/>
                  <stop offset="1" stop-color="#22d3ee"/>
                </linearGradient>
              </defs>
            </svg>
            <span class="welcome-word">Welcome to</span>
            <span class="brand-arta">Arta</span>
            <span class="welcome-word">!</span>
          </h1>
          <!-- 注册页不显示副标题，用空段落保持标题与 Tab 的间距稳定 -->
          <p>{{ activeTab === 'login' ? '请登录以继续使用 Arta' : '' }}</p>
        </div>

        <!-- 登录/注册标签切换 -->
        <el-tabs v-model="activeTab" class="login-tabs" :stretch="true">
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
                <span v-else>登 录</span>
              </button>

              <!-- 切换到注册 -->
              <div class="form-switch">
                <span class="switch-tip">没有账号？</span>
                <a class="switch-link" @click="activeTab = 'register'">立即注册</a>
              </div>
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
                <span v-else>注 册</span>
              </button>

              <!-- 切换到登录 -->
              <div class="form-switch">
                <span class="switch-tip">已有账号？</span>
                <a class="switch-link" @click="activeTab = 'login'">立即登录</a>
              </div>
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
      <span>Arta © 2026</span>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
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
let canvasW = 0
let canvasH = 0
let lastTime = 0
let resizeTimer = null
let currentHue = 232
const pointer = { x: -9999, y: -9999, active: false }

// 粒子色相跟随主题：登录蓝紫 / 注册科技紫
const particleHue = computed(() => (activeTab.value === 'register' ? 262 : 232))

class Particle {
  constructor(w, h) {
    this.reset(w, h, true)
  }

  reset(w, h, anywhere = false) {
    this.depth = Math.random() * 0.8 + 0.2            // 视差深度：影响大小、速度与透明度
    this.isLarge = Math.random() < 0.14               // 少量大粒子带柔光晕
    this.size = 1.2 + this.depth * 3.4 + (this.isLarge ? 1.8 : 0)
    this.x = Math.random() * w
    this.y = anywhere ? Math.random() * h : h + this.size * 2
    const angle = Math.random() * Math.PI * 2
    const speed = 0.1 + this.depth * 0.22
    this.baseVx = Math.cos(angle) * speed
    this.baseVy = Math.sin(angle) * speed - 0.06      // 整体略微上浮
    this.vx = this.baseVx
    this.vy = this.baseVy
    this.baseAlpha = 0.12 + this.depth * 0.26
    // 每个粒子在主题色相上独立偏移，形成蓝-青-紫（或绿-青）的多彩层次
    this.hueOffset = (Math.random() - 0.45) * 78
    this.saturation = 70 + Math.random() * 25
    this.lightness = 58 + Math.random() * 12
    this.twinkle = Math.random() * Math.PI * 2
  }

  update(dt, w, h) {
    // 速度平滑回归基准值，避免鼠标吸引造成速度累积
    this.vx += (this.baseVx - this.vx) * 0.03 * dt
    this.vy += (this.baseVy - this.vy) * 0.03 * dt

    // 鼠标附近的粒子被轻轻吸引
    if (pointer.active) {
      const dx = pointer.x - this.x
      const dy = pointer.y - this.y
      const dist2 = dx * dx + dy * dy
      if (dist2 < 150 * 150 && dist2 > 1) {
        const dist = Math.sqrt(dist2)
        const pull = (1 - dist / 150) * 0.0025 * this.depth * dt
        this.vx += (dx / dist) * pull
        this.vy += (dy / dist) * pull
      }
    }

    // 限制最大速度，防止拖影
    const speed = Math.hypot(this.vx, this.vy)
    if (speed > 0.9) {
      this.vx = (this.vx / speed) * 0.9
      this.vy = (this.vy / speed) * 0.9
    }

    this.x += this.vx * dt
    this.y += this.vy * dt
    this.twinkle += 0.02 * dt

    // 越界回绕，保持粒子数量恒定
    if (this.x < -20) this.x = w + 20
    else if (this.x > w + 20) this.x = -20
    if (this.y < -20) this.y = h + 20
    else if (this.y > h + 20) this.y = -20
  }

  draw(ctx, hue) {
    const alpha = this.baseAlpha * (0.75 + 0.25 * Math.sin(this.twinkle))
    const h = hue + this.hueOffset
    // 大粒子先画一层柔光晕
    if (this.isLarge) {
      ctx.fillStyle = `hsla(${h}, ${this.saturation}%, ${this.lightness}%, ${alpha * 0.16})`
      ctx.beginPath()
      ctx.arc(this.x, this.y, this.size * 2.6, 0, Math.PI * 2)
      ctx.fill()
    }
    ctx.fillStyle = `hsla(${h}, ${this.saturation}%, ${this.lightness}%, ${alpha})`
    ctx.beginPath()
    ctx.arc(this.x, this.y, this.size, 0, Math.PI * 2)
    ctx.fill()
  }
}

// 邻近粒子之间绘制淡连线，形成网络感
const drawLinks = (hue) => {
  const maxDist = 130
  const maxDist2 = maxDist * maxDist
  for (let i = 0; i < particles.length; i++) {
    const a = particles[i]
    for (let j = i + 1; j < particles.length; j++) {
      const b = particles[j]
      const dx = a.x - b.x
      const dy = a.y - b.y
      const dist2 = dx * dx + dy * dy
      if (dist2 < maxDist2) {
        const alpha = (1 - Math.sqrt(dist2) / maxDist) * 0.1
        ctx.strokeStyle = `hsla(${hue + a.hueOffset}, ${a.saturation}%, ${a.lightness}%, ${alpha})`
        ctx.lineWidth = 0.6
        ctx.beginPath()
        ctx.moveTo(a.x, a.y)
        ctx.lineTo(b.x, b.y)
        ctx.stroke()
      }
    }
  }
}

// 鼠标与附近粒子的连线
const drawPointerLinks = (hue) => {
  if (!pointer.active) return
  const maxDist = 170
  for (const p of particles) {
    const dx = p.x - pointer.x
    const dy = p.y - pointer.y
    const dist2 = dx * dx + dy * dy
    if (dist2 < maxDist * maxDist) {
      const alpha = (1 - Math.sqrt(dist2) / maxDist) * 0.22
      ctx.strokeStyle = `hsla(${hue + p.hueOffset}, ${p.saturation}%, ${p.lightness}%, ${alpha})`
      ctx.lineWidth = 0.8
      ctx.beginPath()
      ctx.moveTo(pointer.x, pointer.y)
      ctx.lineTo(p.x, p.y)
      ctx.stroke()
    }
  }
}

const animate = (now) => {
  if (!ctx) return
  // 帧率无关：归一化到 60fps，并限制单帧步长，防止切回标签页时跳变
  const dt = lastTime ? Math.min((now - lastTime) / 16.67, 3) : 1
  lastTime = now

  // 主题色平滑过渡
  currentHue += (particleHue.value - currentHue) * 0.05 * dt

  ctx.clearRect(0, 0, canvasW, canvasH)
  for (const p of particles) p.update(dt, canvasW, canvasH)
  drawLinks(currentHue)
  drawPointerLinks(currentHue)
  for (const p of particles) p.draw(ctx, currentHue)

  animationId = requestAnimationFrame(animate)
}

const resizeCanvas = () => {
  const canvas = particleCanvas.value
  if (!canvas || !ctx) return
  const dpr = Math.min(window.devicePixelRatio || 1, 2)
  canvasW = window.innerWidth
  canvasH = window.innerHeight
  canvas.width = canvasW * dpr
  canvas.height = canvasH * dpr
  canvas.style.width = `${canvasW}px`
  canvas.style.height = `${canvasH}px`
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0)

  // 按面积重算粒子数量，避免窗口变化后密度失衡
  const count = Math.min(90, Math.max(24, Math.floor((canvasW * canvasH) / 18000)))
  if (particles.length < count) {
    particles.push(...Array.from({ length: count - particles.length }, () => new Particle(canvasW, canvasH)))
  } else if (particles.length > count) {
    particles.length = count
  }
}

const onResize = () => {
  clearTimeout(resizeTimer)
  resizeTimer = setTimeout(resizeCanvas, 150)
}

const onPointerMove = (e) => {
  pointer.x = e.clientX
  pointer.y = e.clientY
  pointer.active = true
}

const onPointerLeave = () => {
  pointer.active = false
}

const onVisibilityChange = () => {
  if (document.hidden) {
    if (animationId) cancelAnimationFrame(animationId)
    animationId = null
  } else if (!animationId && ctx) {
    lastTime = 0
    animationId = requestAnimationFrame(animate)
  }
}

const initParticles = () => {
  const canvas = particleCanvas.value
  if (!canvas) return
  ctx = canvas.getContext('2d')
  resizeCanvas()
  window.addEventListener('resize', onResize)
  window.addEventListener('pointermove', onPointerMove, { passive: true })
  document.addEventListener('pointerleave', onPointerLeave)
  document.addEventListener('visibilitychange', onVisibilityChange)
  lastTime = 0
  animationId = requestAnimationFrame(animate)
}

const destroyParticles = () => {
  if (animationId) cancelAnimationFrame(animationId)
  animationId = null
  clearTimeout(resizeTimer)
  window.removeEventListener('resize', onResize)
  window.removeEventListener('pointermove', onPointerMove)
  document.removeEventListener('pointerleave', onPointerLeave)
  document.removeEventListener('visibilitychange', onVisibilityChange)
  particles = []
  ctx = null
  pointer.active = false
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
  // 主题色变量：注册面板切换为科技紫，其余保持默认蓝色
  --ui-primary: #{$primary-color};
  --ui-accent: #{$accent-color};
  --ui-primary-dark: #{$primary-dark};
  --ui-glow: 67, 97, 238;
  --el-color-primary: #{$primary-color};
  // 标题渐变：登录态蓝紫
  --title-word-from: #{$primary-color};
  --title-word-to: #{$accent-color};
  --title-brand-from: #727af1;
  --title-brand-mid: #8c9bff;
  --title-brand-to: #5092ef;

  &.register-mode {
    --ui-primary: #8b5cf6;
    --ui-accent: #a78bfa;
    --ui-primary-dark: #6d28d9;
    --ui-glow: 139, 92, 246;
    --el-color-primary: #8b5cf6;
    // 注册态标题科技紫
    --title-word-from: #8b5cf6;
    --title-word-to: #6d28d9;
    --title-brand-from: #a78bfa;
    --title-brand-mid: #c4b5fd;
    --title-brand-to: #8b5cf6;
  }

  width: 460px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border-radius: 24px;
  padding: 48px 44px 32px;
  box-shadow:
    0 4px 24px rgba(var(--ui-glow), 0.06),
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

// 品牌字标渐变流动（注册态 Arta）
@keyframes brandGradientFlow {
  0% {
    background-position: 0% 50%;
  }
  100% {
    background-position: 200% 50%;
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
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    font-size: 30px;
    font-weight: 700;
    letter-spacing: -0.5px;

    // Welcome 前的品牌 logo
    .title-logo {
      width: 40px;
      height: 40px;
      flex-shrink: 0;
    }

    // Welcome to / ! —— 登录蓝紫 / 注册科技紫
    .welcome-word {
      background: linear-gradient(135deg, var(--title-word-from), var(--title-word-to));
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
    }

    // Arta 字标 —— 流动渐变（登录蓝紫 / 注册科技紫，首尾同色无缝循环）
    .brand-arta {
      font-weight: 800;
      background: linear-gradient(90deg, var(--title-brand-from), var(--title-brand-mid), var(--title-brand-to), var(--title-brand-from));
      background-size: 200% auto;
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
      animation: brandGradientFlow 3.5s linear infinite;
    }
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

  // 激活下划线颜色跟随主题变量（注册模式为绿色）
  :deep(.el-tabs__active-bar) {
    // 项目全局样式用 background 渐变覆盖了 active-bar，这里必须覆盖简写才能变色
    background: var(--ui-primary) !important;
  }

  :deep(.el-tabs__item.is-active) {
    color: var(--ui-primary) !important;
  }

  // 未激活 tab 悬停时显示各自主题色（覆盖全局 hover 的蓝色）
  // 用 id 精确定位，避免 active-bar 干扰 nth-child 排序
  :deep(#tab-login:not(.is-active):hover) {
    color: $primary-color !important;
  }

  :deep(#tab-register:not(.is-active):hover) {
    color: #8b5cf6 !important;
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
    color: var(--ui-primary);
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
    border-color: var(--ui-accent);
  }

  &:focus {
    border-color: var(--ui-primary);
    box-shadow: 0 0 0 3px rgba(var(--ui-glow), 0.08);
  }

  .form-field.invalid & {
    border-color: $danger-color;
    box-shadow: 0 0 0 3px rgba(239, 68, 68, 0.06);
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
  top: calc(20px + 25px);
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
  background: linear-gradient(135deg, #a78bfa, #6d28d9);
  box-shadow: 0 4px 16px rgba(139, 92, 246, 0.25);

  &:hover:not(:disabled) {
    box-shadow: 0 6px 24px rgba(139, 92, 246, 0.35);
  }
}

// ===== 登录 / 注册互跳入口 =====
.form-switch {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  margin-top: 16px;
  font-size: $font-size-sm;
}

.switch-tip {
  color: $text-secondary;
}

.switch-link {
  color: var(--ui-primary);
  cursor: pointer;
  transition: color 0.15s;

  &:hover {
    color: var(--ui-primary-dark);
    text-decoration: underline;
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
