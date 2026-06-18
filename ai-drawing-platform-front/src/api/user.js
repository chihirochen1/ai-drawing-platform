import request from './index'

// 更新用户信息（昵称/头像）
export const updateUserInfo = (data) => request.put('/user/profile', data)

// 获取个人统计数据
export const getUserStats = () => request.get('/user/stats')
