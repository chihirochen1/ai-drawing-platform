<template>
  <div class="app-layout">
    <NavBar />
    <SideBar />
    <main class="main-content" :class="{ collapsed: layoutStore.sidebarCollapsed }">
      <router-view v-slot="{ Component }">
        <transition name="page-fade" mode="out-in">
          <keep-alive include="CreateView">
            <component :is="Component" />
          </keep-alive>
        </transition>
      </router-view>
    </main>
  </div>
</template>

<script setup>
import { useLayoutStore } from '@/stores/layout'
import NavBar from './NavBar.vue'
import SideBar from './SideBar.vue'

const layoutStore = useLayoutStore()
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.app-layout {
  min-height: 100vh;
  background: #f0f2f7;
}

.main-content {
  margin-top: $navbar-height;
  margin-left: $sidebar-width;
  min-height: calc(100vh - #{$navbar-height});
  background: #f0f2f7;
  transition: margin-left 0.3s cubic-bezier(0.4, 0, 0.2, 1);

  &.collapsed {
    margin-left: 68px;
  }
}

// 页面切换动画
.page-fade-enter-active,
.page-fade-leave-active {
  transition: all 0.25s ease;
}
.page-fade-enter-from {
  opacity: 0;
  transform: translateY(8px);
}
.page-fade-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
