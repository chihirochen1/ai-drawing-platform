<template>
  <div class="page-container profile-page">
    <div class="page-header">
      <h2>个人中心</h2>
      <p class="page-desc">管理你的账号信息</p>
    </div>

    <div class="profile-layout">
      <!-- 左侧：基本信息卡片 -->
      <div class="profile-card">
        <div class="card-header">
          <el-upload
            class="avatar-upload"
            :auto-upload="false"
            :show-file-list="false"
            :on-change="handleAvatarChange"
            accept="image/*"
          >
            <el-avatar :size="88" :src="userStore.avatar">
              <el-icon :size="44"><UserFilled /></el-icon>
            </el-avatar>
          </el-upload>
          <h3 class="user-name">{{ userStore.nickname }}</h3>
          <p class="user-id">{{ shortId(userStore.userInfo?.id) }}</p>
        </div>

        <div class="card-body">
          <div class="info-row">
            <el-icon :size="16"><User /></el-icon>
            <span class="info-label">账号</span>
            <span class="info-value">{{ userStore.userInfo?.username }}</span>
          </div>
          <div class="info-row">
            <el-icon :size="16"><Calendar /></el-icon>
            <span class="info-label">注册于</span>
            <span class="info-value">{{ formatDate(userStore.userInfo?.createdAt) }}</span>
          </div>
        </div>
      </div>

      <!-- 右侧：功能模块 -->
      <div class="profile-content">
        <!-- 数据统计 -->
        <el-card class="stats-card">
          <template #header>
            <h3>数据统计</h3>
          </template>
          <div class="stats-grid" v-loading="statsLoading">
            <div class="stat-item">
              <span class="stat-value">{{ stats.totalWorks }}</span>
              <span class="stat-label">作品总数</span>
            </div>
            <div class="stat-item">
              <span class="stat-value">{{ stats.publishedWorks }}</span>
              <span class="stat-label">已发布</span>
            </div>
            <div class="stat-item">
              <span class="stat-value">{{ stats.draftWorks }}</span>
              <span class="stat-label">草稿</span>
            </div>
            <div class="stat-item">
              <span class="stat-value">{{ stats.totalLikes }}</span>
              <span class="stat-label">获赞总数</span>
            </div>
          </div>
        </el-card>

        <!-- 修改昵称 -->
        <el-card class="form-card">
          <template #header><h3>修改昵称</h3></template>
          <el-form :model="nicknameForm" label-width="80px">
            <el-form-item label="新昵称">
              <el-input v-model="nicknameForm.nickname" placeholder="请输入新昵称" maxlength="20" show-word-limit />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="nicknameLoading" @click="handleUpdateNickname">保存</el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <!-- 修改密码 -->
        <el-card class="form-card">
          <template #header><h3>修改密码</h3></template>
          <el-form ref="pwdFormRef" :model="passwordForm" :rules="passwordRules" label-width="80px">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="请设置新密码（至少6位）" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="pwdLoading" @click="handleChangePassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <!-- 退出登录 -->
        <div class="logout-section">
          <el-button
            type="danger"
            :icon="SwitchButton"
            size="large"
            @click="handleLogout"
          >
            退出登录
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { updateUserInfo, getUserStats } from '@/api/user'
import { changePassword } from '@/api/auth'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UserFilled, User, Calendar, SwitchButton } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()

// ===== 统计数据 =====
const statsLoading = ref(false)
const stats = reactive({
  totalWorks: 0,
  publishedWorks: 0,
  draftWorks: 0,
  totalLikes: 0,
  totalViews: 0
})

// ===== 修改昵称 =====
const nicknameLoading = ref(false)
const nicknameForm = reactive({ nickname: '' })

// ===== 修改密码 =====
const pwdLoading = ref(false)
const pwdFormRef = ref(null)
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validateConfirmPwd = (rule, value, callback) => {
  if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

// 新密码变化时，若确认密码已填写则重新校验，避免校验状态失效
watch(() => passwordForm.newPassword, () => {
  if (passwordForm.confirmPassword) {
    pwdFormRef.value?.validateField('confirmPassword')
  }
})

const passwordRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPwd, trigger: 'blur' }
  ]
}

// ===== 方法 =====
const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleDateString('zh-CN')
}

const shortId = (id) => {
  if (!id) return '-'
  if (id.length <= 16) return id
  return id.slice(0, 8) + '···' + id.slice(-4)
}

// 修改头像
const handleAvatarChange = (file) => {
  const raw = file.raw
  if (!raw.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }
  // 头像以 Base64 存数据库，限制 2MB 避免撑爆字段
  if (raw.size > 2 * 1024 * 1024) {
    ElMessage.warning('头像图片不能超过 2MB')
    return
  }
  const reader = new FileReader()
  reader.onload = async (e) => {
    try {
      await updateUserInfo({ avatar: e.target.result })
      await userStore.refreshUserInfo()
      ElMessage.success('头像更换成功')
    } catch (error) {

      console.error('请求失败:', error)
    }
  }
  reader.onerror = () => ElMessage.error('头像读取失败')
  reader.readAsDataURL(raw)
}

// 修改昵称
const handleUpdateNickname = async () => {
  if (!nicknameForm.nickname.trim()) {
    ElMessage.warning('昵称不能为空')
    return
  }
  nicknameLoading.value = true
  try {
    await updateUserInfo({ nickname: nicknameForm.nickname })
    await userStore.refreshUserInfo()
    ElMessage.success('昵称修改成功')
  } catch (error) {

    console.error('请求失败:', error)
  } finally {
    nicknameLoading.value = false
  }
}

// 修改密码
const handleChangePassword = async () => {
  if (!pwdFormRef.value) return
  try {
    await pwdFormRef.value.validate()
  } catch {
    return
  }
  pwdLoading.value = true
  try {
    await changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('密码修改成功，请重新登录')
    await userStore.logout()
    router.push('/login')
  } catch (error) {

    console.error('请求失败:', error)
  } finally {
    pwdLoading.value = false
  }
}

// 退出登录
const handleLogout = () => {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    await userStore.logout()
    router.push('/login')
    ElMessage.success('已退出登录')
  }).catch(() => {})
}

// 加载统计
const loadStats = async () => {
  statsLoading.value = true
  try {
    const res = await getUserStats()
    Object.assign(stats, res.data)
  } catch (error) {

    console.error('请求失败:', error)
  } finally {
    statsLoading.value = false
  }
}

onMounted(() => {
  nicknameForm.nickname = userStore.nickname
  loadStats()
})
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.profile-page {
  max-width: 1000px;
  margin: 0 auto;
}

.profile-layout {
  display: flex;
  gap: $spacing-lg;

  @media (max-width: 768px) {
    flex-direction: column;
  }
}

// 左侧个人信息卡片
.profile-card {
  width: 280px;
  min-width: 280px;
  background: $bg-white;
  border-radius: 16px;
  box-shadow: $shadow-md;
  height: fit-content;
  overflow: hidden;
}

.card-header {
  text-align: center;
  padding: 28px 24px 24px;
  background: linear-gradient(180deg, #4361ee 0%, #6366f1 100%);

  .avatar-upload {
    cursor: pointer;
    display: inline-block;

    .el-avatar {
      border: 3px solid rgba(255, 255, 255, 0.9);
      box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
      transition: transform 0.2s;

      &:hover {
        transform: scale(1.05);
      }
    }
  }

  .user-name {
    font-size: $font-size-xl;
    font-weight: 700;
    color: #fff;
    margin: 12px 0 6px;
  }

  .user-id {
    font-size: 11px;
    color: rgba(255, 255, 255, 0.6);
    font-family: monospace;
    letter-spacing: 0.5px;
  }
}

.card-body {
  padding: 8px 20px 20px;

  .info-row {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 12px 0;
    color: $text-secondary;
    font-size: 13px;

    &:not(:last-child) {
      border-bottom: 1px solid $border-lighter;
    }

    .info-label {
      color: $text-secondary;
      flex-shrink: 0;
    }

    .info-value {
      color: $text-primary;
      font-weight: 500;
      margin-left: auto;
      text-align: right;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }
}

// 右侧内容区
.profile-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: $spacing-md;
}

.stats-card {
  border-radius: 14px;

  :deep(.el-card__header) {
    padding: 14px 20px;
    background: #f8faff;
    border-bottom: 1px solid $border-lighter;

    h3 { font-size: 16px; margin: 0; font-weight: 600; }
  }
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  text-align: center;

  .stat-item {
    padding: 16px 12px;
    background: #f8faff;
    border-radius: 12px;
    transition: transform 0.2s;

    &:hover { transform: translateY(-2px); }

    .stat-value {
      display: block;
      font-size: 28px;
      font-weight: 700;
      background: linear-gradient(135deg, #4361ee, #6366f1);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
    }

    .stat-label {
      font-size: 12px;
      color: $text-secondary;
      margin-top: 4px;
    }
  }
}

.form-card {
  :deep(.el-card__header) {
    padding: $spacing-sm $spacing-lg;
    background: $bg-light;

    h3 { font-size: $font-size-md; margin: 0; }
  }
}

.logout-section {
  text-align: center;
  padding-top: $spacing-md;
}
</style>
