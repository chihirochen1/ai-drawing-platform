import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getItem, setItem, clear as clearAuth } from '@/utils/auth-storage'

// 创建Axios实例 - 统一请求配置
const request = axios.create({
  baseURL: '/api',
  timeout: 120000, // AI生成图片需要20-60秒，全局超时设为120秒
  headers: { 'Content-Type': 'application/json' }
})

// 是否正在刷新token（避免并发请求重复刷新）
let isRefreshing = false
let refreshQueue = []

// 执行队列中的请求
const processQueue = (newToken, err) => {
  refreshQueue.forEach(({ resolve, reject }) => {
    if (err) {
      reject(err)
    } else {
      resolve(newToken)
    }
  })
  refreshQueue = []
}

// 请求拦截器 - 自动携带token
request.interceptors.request.use(
  (config) => {
    const token = getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器 - 统一处理错误，401时自动刷新令牌
request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res.code !== 200) {
      if (!response.config?.silent) {
        ElMessage.error(res.message || '请求失败')
      }
      return Promise.reject(new Error(res.message))
    }
    return res
  },
  async (error) => {
    const originalRequest = error.config

    // 401 + 不是刷新请求本身 + 还没重试过 → 尝试刷新令牌
    if (error.response?.status === 401
        && !originalRequest._retry
        && !originalRequest.url?.includes('/auth/refresh')) {

      const refreshToken = getItem('refreshToken')
      if (refreshToken) {
        if (isRefreshing) {
          // 已有刷新进行中 → 排队等待
          return new Promise((resolve, reject) => {
            refreshQueue.push({ resolve, reject })
          }).then(newToken => {
            originalRequest.headers.Authorization = `Bearer ${newToken}`
            return request(originalRequest)
          })
        }

        originalRequest._retry = true
        isRefreshing = true

        try {
          // 走统一实例，避免把 baseURL 写死在代码里；请求会被 401 分支里的 url 判断排除，不会递归刷新
          const res = await request.post('/auth/refresh', { refreshToken })
          const newToken = res.data.token
          setItem('token', newToken)
          processQueue(newToken, null)
          originalRequest.headers.Authorization = `Bearer ${newToken}`
          return request(originalRequest)
        } catch {
          processQueue(null, new Error('刷新失败'))
          clearAuth()
          window.location.href = '/login'
          return Promise.reject(error)
        } finally {
          isRefreshing = false
        }
      }
    }

    // 无法刷新 → 正常处理错误
    if (error.response?.status === 401) {
      clearAuth()
      window.location.href = '/login'
    }
    // 轮询等静默请求由调用方自行处理，不弹全局 toast
    if (!originalRequest?.silent) {
      ElMessage.error(error.response?.data?.message || error.message || '网络错误')
    }
    return Promise.reject(error)
  }
)

export default request
