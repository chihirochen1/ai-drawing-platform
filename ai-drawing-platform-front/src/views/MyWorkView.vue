<template>
  <div class="page-container my-work-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2>我的作品</h2>
      <p class="page-desc">管理你的AI创作作品</p>
    </div>

    <!-- 工具栏 -->
    <div class="toolbar">
      <!-- 分类标签 -->
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="全部作品" name="all" />
        <el-tab-pane label="已发布" name="published" />
        <el-tab-pane label="草稿箱" name="draft" />
      </el-tabs>

      <!-- 批量删除 -->
      <el-button
        v-if="selectedIds.length > 0"
        type="danger"
        :icon="Delete"
        @click="handleBatchDelete"
      >
        批量删除 ({{ selectedIds.length }})
      </el-button>
    </div>

    <!-- 加载状态 -->
    <LoadingSpinner v-if="loading" text="正在加载作品..." />

    <!-- 作品网格 -->
    <div v-else-if="works.length > 0" class="works-grid">
      <div
        v-for="work in works"
        :key="work.id"
        class="work-item"
        :class="{ selected: selectedIds.includes(work.id) }"
      >
        <!-- 多选框 -->
        <el-checkbox
          :model-value="selectedIds.includes(work.id)"
          class="work-checkbox"
          @click.stop
          @update:model-value="checked => toggleSelect(work.id, checked)"
        />

        <!-- 缩略图 -->
        <div class="work-thumb" @click="handlePreview(work)">
          <img v-if="work.imageUrl && !failedImages.has(work.id)" :src="work.imageUrl" :alt="work.title" @error="onImageError(work.id)" />
          <div v-if="!work.imageUrl || failedImages.has(work.id)" class="no-image">
            <el-icon :size="32"><Picture /></el-icon>
          </div>
          <el-tag
            class="status-tag"
            :type="work.status === 'published' ? 'success' : 'info'"
            size="small"
          >
            {{ work.status === 'published' ? '已发布' : '草稿' }}
          </el-tag>
        </div>

        <!-- 作品信息 -->
        <div class="work-info">
          <h4 class="work-title">{{ work.title }}</h4>
          <div class="work-meta">
            <span>{{ formatDate(work.createdAt) }}</span>
            <span v-if="work.status === 'published'">
              ❤️ {{ work.likes }} · 👁️ {{ work.views }}
            </span>
          </div>
        </div>

        <!-- 操作按钮 -->
        <div class="work-actions">
          <el-button
            size="small"
            :icon="Refresh"
            @click="handleRegenerate(work)"
          >
            重新生成
          </el-button>
          <el-button
            size="small"
            :icon="Edit"
            @click="handleEdit(work)"
          >
            编辑提示词
          </el-button>
          <el-button
            v-if="work.status === 'draft'"
            size="small"
            type="success"
            :icon="Upload"
            @click="handlePublish(work)"
          >
            发布
          </el-button>
          <el-button
            v-if="work.status === 'published'"
            size="small"
            :icon="CloseBold"
            @click="handleUnpublish(work)"
          >
            取消发布
          </el-button>
          <el-popconfirm
            title="确定要删除该作品吗？"
            confirm-button-text="确定"
            @confirm="handleDelete(work)"
          >
            <template #reference>
              <el-button size="small" type="danger" :icon="Delete">删除</el-button>
            </template>
          </el-popconfirm>
        </div>
      </div>
    </div>

    <!-- 空状态 -->
    <el-empty v-if="!loading && works.length === 0" :description="emptyText" />

    <!-- 分页 -->
    <Pagination
      v-if="total > 0"
      v-model:page="page"
      v-model:page-size="pageSize"
      :total="total"
      @change="fetchWorks"
    />

    <!-- 图片预览 -->
    <ImagePreview
      v-model:visible="previewVisible"
      :src="previewImage"
      :title="previewTitle"
    />

    <!-- 编辑提示词弹窗 -->
    <el-dialog v-model="editVisible" title="编辑提示词" width="600px">
      <el-form :model="editForm" label-position="top">
        <el-form-item label="作品名称">
          <el-input v-model="editForm.title" placeholder="请输入作品名称" />
        </el-form-item>
        <el-form-item label="正向提示词">
          <el-input v-model="editForm.prompt" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="反向提示词">
          <el-input v-model="editForm.negativePrompt" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveEdit">保存修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import {
  getWorks, getWorkDetail, updateWork,
  deleteWork, batchDeleteWorks, publishWork, unpublishWork
} from '@/api/works'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Edit, Delete, CloseBold, Picture, Upload } from '@element-plus/icons-vue'
import Pagination from '@/components/Pagination.vue'
import ImagePreview from '@/components/ImagePreview.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'

const router = useRouter()
const userStore = useUserStore()

// ===== 状态 =====
const works = ref([])
const loading = ref(false)
const activeTab = ref('all')
const selectedIds = ref([])
const page = ref(1)
const pageSize = ref(12)
const total = ref(0)
const failedImages = ref(new Set())

// 预览
const previewVisible = ref(false)
const previewImage = ref('')
const previewTitle = ref('')

// 编辑
const editVisible = ref(false)
const editingWork = ref(null)
const editForm = ref({ title: '', prompt: '', negativePrompt: '' })

const emptyText = computed(() => {
  const map = { all: '还没有作品，快去创作吧！', published: '暂无已发布作品', draft: '草稿箱为空' }
  return map[activeTab.value] || '暂无作品'
})

// ===== 方法 =====
// 请求序号：快速切 tab 时只接受最后一次响应
let fetchSeq = 0

const fetchWorks = async () => {
  const seq = ++fetchSeq
  loading.value = true
  try {
    const params = {
      page: page.value,
      pageSize: pageSize.value,
      userId: userStore.userId,
      status: activeTab.value  // 由后端按状态分页筛选
    }
    const res = await getWorks(params)
    if (seq !== fetchSeq) return  // 过期响应，丢弃
    works.value = res.data.list
    total.value = res.data.total
    failedImages.value = new Set()  // 重置失败图片记录
  } catch {
    if (seq === fetchSeq) works.value = []
  } finally {
    if (seq === fetchSeq) loading.value = false
  }
}

const handleTabChange = () => {
  page.value = 1
  selectedIds.value = []
  fetchWorks()
}

const toggleSelect = (id, checked) => {
  selectedIds.value = checked
    ? [...selectedIds.value, id]
    : selectedIds.value.filter(x => x !== id)
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  if (Number.isNaN(d.getTime())) return ''
  return d.toLocaleDateString('zh-CN')
}

const onImageError = (workId) => {
  failedImages.value = new Set([...failedImages.value, workId])
}

const handlePreview = (work) => {
  previewImage.value = work.imageUrl
  previewTitle.value = work.title
  previewVisible.value = true
}

// 重新生成 - 跳转到创作页
const handleRegenerate = (work) => {
  router.push({ path: '/create', query: { editId: work.id } })
}

// 编辑提示词
const handleEdit = (work) => {
  editingWork.value = work
  editForm.value = {
    title: work.title,
    prompt: work.prompt,
    negativePrompt: work.negativePrompt
  }
  editVisible.value = true
}

const handleSaveEdit = async () => {
  if (!editingWork.value) return
  try {
    await updateWork(editingWork.value.id, editForm.value)
    ElMessage.success('修改保存成功')
    editVisible.value = false
    fetchWorks()
  } catch (error) {

    console.error('请求失败:', error)
  }
}

// 删除
const handleDelete = async (work) => {
  try {
    await deleteWork(work.id)
    ElMessage.success('删除成功')
    fetchWorks()
  } catch (error) {

    console.error('请求失败:', error)
  }
}

// 批量删除
const handleBatchDelete = async () => {
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedIds.value.length} 个作品？`, '批量删除', { type: 'warning' })
    await batchDeleteWorks(selectedIds.value)
    ElMessage.success('批量删除成功')
    selectedIds.value = []
    fetchWorks()
  } catch (error) {

    console.error('请求失败:', error)
  }
}

// 发布
const handlePublish = async (work) => {
  try {
    await publishWork(work.id)
    ElMessage.success('发布成功')
    fetchWorks()
  } catch (error) {

    console.error('请求失败:', error)
  }
}

// 取消发布
const handleUnpublish = async (work) => {
  try {
    await unpublishWork(work.id)
    ElMessage.success('已取消发布')
    fetchWorks()
  } catch (error) {

    console.error('请求失败:', error)
  }
}

onMounted(fetchWorks)
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.my-work-page {
  max-width: 1400px;
  margin: 0 auto;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
  background: $bg-white;
  padding: 0 16px;
  border-radius: 12px;
  box-shadow: $shadow-sm;

  :deep(.el-tabs__header) {
    margin-bottom: 0;
  }
}

.works-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;

  @media (max-width: 1400px) { grid-template-columns: repeat(3, 1fr); }
  @media (max-width: 1000px) { grid-template-columns: repeat(2, 1fr); }
}

.work-item {
  background: $bg-white;
  border-radius: 14px;
  overflow: hidden;
  box-shadow: $shadow-card;
  transition: all 0.3s;
  position: relative;

  &:hover {
    box-shadow: $shadow-lg;
    transform: translateY(-4px);
  }

  &.selected {
    box-shadow: 0 0 0 2px $primary-color, $shadow-md;
  }
}

.work-checkbox {
  position: absolute;
  top: $spacing-sm;
  left: $spacing-sm;
  z-index: 2;
}

.work-thumb {
  width: 100%;
  aspect-ratio: 1;
  background: $border-lighter;
  cursor: pointer;
  position: relative;
  overflow: hidden;

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    transition: transform 0.3s ease;

    &:hover {
      transform: scale(1.05);
    }
  }

  .no-image {
    width: 100%;
    height: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    color: $text-placeholder;
  }

  .status-tag {
    position: absolute;
    top: $spacing-sm;
    right: $spacing-sm;
  }
}

.work-info {
  padding: $spacing-sm $spacing-md;

  .work-title {
    font-size: $font-size-md;
    font-weight: 500;
    margin-bottom: 4px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .work-meta {
    font-size: $font-size-xs;
    color: $text-secondary;
    display: flex;
    justify-content: space-between;
  }
}

.work-actions {
  padding: $spacing-sm $spacing-md $spacing-md;
  display: flex;
  flex-wrap: wrap;
  gap: $spacing-sm;
}
</style>
