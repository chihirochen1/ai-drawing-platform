import request from './index'

// AI生成视频-异步模式（创建任务，立即返回taskId）
// 后端视频接口就绪后即可直接使用，无需改动调用方
export const generateVideo = (data) => request.post('/video/generate', data)

// 查询AI视频生成任务状态（前端轮询用）
// silent 标记：轮询失败由调用方静默处理，避免每 2 秒弹一次错误提示
export const getVideoTaskStatus = (taskId) => request.get(`/video/task/${taskId}`, { silent: true })
