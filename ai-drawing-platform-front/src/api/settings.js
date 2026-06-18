import request from './index'

// 获取AI设置
export const getAiSettings = () => request.get('/settings')

// 保存AI设置
export const saveAiSettings = (data) => request.put('/settings', data)

// 添加风格模板
export const addTemplate = (data) => request.post('/settings/templates', data)

// 更新风格模板
export const updateTemplate = (id, data) => request.put(`/settings/templates/${id}`, data)

// 删除风格模板
export const deleteTemplate = (id) => request.delete(`/settings/templates/${id}`)
