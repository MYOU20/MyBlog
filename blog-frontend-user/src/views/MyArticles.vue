<template>
  <div class="yq-page">
    <!-- 顶部 -->
    <header class="yq-page__header">
      <div class="yq-page__header-inner">
        <div class="yq-page__title-wrap">
          <button class="yq-iconbtn" @click="$router.push('/')" title="返回首页">
            <el-icon><ArrowLeft /></el-icon>
          </button>
          <h1 class="yq-page__title">我的文章</h1>
          <span class="yq-page__count" v-if="total">共 {{ total }} 篇</span>
        </div>
        <div class="yq-page__actions">
          <button class="yq-btn yq-btn--primary" @click="$router.push('/my/articles/create')">
            <el-icon><Plus /></el-icon>
            <span>新建文章</span>
          </button>
        </div>
      </div>
    </header>

    <main class="yq-page__main">
      <!-- 筛选区 -->
      <section class="yq-filter">
        <div class="yq-filter__row">
          <div class="yq-filter__search">
            <el-icon class="yq-filter__search-icon"><Search /></el-icon>
            <input
              v-model="filterForm.keyword"
              type="text"
              class="yq-filter__input"
              placeholder="搜索标题或摘要"
              @keyup.enter="loadArticles"
            />
          </div>
          <div class="yq-filter__chips">
            <button
              v-for="opt in statusOptions"
              :key="opt.value === null ? 'all' : opt.value"
              class="yq-chip"
              :class="{ 'is-active': filterForm.status === opt.value }"
              @click="setStatus(opt.value)"
            >
              {{ opt.label }}
            </button>
          </div>
        </div>

        <div class="yq-filter__row" v-if="categories.length || dateRange">
          <el-select
            v-model="filterForm.categoryId"
            placeholder="所有分类"
            clearable
            size="default"
            class="yq-filter__select"
            @change="loadArticles"
          >
            <el-option
              v-for="cat in categories"
              :key="cat.id"
              :label="cat.name"
              :value="cat.id"
            />
          </el-select>
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
            class="yq-filter__date"
            @change="handleDateChange"
          />
          <button class="yq-btn yq-btn--ghost" @click="resetFilter">重置</button>
        </div>
      </section>

      <!-- 列表 -->
      <section class="yq-articles" v-loading="loading">
        <div v-if="!loading && !articles.length" class="yq-empty">
          <p>没有匹配的文章</p>
          <button class="yq-btn yq-btn--primary" @click="$router.push('/my/articles/create')">
            <el-icon><Plus /></el-icon>
            <span>开始写第一篇</span>
          </button>
        </div>

        <article
          v-for="item in articles"
          :key="item.id"
          class="yq-article-row"
          @click="goRead(item)"
        >
          <div class="yq-article-row__main">
            <div class="yq-article-row__meta-top">
              <span :class="['yq-status', statusClass(item.status)]">
                {{ statusLabel(item.status) }}
              </span>
              <span class="yq-article-row__cat" v-if="getCategoryName(item.categoryId) !== '-'">
                {{ getCategoryName(item.categoryId) }}
              </span>
            </div>
            <h2 class="yq-article-row__title">{{ item.title || '无标题' }}</h2>
            <p class="yq-article-row__summary" v-if="item.summary">
              {{ item.summary }}
            </p>
            <div class="yq-article-row__meta-bottom">
              <span class="yq-article-row__date">{{ formatDate(item.createTime) }}</span>
              <span class="yq-article-row__views">
                <el-icon><View /></el-icon>
                {{ item.viewCount || 0 }}
              </span>
            </div>
          </div>
          <div class="yq-article-row__ops" @click.stop>
            <button class="yq-iconbtn" title="编辑" @click="editArticle(item.id)">
              <el-icon><Edit /></el-icon>
            </button>
            <button
              v-if="item.status === 2"
              class="yq-iconbtn"
              title="下架"
              @click="handleOffline(item.id)"
            >
              <el-icon><Hide /></el-icon>
            </button>
            <button
              v-if="item.status === 3"
              class="yq-iconbtn"
              title="重新上架"
              @click="handleOnline(item.id)"
            >
              <el-icon><Upload /></el-icon>
            </button>
            <button class="yq-iconbtn yq-iconbtn--danger" title="删除" @click="handleDelete(item.id)">
              <el-icon><Delete /></el-icon>
            </button>
          </div>
        </article>

        <!-- 分页 -->
        <div v-if="total > pageSize" class="yq-pagination">
          <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :total="total"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            background
            @size-change="loadArticles"
            @current-change="loadArticles"
          />
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMyArticles, offlineArticle, deleteArticle, updateArticle } from '../api/article'
import { getCategories } from '../api/category'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft, Plus, Search, View, Edit, Delete, Hide, Upload
} from '@element-plus/icons-vue'

const router = useRouter()

const articles = ref([])
const categories = ref([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dateRange = ref(null)

const statusOptions = [
  { label: '全部', value: null },
  { label: '已发布', value: 2 },
  { label: '草稿', value: 0 },
  { label: '待审核', value: 1 },
  { label: '已下架', value: 3 }
]

const filterForm = reactive({
  status: null,
  categoryId: null,
  keyword: '',
  startDate: null,
  endDate: null
})

const setStatus = (val) => {
  filterForm.status = val
  currentPage.value = 1
  loadArticles()
}

const loadArticles = async () => {
  loading.value = true
  try {
    const params = {
      current: currentPage.value,
      size: pageSize.value,
      status: filterForm.status,
      categoryId: filterForm.categoryId,
      keyword: filterForm.keyword,
      startDate: filterForm.startDate,
      endDate: filterForm.endDate
    }
    const res = await getMyArticles(params)
    articles.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    ElMessage.error('加载文章失败')
  } finally {
    loading.value = false
  }
}

const loadCategories = async () => {
  try {
    const res = await getCategories()
    categories.value = res.data || []
  } catch (error) {
    console.error('加载分类失败', error)
  }
}

const handleDateChange = (dates) => {
  if (dates && dates.length === 2) {
    filterForm.startDate = dates[0]
    filterForm.endDate = dates[1]
  } else {
    filterForm.startDate = null
    filterForm.endDate = null
  }
  loadArticles()
}

const resetFilter = () => {
  filterForm.status = null
  filterForm.categoryId = null
  filterForm.keyword = ''
  filterForm.startDate = null
  filterForm.endDate = null
  dateRange.value = null
  currentPage.value = 1
  loadArticles()
}

const getCategoryName = (categoryId) => {
  if (!categoryId) return '-'
  const category = categories.value.find(cat => cat.id === categoryId)
  return category ? category.name : '-'
}

const statusLabel = (status) => {
  const map = { 0: '草稿', 1: '待审核', 2: '已发布', 3: '已下架' }
  return map[status] ?? '未知'
}

const statusClass = (status) => {
  return {
    0: 'is-draft',
    1: 'is-pending',
    2: 'is-published',
    3: 'is-offline'
  }[status] || ''
}

const formatDate = (date) => {
  if (!date) return '-'
  const d = new Date(date)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const goRead = (item) => {
  if (item.status === 2) {
    router.push(`/article/${item.id}`)
  } else {
    router.push(`/my/articles/edit/${item.id}`)
  }
}

const editArticle = (id) => {
  router.push(`/my/articles/edit/${id}`)
}

const handleOffline = async (id) => {
  try {
    await ElMessageBox.confirm('确定要下架这篇文章吗？下架后其他人将无法查看，只有你自己可见。', '提示', {
      type: 'warning',
      confirmButtonText: '确定下架',
      cancelButtonText: '取消'
    })
    await offlineArticle(id)
    ElMessage.success('文章已下架')
    loadArticles()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error('下架失败')
  }
}

const handleOnline = async (id) => {
  try {
    await updateArticle(id, { status: 2 })
    ElMessage.success('文章已重新上架')
    loadArticles()
  } catch (error) {
    ElMessage.error('上架失败')
  }
}

const handleDelete = async (id) => {
  try {
    await ElMessageBox.confirm('确定要删除这篇文章吗？删除后无法恢复。', '提示', {
      type: 'warning',
      confirmButtonText: '确定删除',
      cancelButtonText: '取消'
    })
    await deleteArticle(id)
    ElMessage.success('文章已删除')
    const index = articles.value.findIndex(a => a.id === id)
    if (index !== -1) {
      articles.value.splice(index, 1)
      total.value = Math.max(0, total.value - 1)
    }
    if (articles.value.length === 0 && currentPage.value > 1) {
      currentPage.value--
    }
    loadArticles()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error('删除失败')
  }
}

onMounted(() => {
  loadCategories()
  loadArticles()
})
</script>

<style scoped>
.yq-page {
  min-height: 100vh;
  background: var(--yq-bg-canvas);
  font-family: var(--yq-font-sans);
  color: var(--yq-text-primary);
}

/* 顶部 */
.yq-page__header {
  background: var(--yq-bg-page);
  border-bottom: 1px solid var(--yq-border-soft);
  position: sticky;
  top: 0;
  z-index: 30;
}

.yq-page__header-inner {
  max-width: var(--yq-page-max);
  margin: 0 auto;
  padding: 0 24px;
  height: var(--yq-header-height);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.yq-page__title-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.yq-page__title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--yq-text-title);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-page__count {
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-tertiary);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-page__actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.yq-iconbtn {
  width: 32px;
  height: 32px;
  border: none;
  background: transparent;
  border-radius: var(--yq-radius-md);
  color: var(--yq-text-secondary);
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  transition: all 0.15s ease;
}
.yq-iconbtn:hover {
  background: var(--yq-fill-hover);
  color: var(--yq-text-primary);
}
.yq-iconbtn--danger:hover {
  background: rgba(245, 63, 63, 0.08);
  color: var(--yq-danger);
}

.yq-btn {
  height: 32px;
  padding: 0 14px;
  border: 1px solid var(--yq-border-soft);
  background: var(--yq-bg-page);
  color: var(--yq-text-primary);
  border-radius: var(--yq-radius-md);
  font-size: var(--yq-fs-sm);
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  letter-spacing: var(--yq-tracking-cn);
  transition: all 0.15s ease;
}
.yq-btn:hover {
  background: var(--yq-fill-hover);
}
.yq-btn--ghost {
  border-color: transparent;
  background: transparent;
  color: var(--yq-text-secondary);
}
.yq-btn--ghost:hover {
  background: var(--yq-fill-hover);
}
.yq-btn--primary {
  background: var(--yq-brand);
  color: #fff;
  border-color: var(--yq-brand);
}
.yq-btn--primary:hover {
  background: var(--yq-brand-hover);
  border-color: var(--yq-brand-hover);
}

/* 主区 */
.yq-page__main {
  max-width: var(--yq-page-max);
  margin: 0 auto;
  padding: 24px;
}

/* 筛选 */
.yq-filter {
  background: var(--yq-bg-page);
  border: 1px solid var(--yq-border-soft);
  border-radius: var(--yq-radius-md);
  padding: 16px 20px;
  margin-bottom: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yq-filter__row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.yq-filter__search {
  position: relative;
  flex: 1;
  min-width: 240px;
  max-width: 360px;
}

.yq-filter__search-icon {
  position: absolute;
  left: 10px;
  top: 50%;
  transform: translateY(-50%);
  color: var(--yq-text-tertiary);
  font-size: 16px;
}

.yq-filter__input {
  width: 100%;
  height: 32px;
  padding: 0 12px 0 32px;
  border: 1px solid var(--yq-border-soft);
  border-radius: var(--yq-radius-md);
  background: var(--yq-bg-canvas);
  font-size: var(--yq-fs-sm);
  font-family: inherit;
  color: var(--yq-text-primary);
  outline: none;
  transition: all 0.15s ease;
  letter-spacing: var(--yq-tracking-cn);
}
.yq-filter__input:focus {
  border-color: var(--yq-brand);
  background: var(--yq-bg-page);
}

.yq-filter__chips {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.yq-chip {
  height: 28px;
  padding: 0 12px;
  border: none;
  background: transparent;
  border-radius: var(--yq-radius-md);
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-secondary);
  cursor: pointer;
  letter-spacing: var(--yq-tracking-cn);
  transition: all 0.15s ease;
}
.yq-chip:hover {
  background: var(--yq-fill-hover);
  color: var(--yq-text-primary);
}
.yq-chip.is-active {
  background: var(--yq-brand-soft);
  color: var(--yq-brand);
  font-weight: 500;
}

.yq-filter__select {
  width: 160px;
}
.yq-filter__date {
  width: 260px;
}

/* 列表 */
.yq-articles {
  background: var(--yq-bg-page);
  border: 1px solid var(--yq-border-soft);
  border-radius: var(--yq-radius-md);
  overflow: hidden;
}

.yq-article-row {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 20px 24px;
  border-bottom: 1px solid var(--yq-border-soft);
  cursor: pointer;
  transition: background 0.15s ease;
}
.yq-article-row:last-child {
  border-bottom: none;
}
.yq-article-row:hover {
  background: var(--yq-fill-hover);
}

.yq-article-row__main {
  flex: 1;
  min-width: 0;
}

.yq-article-row__meta-top {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.yq-status {
  display: inline-flex;
  align-items: center;
  height: 20px;
  padding: 0 8px;
  font-size: var(--yq-fs-xs);
  border-radius: var(--yq-radius-sm);
  letter-spacing: var(--yq-tracking-cn);
}
.yq-status.is-draft {
  background: var(--yq-fill-active);
  color: var(--yq-text-secondary);
}
.yq-status.is-pending {
  background: rgba(255, 153, 0, 0.12);
  color: var(--yq-warning);
}
.yq-status.is-published {
  background: var(--yq-brand-soft);
  color: var(--yq-brand);
}
.yq-status.is-offline {
  background: rgba(245, 63, 63, 0.1);
  color: var(--yq-danger);
}

.yq-article-row__cat {
  font-size: var(--yq-fs-xs);
  color: var(--yq-text-tertiary);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-article-row__title {
  margin: 0 0 6px;
  font-size: var(--yq-fs-md);
  font-weight: 600;
  color: var(--yq-text-title);
  letter-spacing: var(--yq-tracking-cn);
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
}

.yq-article-row__summary {
  margin: 0 0 8px;
  font-size: var(--yq-fs-sm);
  line-height: 1.6;
  color: var(--yq-text-secondary);
  letter-spacing: var(--yq-tracking-cn);
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.yq-article-row__meta-bottom {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: var(--yq-fs-xs);
  color: var(--yq-text-tertiary);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-article-row__views {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.yq-article-row__ops {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.yq-empty {
  padding: 80px 24px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  color: var(--yq-text-tertiary);
}
.yq-empty p {
  margin: 0;
  font-size: var(--yq-fs-md);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-pagination {
  display: flex;
  justify-content: center;
  padding: 20px;
  border-top: 1px solid var(--yq-border-soft);
}

@media (max-width: 768px) {
  .yq-page__main { padding: 16px; }
  .yq-article-row { padding: 16px; flex-direction: column; }
  .yq-filter__select, .yq-filter__date { width: 100%; }
}
</style>
