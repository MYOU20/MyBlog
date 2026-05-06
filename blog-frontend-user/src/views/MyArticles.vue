
<template>
  <div class="my-articles">
    <el-container>
      <el-header>
        <div class="header-content">
          <h1 @click="$router.push('/')" style="cursor: pointer;">我的文章</h1>
          <div>
            <el-button type="primary" @click="$router.push('/my/articles/create')">新建文章</el-button>
            <el-button @click="$router.push('/')">返回首页</el-button>
          </div>
        </div>
      </el-header>

      <el-main>
        <div class="filter-bar">
          <el-form :inline="true" :model="filterForm">
            <el-form-item label="状态">
              <el-select v-model="filterForm.status" placeholder="全部" clearable style="width: 150px">
                <el-option label="草稿" :value="0" />
                <el-option label="待审核" :value="1" />
                <el-option label="已发布" :value="2" />
                <el-option label="已下架" :value="3" />
              </el-select>
            </el-form-item>
            <el-form-item label="分类">
              <el-select v-model="filterForm.categoryId" placeholder="全部" clearable style="width: 150px">
                <el-option
                    v-for="cat in categories"
                    :key="cat.id"
                    :label="cat.name"
                    :value="cat.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="日期">
              <el-date-picker
                  v-model="dateRange"
                  type="daterange"
                  range-separator="至"
                  start-placeholder="开始日期"
                  end-placeholder="结束日期"
                  format="YYYY-MM-DD"
                  value-format="YYYY-MM-DD"
                  style="width: 240px"
                  @change="handleDateChange"
              />
            </el-form-item>
            <el-form-item label="关键词">
              <el-input
                  v-model="filterForm.keyword"
                  placeholder="搜索标题或摘要"
                  style="width: 200px"
                  clearable
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="loadArticles">搜索</el-button>
              <el-button @click="resetFilter">重置</el-button>
            </el-form-item>
          </el-form>
        </div>

        <el-table :data="articles" style="width: 100%" v-loading="loading">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="title" label="标题" min-width="200" />
          <el-table-column prop="categoryId" label="分类" width="120">
            <template #default="scope">
              <span>{{ getCategoryName(scope.row.categoryId) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="100">
            <template #default="scope">
              <el-tag v-if="scope.row.status === 0" type="info">草稿</el-tag>
              <el-tag v-else-if="scope.row.status === 1" type="warning">待审核</el-tag>
              <el-tag v-else-if="scope.row.status === 2" type="success">已发布</el-tag>
              <el-tag v-else-if="scope.row.status === 3" type="danger">已下架</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="viewCount" label="浏览量" width="100" />
          <el-table-column prop="createTime" label="创建时间" width="180" />
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="scope">
              <el-button size="small" @click="editArticle(scope.row.id)">编辑</el-button>
              <el-button
                  v-if="scope.row.status === 2"
                  size="small"
                  type="warning"
                  @click="handleOffline(scope.row.id)"
              >
                下架
              </el-button>
              <el-button
                  v-if="scope.row.status === 3"
                  size="small"
                  type="success"
                  @click="handleOnline(scope.row.id)"
              >
                上架
              </el-button>
              <el-button size="small" type="danger" @click="handleDelete(scope.row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :total="total"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="loadArticles"
            @current-change="loadArticles"
            style="margin-top: 20px; justify-content: center;"
        />
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMyArticles, offlineArticle, deleteArticle, updateArticle } from '../api/article'
import { getCategories } from '../api/category'
import { ElMessage, ElMessageBox } from 'element-plus'

const router = useRouter()

const articles = ref([])
const categories = ref([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dateRange = ref(null)

const filterForm = reactive({
  status: null,
  categoryId: null,
  keyword: '',
  startDate: null,
  endDate: null
})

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
    articles.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    ElMessage.error('加载文章失败')
  } finally {
    loading.value = false
  }
}

const loadCategories = async () => {
  try {
    const res = await getCategories()
    categories.value = res.data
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

const editArticle = (id) => {
  router.push(`/my/articles/edit/${id}`)
}

const handleOffline = async (id) => {
  try {
    await ElMessageBox.confirm('确定要下架这篇文章吗？下架后其他人将无法查看，只有您自己可见。', '提示', {
      type: 'warning'
    })
    await offlineArticle(id)
    ElMessage.success('文章已下架')
    loadArticles()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('下架失败')
    }
  }
}

const handleOnline = async (id) => {
  try {
    await updateArticle(id, { status: 2 }) // 2 = PUBLISHED
    ElMessage.success('文章已重新上架')
    loadArticles()
  } catch (error) {
    ElMessage.error('上架失败')
  }
}

const handleDelete = async (id) => {
  try {
    await ElMessageBox.confirm('确定要删除这篇文章吗？删除后无法恢复。', '提示', {
      type: 'warning'
    })
    await deleteArticle(id)
    ElMessage.success('文章已删除')

    // 立即从列表中移除，提升用户体验
    const index = articles.value.findIndex(article => article.id === id)
    if (index !== -1) {
      articles.value.splice(index, 1)
      total.value = Math.max(0, total.value - 1)
    }

    // 如果当前页没有文章了，且不是第一页，则跳转到上一页
    if (articles.value.length === 0 && currentPage.value > 1) {
      currentPage.value--
    }

    // 重新加载列表以确保数据同步
    loadArticles()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

onMounted(() => {
  loadCategories()
  loadArticles()
})
</script>

<style scoped>
.my-articles {
  min-height: 100vh;
  background: #f5f5f5;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 100%;
}

.header-content h1 {
  margin: 0;
  color: #409eff;
}

.filter-bar {
  background: white;
  padding: 20px;
  margin-bottom: 20px;
  border-radius: 4px;
}
</style>

