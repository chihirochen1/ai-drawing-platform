import request from './index'

// AI 优化提示词
// 请求: { prompt: string }  响应: data.optimizedPrompt: string
export const optimizePrompt = (prompt) => request.post('/prompt/optimize', { prompt })
