<template>
  <aside class="sidebar" :class="{ collapsed: layoutStore.sidebarCollapsed }">
    <!-- 菜单区域 -->
    <div class="sidebar-nav">
      <el-menu
        :default-active="activeMenu"
        :collapse="layoutStore.sidebarCollapsed"
        :router="true"
        class="sidebar-menu"
      >
        <el-menu-item index="/square">
          <el-icon :size="20"><Compass /></el-icon>
          <template #title>
            <div class="menu-item-content">
              <span class="menu-label">作品广场</span>
            </div>
          </template>
        </el-menu-item>

        <template v-if="userStore.isLoggedIn">
          <div class="menu-divider" :class="{ collapsed: layoutStore.sidebarCollapsed }">
            <span>创作管理</span>
          </div>

          <el-menu-item index="/create">
            <el-icon :size="20"><EditPen /></el-icon>
            <template #title>
              <div class="menu-item-content">
                <span class="menu-label">AI 创作</span>
                <el-tag v-if="!layoutStore.sidebarCollapsed" size="small" type="danger" effect="dark" class="hot-tag">HOT</el-tag>
              </div>
            </template>
          </el-menu-item>

          <el-menu-item index="/my-work">
            <el-icon :size="20"><PictureFilled /></el-icon>
            <template #title>
              <div class="menu-item-content">
                <span class="menu-label">我的作品</span>
              </div>
            </template>
          </el-menu-item>

          <el-menu-item index="/profile">
            <el-icon :size="20"><UserFilled /></el-icon>
            <template #title>
              <div class="menu-item-content">
                <span class="menu-label">个人中心</span>
              </div>
            </template>
          </el-menu-item>

          <el-menu-item index="/ai-setting">
            <el-icon :size="20"><Setting /></el-icon>
            <template #title>
              <div class="menu-item-content">
                <span class="menu-label">AI 设置</span>
              </div>
            </template>
          </el-menu-item>
        </template>
      </el-menu>
    </div>

    <!-- 底部：折叠按钮 + 版本信息 -->
    <div class="sidebar-footer">
      <div class="collapse-btn" @click="layoutStore.toggleSidebar">
        <el-icon :size="18" class="collapse-icon">
          <Fold v-if="!layoutStore.sidebarCollapsed" />
          <Expand v-else />
        </el-icon>
        <span v-show="!layoutStore.sidebarCollapsed" class="collapse-text">收起导航</span>
      </div>
    </div>
  </aside>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useLayoutStore } from '@/stores/layout'
import {
  Compass, EditPen, PictureFilled, UserFilled, Setting,
  Fold, Expand
} from '@element-plus/icons-vue'

const route = useRoute()
const userStore = useUserStore()
const layoutStore = useLayoutStore()

// 当前激活菜单项
const activeMenu = computed(() => {
  const path = route.path
  if (path.startsWith('/square')) return '/square'
  return path
})
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.sidebar {
  position: fixed;
  top: $navbar-height;
  left: 0;
  width: $sidebar-width;
  height: calc(100vh - #{$navbar-height});
  background: $sidebar-bg;
  z-index: 999;
  transition: width 0.22s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  flex-direction: column;
  overflow: hidden;

  &.collapsed {
    width: 68px;

    .sidebar-menu {
      :deep(.el-menu-item) {
        padding: 0 !important;
        display: flex;
        align-items: center;
        justify-content: center;
      }
    }
  }
}

.sidebar-nav {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 10px 0;

  &::-webkit-scrollbar { width: 3px; }
  &::-webkit-scrollbar-thumb { background: rgba(255, 255, 255, 0.12); border-radius: 2px; }
}

.sidebar-menu {
  border-right: none;
  background: transparent;

  :deep(.el-menu-item) {
    margin: 1px 8px;
    border-radius: $border-radius-md;
    height: 40px;
    line-height: 40px;
    color: $sidebar-text;
    font-size: 14px;
    transition: background-color 0.15s, color 0.15s;

    &:hover {
      color: #FFFFFF;
      background: rgba(255, 255, 255, 0.06) !important;
    }

    &.is-active {
      color: #FFFFFF !important;
      background: rgba(19, 135, 192, 0.22) !important;
      box-shadow: inset 2px 0 0 $brand-sky;

      .menu-label {
        font-weight: 500;
      }
    }

    > .el-icon {
      flex-shrink: 0;
      color: inherit;
    }
  }
}

.menu-item-content {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}

.hot-tag {
  margin-left: auto;
  font-size: 10px;
  padding: 0 4px;
  height: 18px;
  line-height: 18px;
  border-radius: 3px;
  background: rgba(244, 82, 13, 0.18) !important;
  border-color: transparent !important;
  color: #FF8A5B !important;
}

.menu-divider {
  padding: 14px 18px 6px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.32);
  letter-spacing: 0.8px;
  user-select: none;
  transition: padding 0.22s;

  &.collapsed {
    padding: 10px 14px 4px;

    span {
      display: block;
      height: 0;
      overflow: hidden;
      opacity: 0;
    }
  }
}

.sidebar-footer {
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.collapse-btn {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 18px;
  cursor: pointer;
  color: rgba(255, 255, 255, 0.5);
  transition: color 0.15s, background-color 0.15s;
  user-select: none;

  .collapse-icon {
    flex-shrink: 0;
  }

  .collapse-text {
    font-size: 13px;
    white-space: nowrap;
  }

  &:hover {
    color: #FFFFFF;
    background: rgba(255, 255, 255, 0.06);
  }
}

.sidebar-version {
  padding: 4px 18px 12px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.2);
  user-select: none;
}
</style>
