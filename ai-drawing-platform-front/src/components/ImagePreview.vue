<template>
  <teleport to="body">
    <transition name="fade">
      <div v-if="visible" class="image-preview-overlay" @click.self="close">
        <!-- 关闭按钮 -->
        <div class="preview-header">
          <span class="preview-title">{{ title }}</span>
          <el-button circle :icon="Close" @click="close" class="close-btn" />
        </div>

        <!-- 图片容器 -->
        <div class="preview-body">
          <img :src="src" :alt="title" class="preview-image" />
        </div>

        <!-- 底部信息 -->
        <div class="preview-footer" v-if="info">
          <span>{{ info }}</span>
        </div>
      </div>
    </transition>
  </teleport>
</template>

<script setup>
import { Close } from '@element-plus/icons-vue'
import { watch, onUnmounted } from 'vue'

// 图片预览组件 - 全屏大图预览
const props = defineProps({
  visible: { type: Boolean, default: false },
  src: { type: String, default: '' },
  title: { type: String, default: '作品预览' },
  info: { type: String, default: '' }
})

const emit = defineEmits(['update:visible'])

const close = () => {
  emit('update:visible', false)
}

// ESC键关闭：保存同一个 handler 引用，打开时绑定、关闭/卸载时移除
const handleKeydown = (e) => {
  if (e.key === 'Escape') close()
}

watch(() => props.visible, (val) => {
  if (val) {
    document.addEventListener('keydown', handleKeydown)
  } else {
    document.removeEventListener('keydown', handleKeydown)
  }
})

onUnmounted(() => {
  document.removeEventListener('keydown', handleKeydown)
})
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.image-preview-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.92);
  z-index: 9999;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.preview-header {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 $spacing-lg;

  .preview-title {
    color: #fff;
    font-size: $font-size-lg;
  }

  .close-btn {
    color: #fff;
    background: rgba(255, 255, 255, 0.1);
    border: none;

    &:hover {
      background: rgba(255, 255, 255, 0.2);
    }
  }
}

.preview-body {
  display: flex;
  align-items: center;
  justify-content: center;
  max-width: 90vw;
  max-height: 80vh;

  .preview-image {
    max-width: 100%;
    max-height: 80vh;
    object-fit: contain;
    border-radius: $border-radius-sm;
    box-shadow: 0 4px 32px rgba(0, 0, 0, 0.3);
  }
}

.preview-footer {
  position: absolute;
  bottom: 24px;
  color: rgba(255, 255, 255, 0.7);
  font-size: $font-size-sm;
}
</style>
