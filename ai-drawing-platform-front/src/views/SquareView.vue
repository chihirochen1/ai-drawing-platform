<template>
  <div class="page-container square-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2>作品广场</h2>
      <p class="page-desc">浏览所有AI生成的精彩作品，发现灵感</p>
    </div>

    <!-- 搜索和筛选栏 -->
    <div class="filter-bar">
      <div class="search-box">
        <el-input
          v-model="keyword"
          placeholder="搜索作品名称或提示词..."
          :prefix-icon="Search"
          size="large"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
      </div>
      <div class="filter-tabs">
        <el-radio-group v-model="sort" @change="handleSearch" size="default">
          <el-radio-button value="latest">最新</el-radio-button>
          <el-radio-button value="popular">热门</el-radio-button>
        </el-radio-group>
        <el-select
          v-model="styleFilter"
          placeholder="风格筛选"
          clearable
          @change="handleSearch"
          style="width: 140px"
        >
          <el-option label="全部风格" value="" />
          <el-option label="二次元" value="二次元" />
          <el-option label="写实" value="写实" />
          <el-option label="国风" value="国风" />
          <el-option label="科幻" value="科幻" />
          <el-option label="插画" value="插画" />
        </el-select>
      </div>
    </div>

    <!-- 加载状态 -->
    <LoadingSpinner v-if="loading" text="正在加载作品..." />

    <!-- 作品瀑布流 -->
    <div v-else class="waterfall" ref="waterfallRef">
      <WorkCard
        v-for="work in works"
        :key="work.id"
        :work="work"
        @preview="handlePreview"
        @like="handleLike"
      />
    </div>

    <!-- 空状态 -->
    <el-empty v-if="!loading && works.length === 0" description="暂无作品" />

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
      :info="previewInfo"
    />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getWorks, likeWork } from '@/api/works'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import WorkCard from '@/components/WorkCard.vue'
import Pagination from '@/components/Pagination.vue'
import ImagePreview from '@/components/ImagePreview.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'

const userStore = useUserStore()

// ===== 状态 =====
const works = ref([])
const loading = ref(false)
const keyword = ref('')
const sort = ref('latest')
const styleFilter = ref('')
const page = ref(1)
const pageSize = ref(12)
const total = ref(0)

// 图片预览
const previewVisible = ref(false)
const previewImage = ref('')
const previewTitle = ref('')
const previewInfo = ref('')

// ===== 方法 =====
// 请求序号：快速切 tab/搜索/翻页时只接受最后一次响应
let fetchSeq = 0

// 获取作品列表
const fetchWorks = async () => {
  const seq = ++fetchSeq
  loading.value = true
  try {
    const res = await getWorks({
      page: page.value,
      pageSize: pageSize.value,
      keyword: keyword.value,
      sort: sort.value,
      style: styleFilter.value
    })
    if (seq !== fetchSeq) return  // 过期响应，丢弃
    // isLiked 由后端按当前登录用户计算，前端不再猜测
    works.value = res.data.list.map(w => ({ ...w, isLiked: w.isLiked === true }))
    total.value = res.data.total
  } catch {
    if (seq === fetchSeq) works.value = []
  } finally {
    if (seq === fetchSeq) loading.value = false
  }
}

// 搜索
const handleSearch = () => {
  page.value = 1
  fetchWorks()
}

// 预览作品大图
const handlePreview = (work) => {
  previewImage.value = work.imageUrl
  previewTitle.value = work.title
  previewInfo.value = `作者: ${work.authorNickname} | 点赞: ${work.likes} | 浏览: ${work.views}`
  previewVisible.value = true
}

// 点赞/取消点赞
const handleLike = async (work) => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录后再点赞')
    return
  }
  try {
    const res = await likeWork(work.id)
    work.isLiked = res.data.isLiked
    work.likes = res.data.likes
    ElMessage.success(res.message)
  } catch {
    // 错误已在拦截器中处理
  }
}

onMounted(() => {
  fetchWorks()
})
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.square-page {
  max-width: 1400px;
  margin: 0 auto;
}

.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
  flex-wrap: wrap;
  padding: 16px 20px;
  background: $bg-white;
  border-radius: 14px;
  box-shadow: $shadow-sm;

  .search-box {
    flex: 1;
    max-width: 420px;
  }

  .filter-tabs {
    display: flex;
    align-items: center;
    gap: 12px;
  }
}

// 瀑布流布局
.waterfall {
  columns: 4;
  column-gap: 16px;

  @media (max-width: 1400px) { columns: 3; }
  @media (max-width: 1000px) { columns: 2; }

  .work-card {
    margin-bottom: 16px;
  }
}
</style>
