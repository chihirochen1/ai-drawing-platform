import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, register as registerApi, getUserInfo, logout as logoutApi } from '@/api/auth'
import { getItem, setItem, setRemember, clear as clearAuth } from '@/utils/auth-storage'

// 用户状态管理 - 全局登录状态
export const useUserStore = defineStore('user', () => {
  // ===== 状态 =====
  const token = ref(getItem('token') || '')
  // 存储可能被破坏，安全解析避免 store 创建时抛异常导致白屏
  const parseUserInfo = () => {
    try {
      return JSON.parse(getItem('userInfo') || 'null')
    } catch {
      return null
    }
  }
  const userInfo = ref(parseUserInfo())

  // ===== 计算属性 =====
  const isLoggedIn = computed(() => !!token.value)
  const userId = computed(() => userInfo.value?.id || '')
  const nickname = computed(() => userInfo.value?.nickname || '未登录')
  const avatar = computed(() => userInfo.value?.avatar || '')

  // ===== 方法 =====
  // 登录（remember: 是否记住登录状态，关闭浏览器后保留）
  const doLogin = async (credentials) => {
    const { remember, ...loginData } = credentials
    const res = await loginApi(loginData)
    setRemember(!!remember)
    token.value = res.data.token
    userInfo.value = res.data.user
    setItem('token', res.data.token)
    setItem('refreshToken', res.data.refreshToken)
    setItem('userInfo', JSON.stringify(res.data.user))
    return res
  }

  // 注册
  const doRegister = async (formData) => {
    const { remember, ...registerData } = formData
    const res = await registerApi(registerData)
    setRemember(!!remember)
    token.value = res.data.token
    userInfo.value = res.data.user
    setItem('token', res.data.token)
    setItem('refreshToken', res.data.refreshToken)
    setItem('userInfo', JSON.stringify(res.data.user))
    return res
  }

  // 刷新用户信息
  const refreshUserInfo = async () => {
    const res = await getUserInfo()
    userInfo.value = res.data
    setItem('userInfo', JSON.stringify(res.data))
  }

  // 退出登录（调用后端接口使 token 失效）
  const logout = async () => {
    try {
      await logoutApi({ refreshToken: getItem('refreshToken') || '' })
    } catch {
      // 即使后端调用失败，也继续清除本地状态
    }
    token.value = ''
    userInfo.value = null
    clearAuth()
  }

  return {
    token,
    userInfo,
    isLoggedIn,
    userId,
    nickname,
    avatar,
    doLogin,
    doRegister,
    refreshUserInfo,
    logout
  }
})
