<template>
  <div class="loading-spinner" :class="{ fullscreen: fullscreen }">
    <div class="spinner-content">
      <svg class="spinner" viewBox="0 0 50 50">
        <circle class="path" cx="25" cy="25" r="20" fill="none" stroke-width="4"></circle>
      </svg>
      <p v-if="text" class="loading-text">{{ text }}</p>
    </div>
  </div>
</template>

<script setup>
// 加载动画组件 - 支持全屏/内嵌两种模式
defineProps({
  text: { type: String, default: '' },
  fullscreen: { type: Boolean, default: false }
})
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.loading-spinner {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: $spacing-xl;

  &.fullscreen {
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: rgba(255, 255, 255, 0.9);
    z-index: 9999;
  }
}

.spinner-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: $spacing-md;
}

.spinner {
  width: 48px;
  height: 48px;
  animation: rotate 1.5s linear infinite;
}

.path {
  stroke: $primary-color;
  stroke-linecap: round;
  animation: dash 1.5s ease-in-out infinite;
}

.loading-text {
  color: $text-secondary;
  font-size: $font-size-md;
}

@keyframes rotate {
  100% { transform: rotate(360deg); }
}

@keyframes dash {
  0% { stroke-dasharray: 1, 150; stroke-dashoffset: 0; }
  50% { stroke-dasharray: 90, 150; stroke-dashoffset: -35; }
  100% { stroke-dasharray: 90, 150; stroke-dashoffset: -124; }
}
</style>
