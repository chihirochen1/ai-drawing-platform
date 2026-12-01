import request from './index'

// 用户登录
export const login = (data) => request.post('/auth/login', data)

// 用户注册（邮箱即账号，需邮箱验证码）
export const register = (data) => request.post('/auth/register', data)

// 获取滑块拼图挑战
export const getSliderCaptcha = () => request.get('/auth/captcha/slider')

// 发送邮箱验证码（注册与重置密码共用，需带滑块校验结果）
export const sendRegisterCode = (data) => request.post('/auth/send-code', data)

// 凭邮箱验证码重置密码
export const resetPassword = (data) => request.post('/auth/reset-password', data)

// 刷新令牌（使用refreshToken获取新的accessToken）
export const refreshToken = (data) => request.post('/auth/refresh', data)

// 获取当前用户信息
export const getUserInfo = () => request.get('/auth/userinfo')

// 修改密码
export const changePassword = (data) => request.put('/auth/password', data)

// 退出登录（将 accessToken 与 refreshToken 一并加入服务端黑名单）
export const logout = (data) => request.post('/auth/logout', data)
