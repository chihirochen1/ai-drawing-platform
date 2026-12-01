<template>
  <div class="work-card" @click="handlePreview">
    <!-- 作品图片 -->
    <div class="card-image">
      <img :src="work.imageUrl" :alt="work.title" loading="lazy" @error="e => e.target.style.display = 'none'" />
      <!-- 悬浮操作层 -->
      <div class="card-overlay">
        <div class="overlay-actions">
          <el-button
            v-if="showLike"
            :type="work.isLiked ? 'danger' : 'default'"
            size="small"
            circle
            @click.stop="handleLike"
          >
            <el-icon><StarFilled v-if="work.isLiked" /><Star v-else /></el-icon>
          </el-button>
        </div>
      </div>
      <!-- 状态标签 -->
      <div class="card-status" v-if="work.status === 'draft'">
        <el-tag size="small" type="info">草稿</el-tag>
      </div>
    </div>

    <!-- 作品信息 -->
    <div class="card-info">
      <h4 class="card-title">{{ work.title }}</h4>
      <div class="card-meta">
        <span class="author" v-if="work.authorNickname">
          <el-icon><User /></el-icon>
          {{ work.authorNickname }}
        </span>
        <div class="card-stats">
          <span class="stat" v-if="showStats">
            <el-icon><StarFilled /></el-icon>
            {{ work.likes || 0 }}
          </span>
          <span class="stat" v-if="showStats">
            <el-icon><View /></el-icon>
            {{ work.views || 0 }}
          </span>
          <span class="time">{{ formatDate(work.createdAt) }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { Star, StarFilled, View, User } from '@element-plus/icons-vue'

// 作品卡片组件 - 用于广场瀑布流和我的作品网格
const props = defineProps({
  work: { type: Object, required: true },
  showLike: { type: Boolean, default: true },  // 是否显示点赞按钮
  showStats: { type: Boolean, default: true }  // 是否显示统计信息
})

const emit = defineEmits(['preview', 'like'])

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  if (Number.isNaN(d.getTime())) return ''
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${month}-${day}`
}

const handlePreview = () => emit('preview', props.work)
const handleLike = () => emit('like', props.work)
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.work-card {
  background: $bg-white;
  border-radius: 14px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
  break-inside: avoid;

  &:hover {
    transform: translateY(-6px);
    box-shadow: 0 12px 32px rgba(0, 0, 0, 0.1);

    .card-overlay {
      opacity: 1;
    }
  }
}

.card-image {
  position: relative;
  width: 100%;
  overflow: hidden;
  background: linear-gradient(135deg, #f0f2f7, #e8eaf0);

  img {
    width: 100%;
    display: block;
    transition: transform 0.6s cubic-bezier(0.4, 0, 0.2, 1);
  }

  &:hover img {
    transform: scale(1.08);
  }
}

.card-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(0,0,0,0.05) 0%, rgba(0,0,0,0.35) 60%);
  display: flex;
  align-items: flex-end;
  justify-content: flex-end;
  padding: 12px;
  opacity: 0;
  transition: opacity 0.3s;
}

.card-status {
  position: absolute;
  top: 10px;
  left: 10px;
}

.card-info {
  padding: 12px 14px 14px;
}

.card-title {
  font-size: 14px;
  font-weight: 600;
  color: $text-primary;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-meta {
  display: flex;
  flex-direction: column;
  gap: 3px;

  .author {
    font-size: 12px;
    color: $text-secondary;
    display: flex;
    align-items: center;
    gap: 4px;
  }

  .card-stats {
    display: flex;
    align-items: center;
    gap: 12px;
    font-size: 12px;
    color: $text-secondary;

    .stat {
      display: flex;
      align-items: center;
      gap: 3px;
      color: $text-secondary;
    }

    .time {
      margin-left: auto;
      color: $text-placeholder;
    }
  }
}
</style>
