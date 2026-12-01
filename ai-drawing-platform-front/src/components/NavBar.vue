<template>
  <header class="navbar">
    <div class="navbar-left">
      <router-link to="/square" class="logo">
        <span class="logo-mark">
          <svg width="28" height="28" viewBox="0 0 28 28" fill="none">
            <rect width="28" height="28" rx="8" fill="url(#logo-grad)"/>
            <path d="M7 18V10l7-4 7 4v8l-7 4-7-4z" stroke="white" stroke-width="1.5" fill="none"/>
            <circle cx="14" cy="14" r="3" fill="white" opacity="0.9"/>
            <defs>
              <linearGradient id="logo-grad" x1="0" y1="0" x2="28" y2="28">
                <stop stop-color="#409eff"/>
                <stop offset="1" stop-color="#6366f1"/>
              </linearGradient>
            </defs>
          </svg>
        </span>
        <span class="logo-text">AI Drawing</span>
      </router-link>
    </div>

    <div class="navbar-right">
      <template v-if="userStore.isLoggedIn">
        <router-link to="/create">
          <el-button type="primary" :icon="Plus" round class="create-btn">
            开始创作
          </el-button>
        </router-link>

        <el-divider direction="vertical" />

        <el-dropdown trigger="click" @command="handleCommand" popper-class="user-dropdown">
          <div class="user-info">
            <el-avatar :size="34" :src="userStore.avatar" class="user-avatar">
              <el-icon :size="18"><UserFilled /></el-icon>
            </el-avatar>
            <span class="nickname">{{ userStore.nickname }}</span>
            <el-icon class="arrow"><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <div class="dropdown-user-card">
                <el-avatar :size="44" :src="userStore.avatar">
                  <el-icon :size="24"><UserFilled /></el-icon>
                </el-avatar>
                <div class="dropdown-user-info">
                  <strong>{{ userStore.nickname }}</strong>
                  <span>{{ userStore.userInfo?.username }}</span>
                </div>
              </div>
              <el-dropdown-item command="profile" class="dropdown-item">
                <el-icon><User /></el-icon>个人中心
              </el-dropdown-item>
              <el-dropdown-item command="my-work" class="dropdown-item">
                <el-icon><Picture /></el-icon>我的作品
              </el-dropdown-item>
              <el-dropdown-item command="ai-setting" class="dropdown-item">
                <el-icon><Setting /></el-icon>AI 设置
              </el-dropdown-item>
              <el-dropdown-item divided command="logout" class="dropdown-item logout-item">
                <el-icon><SwitchButton /></el-icon>退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </template>

      <template v-else>
        <router-link to="/login">
          <el-button type="primary" :icon="User" round>登录 / 注册</el-button>
        </router-link>
      </template>
    </div>
  </header>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessageBox } from 'element-plus'
import { Plus, User, UserFilled, ArrowDown, Setting, Picture, SwitchButton } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()

const handleCommand = (command) => {
  if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
      width: '320px',
      customClass: 'center-message-box'
    }).then(async () => {
      await userStore.logout()
      router.push('/login')
    }).catch(() => {})
  } else {
    router.push(`/${command}`)
  }
}
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.navbar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: $navbar-height;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(16px) saturate(180%);
  -webkit-backdrop-filter: blur(16px) saturate(180%);
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  z-index: 1000;
}

.navbar-left {
  .logo {
    display: flex;
    align-items: center;
    gap: 10px;
    color: $text-primary;
    text-decoration: none;
    transition: opacity 0.2s;

    &:hover { opacity: 0.85; }

    .logo-mark {
      display: flex;
      align-items: center;
    }

    .logo-text {
      font-size: 18px;
      font-weight: 700;
      background: linear-gradient(135deg, #409eff, #6366f1);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
      letter-spacing: -0.3px;
    }
  }
}

.navbar-right {
  display: flex;
  align-items: center;
  gap: 16px;

  .el-divider--vertical {
    height: 24px;
    margin: 0 4px;
    border-color: rgba(0, 0, 0, 0.08);
  }
}

.create-btn {
  font-weight: 600;
  letter-spacing: 0.5px;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.25);
  transition: all 0.25s;

  &:hover {
    box-shadow: 0 4px 16px rgba(64, 158, 255, 0.35);
    transform: translateY(-1px);
  }
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 10px 4px 4px;
  border-radius: 24px;
  transition: all 0.2s;

  &:hover {
    background: rgba(0, 0, 0, 0.04);
  }

  .user-avatar {
    border: 2px solid transparent;
    background: linear-gradient(white, white) padding-box,
                linear-gradient(135deg, #409eff, #6366f1) border-box;
    flex-shrink: 0;
  }

  .nickname {
    font-size: 14px;
    font-weight: 500;
    color: $text-primary;
    max-width: 100px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .arrow {
    font-size: 12px;
    color: $text-secondary;
    transition: transform 0.2s;
  }

  &:hover .arrow {
    transform: translateY(2px);
  }
}
</style>

<!-- 全局样式：下拉菜单中的用户卡片 -->
<style lang="scss">
.user-dropdown {
  margin-top: 8px !important;
  border-radius: 14px !important;
  overflow: hidden;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.12) !important;
  border: 1px solid rgba(0, 0, 0, 0.06) !important;

  .dropdown-user-card {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 16px 20px 12px;
    border-bottom: 1px solid #f0f0f0;

    .dropdown-user-info {
      display: flex;
      flex-direction: column;
      gap: 2px;

      strong { font-size: 15px; }
      span { font-size: 12px; color: #999; }
    }
  }

  .dropdown-item {
    padding: 10px 20px;
    font-size: 14px;
    gap: 10px;

    .el-icon { font-size: 16px; }
  }

  .logout-item {
    color: #f56c6c !important;

    &:hover {
      background: #fef0f0 !important;
      color: #f56c6c !important;
    }
  }

  .el-dropdown-menu__item:not(.logout-item):hover {
    background: #f5f7ff !important;
  }
}
</style>
