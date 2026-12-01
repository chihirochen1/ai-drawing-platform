<template>
  <div class="custom-pagination" v-if="total > 0">
    <el-pagination
      v-model:current-page="currentPage"
      v-model:page-size="pageSizeModel"
      :page-sizes="[8, 12, 20, 40]"
      :total="total"
      :background="true"
      layout="total, sizes, prev, pager, next, jumper"
      @size-change="handleSizeChange"
      @current-change="handlePageChange"
    />
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'

// 分页组件 - 封装Element Plus分页
const props = defineProps({
  total: { type: Number, default: 0 },
  page: { type: Number, default: 1 },
  pageSize: { type: Number, default: 12 }
})

const emit = defineEmits(['update:page', 'update:pageSize', 'change'])

const currentPage = ref(props.page)
const pageSizeModel = ref(props.pageSize)

// 同步外部page变化
watch(() => props.page, (val) => { currentPage.value = val })
watch(() => props.pageSize, (val) => { pageSizeModel.value = val })

const handlePageChange = (page) => {
  emit('update:page', page)
  emit('change')
}

const handleSizeChange = (size) => {
  // 每页条数变化必须回到第一页，否则会跳过前面的数据
  currentPage.value = 1
  emit('update:page', 1)
  emit('update:pageSize', size)
  emit('change')
}
</script>

<style lang="scss" scoped>
.custom-pagination {
  display: flex;
  justify-content: center;
  padding: 24px 0 8px;
}
</style>
