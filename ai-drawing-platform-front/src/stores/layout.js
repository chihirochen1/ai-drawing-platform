import { defineStore } from 'pinia'
import { ref } from 'vue'

// 布局状态管理 - 侧边栏折叠等
export const useLayoutStore = defineStore('layout', () => {
  const sidebarCollapsed = ref(false)

  const toggleSidebar = () => {
    sidebarCollapsed.value = !sidebarCollapsed.value
  }

  return { sidebarCollapsed, toggleSidebar }
})
