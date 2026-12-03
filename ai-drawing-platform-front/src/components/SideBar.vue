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
                <span class="menu-label">AI 绘图</span>
                <el-tag v-if="!layoutStore.sidebarCollapsed" size="small" type="danger" effect="dark" class="hot-tag">HOT</el-tag>
              </div>
            </template>
          </el-menu-item>

          <el-menu-item index="/video-create">
            <el-icon :size="20"><VideoCamera /></el-icon>
            <template #title>
              <div class="menu-item-content">
                <span class="menu-label">AI视频</span>
                <el-tag v-if="!layoutStore.sidebarCollapsed" size="small" type="danger" effect="dark" class="hot-tag">HOT</el-tag>
              </div>
            </template>
          </el-menu-item>

        </template>

        <template v-if="userStore.isLoggedIn">
          <div class="menu-divider" :class="{ collapsed: layoutStore.sidebarCollapsed }">
            <span>个人中心</span>
          </div>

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
                <span class="menu-label">个人设置</span>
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
  Compass, EditPen, VideoCamera, PictureFilled, UserFilled, Setting,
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
  background: #ffffff;
  z-index: 999;
  transition: width 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border-right: 1px solid $border-light;

  &.collapsed {
    width: 68px;

    .sidebar-menu {
      :deep(.el-menu-item) {
        padding: 0 !important;
        display: flex !important;
        align-items: center;
        justify-content: center;

        // 折叠时 Element Plus 会给图标包一层 .el-menu-tooltip__trigger，
        // 它自带的 0 20px 左右内边距会把图标挤偏，这里清掉并让其占满菜单项
        > .el-menu-tooltip__trigger {
          padding: 0 !important;
          width: 100%;
          display: flex;
          align-items: center;
          justify-content: center;
        }
      }
    }
  }
}

// 导航区
.sidebar-nav {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 12px 0;

  &::-webkit-scrollbar { width: 3px; }
  &::-webkit-scrollbar-thumb { background: #d0d4de; border-radius: 2px; }
}

.sidebar-menu {
  border-right: none;
  background: transparent;

  :deep(.el-menu-item) {
    margin: 2px 10px;
    border-radius: 10px;
    height: 44px;
    line-height: 44px;
    color: $text-secondary;
    font-size: 14px;
    transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
    position: relative;
    overflow: hidden;

    &::before {
      content: '';
      position: absolute;
      inset: 0;
      background: linear-gradient(135deg, $primary-color, #6366f1);
      opacity: 0;
      transition: opacity 0.25s;
      border-radius: 10px;
    }

    &:hover {
      color: $primary-color;
      background: $primary-bg !important;

      > .el-icon {
        transform: scale(1.1);
      }
    }

    &.is-active {
      color: #fff !important;
      background: transparent !important;

      &::before {
        opacity: 1;
      }

      > .el-icon {
        color: #fff;
      }

      .menu-label {
        position: relative;
        z-index: 1;
        font-weight: 600;
      }
    }

    // 直接子元素 el-icon（默认插槽，折叠模式下显示）
    > .el-icon {
      position: relative;
      z-index: 1;
      flex-shrink: 0;
      transition: transform 0.25s;
    }
  }
}

.menu-item-content {
  display: flex;
  align-items: center;
  gap: 10px;
  position: relative;
  z-index: 1;
  width: 100%;
}

.hot-tag {
  margin-left: auto;
  font-size: 10px;
  padding: 0 4px;
  height: 18px;
  line-height: 18px;
  border-radius: 4px;
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.6; }
}

.menu-divider {
  padding: 16px 20px 8px;
  font-size: 11px;
  color: $text-placeholder;
  letter-spacing: 1px;
  text-transform: uppercase;
  user-select: none;
  transition: padding 0.3s cubic-bezier(0.4, 0, 0.2, 1);

  span {
    transition: opacity 0.2s;
  }

  &.collapsed {
    padding: 12px 16px 6px;

    span {
      display: block;
      height: 0;
      overflow: hidden;
      opacity: 0;
    }
  }
}

// 底部区域
.sidebar-footer {
  border-top: 1px solid $border-light;
}

.collapse-btn {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 20px;
  cursor: pointer;
  color: $text-secondary;
  transition: all 0.25s;
  user-select: none;

  .collapse-icon {
    transition: transform 0.3s;
    flex-shrink: 0;
  }

  .collapse-text {
    font-size: 13px;
    white-space: nowrap;
  }

  &:hover {
    color: $primary-color;
    background: $primary-bg;

    .collapse-icon {
      transform: scale(1.15);
    }
  }

  &:active {
    transform: scale(0.97);
  }
}

.sidebar-version {
  padding: 4px 20px 12px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.12);
  user-select: none;
}
</style>
