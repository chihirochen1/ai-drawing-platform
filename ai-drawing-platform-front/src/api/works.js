import request from './index'

// 获取作品列表（分页+搜索+筛选）
export const getWorks = (params) => request.get('/works', { params })

// 获取作品详情
export const getWorkDetail = (id) => request.get(`/works/${id}`)

// 创建/保存作品
export const createWork = (data) => request.post('/works', data)

// 更新作品（编辑提示词等）
export const updateWork = (id, data) => request.put(`/works/${id}`, data)

// 删除作品
export const deleteWork = (id) => request.delete(`/works/${id}`)

// 批量删除作品
export const batchDeleteWorks = (ids) => request.post('/works/batch-delete', { ids })

// 发布作品
export const publishWork = (id) => request.put(`/works/${id}/publish`)

// 取消发布
export const unpublishWork = (id) => request.put(`/works/${id}/unpublish`)

// 点赞/取消点赞
export const likeWork = (id) => request.post(`/works/${id}/like`)

// AI生成图片-异步模式（创建任务，立即返回taskId）
export const generateImage = (data) => request.post('/works/generate', data)

// 查询AI生成任务状态（前端轮询用，2秒一次）
// silent 标记：轮询失败由调用方静默处理，避免每 2 秒弹一次错误提示
export const getTaskStatus = (taskId) => request.get(`/works/task/${taskId}`, { silent: true })
