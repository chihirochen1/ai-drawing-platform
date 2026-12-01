import { defineStore } from 'pinia'
import { ref } from 'vue'
import {
  getAiSettings, saveAiSettings,
  addTemplate as addTemplateApi,
  updateTemplate as updateTemplateApi,
  deleteTemplate as deleteTemplateApi
} from '@/api/settings'

// AI设置状态管理
export const useAiSettingsStore = defineStore('aiSettings', () => {
  // ===== 默认设置 =====
  const defaultSettings = {
    apiUrl: '',
    apiKey: '',
    defaultWidth: 512,
    defaultHeight: 512,
    defaultSteps: 28,
    defaultStrength: 0.75,
    defaultModel: 'stable-diffusion-v2',
    imageFormat: 'png',
    cacheEnabled: true,
    styleTemplates: []
  }

  // ===== 状态 =====
  const settings = ref({ ...defaultSettings })
  const loaded = ref(false)

  // ===== 方法 =====
  // 从服务端加载设置
  const loadSettings = async () => {
    try {
      const res = await getAiSettings()
      if (res.data) {
        settings.value = { ...defaultSettings, ...res.data }
      }
      loaded.value = true
    } catch {
      // 使用默认设置
      loaded.value = true
    }
  }

  // 保存设置到服务端
  const saveSettings = async (newSettings) => {
    settings.value = { ...settings.value, ...newSettings }
    await saveAiSettings(settings.value)
  }

  // 重置为默认值
  const resetSettings = () => {
    settings.value = { ...defaultSettings }
  }

  // 添加风格模板（走后端专用接口，成功后才改本地状态）
  const addTemplate = async (template) => {
    const res = await addTemplateApi(template)
    settings.value.styleTemplates.push(res.data)
    return res
  }

  // 更新风格模板
  const updateTemplate = async (id, data) => {
    const res = await updateTemplateApi(id, data)
    const idx = settings.value.styleTemplates.findIndex(t => t.id === id)
    if (idx !== -1) {
      settings.value.styleTemplates[idx] = res.data
    }
    return res
  }

  // 删除风格模板
  const removeTemplate = async (id) => {
    await deleteTemplateApi(id)
    settings.value.styleTemplates = settings.value.styleTemplates.filter(t => t.id !== id)
  }

  return {
    settings,
    loaded,
    loadSettings,
    saveSettings,
    resetSettings,
    addTemplate,
    updateTemplate,
    removeTemplate
  }
}, {
  persist: {
    key: 'ai-settings-store',
    storage: localStorage,
    // 只持久化非敏感偏好：apiKey 必须从服务端加载，绝不落地浏览器
    partialize: (state) => ({
      settings: {
        defaultWidth: state.settings.defaultWidth,
        defaultHeight: state.settings.defaultHeight,
        defaultSteps: state.settings.defaultSteps,
        defaultStrength: state.settings.defaultStrength,
        defaultModel: state.settings.defaultModel,
        imageFormat: state.settings.imageFormat,
        cacheEnabled: state.settings.cacheEnabled
      },
      loaded: state.loaded
    })
  }
})
