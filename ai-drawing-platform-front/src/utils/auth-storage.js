/**
 * 认证存储抽象层
 *
 * 根据"记住我"选择存储介质：
 * - 记住我（remember=true） → localStorage   （关闭浏览器后保留）
 * - 不记住（remember=false）→ sessionStorage （关闭浏览器后清除）
 *
 * 存储一个标记位 `auth_persist` 在 localStorage 中（不受 sessionStorage 生命周期影响），
 * 以便应用重新打开时知道应该从哪个存储读取令牌。
 */

const PERSIST_KEY = 'auth_persist'

// 当前会话使用的存储类型标记
let _currentStorage = null

/**
 * 获取当前应使用的 Storage 对象
 */
function getStorage() {
  if (_currentStorage) return _currentStorage
  const persist = localStorage.getItem(PERSIST_KEY)
  _currentStorage = persist === 'true' ? localStorage : sessionStorage
  return _currentStorage
}

/**
 * 重置缓存的 storage 引用（登录/注销时调用）
 */
function resetStorage() {
  _currentStorage = null
}

/**
 * 设置"记住我"偏好（登录/注册成功后调用）
 * @param {boolean} remember - 是否记住登录状态
 */
export function setRemember(remember) {
  if (remember) {
    localStorage.setItem(PERSIST_KEY, 'true')
  } else {
    localStorage.setItem(PERSIST_KEY, 'false')
  }
  resetStorage()
}

/**
 * 读取认证数据
 * @param {string} key
 * @returns {string|null}
 */
export function getItem(key) {
  return getStorage().getItem(key)
}

/**
 * 写入认证数据
 * @param {string} key
 * @param {string} value
 */
export function setItem(key, value) {
  getStorage().setItem(key, value)
}

/**
 * 删除单个认证数据
 * @param {string} key
 */
export function removeItem(key) {
  getStorage().removeItem(key)
}

/**
 * 清空所有认证数据（两个存储都清，确保干净）
 */
export function clear() {
  const keys = ['token', 'refreshToken', 'userInfo']
  for (const key of keys) {
    localStorage.removeItem(key)
    sessionStorage.removeItem(key)
  }
  localStorage.removeItem(PERSIST_KEY)
  resetStorage()
}
