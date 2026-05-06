<template>
  <div class="search-page">
    <el-container>
      <el-header class="page-header">
        <div class="header-content">
          <div class="header-left">
            <el-button :icon="ArrowLeft" @click="$router.push('/')" circle />
            <h1>搜索文章</h1>
          </div>
          <div class="header-right">
            <el-button v-if="!userStore.isLoggedIn" @click="$router.push('/login')">登录</el-button>
            <span class="user-info" v-else>
              <el-avatar :size="32">
                {{ (userStore.userInfo?.nickname || userStore.userInfo?.username || 'U').charAt(0).toUpperCase() }}
              </el-avatar>
              {{ userStore.userInfo?.nickname || userStore.userInfo?.username }}
            </span>
          </div>
        </div>
      </el-header>

      <el-main>
        <div class="search-container">
          <!-- 搜索框 -->
          <div class="search-box">
            <el-input
              v-model="keyword"
              placeholder="搜索文章标题、摘要或内容..."
              size="large"
              clearable
              @keyup.enter="handleSearch"
              @clear="handleClear"
              class="search-input"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
              <template #append>
                <el-button type="primary" @click="handleSearch" :loading="loading">
                  搜索
                </el-button>
              </template>
            </el-input>

            <!-- 搜索过滤条件 -->
            <div class="search-filters">
              <el-select
                v-model="selectedCategory"
                placeholder="全部分类"
                clearable
                style="width: 150px"
                @change="handleSearch"
              >
                <el-option
                  v-for="cat in categories"
                  :key="cat.id"
                  :label="cat.name"
                  :value="cat.id"
                />
              </el-select>

              <el-select
                v-model="sortBy"
                style="width: 140px"
                @change="handleSearch"
              >
                <el-option label="最新发布" value="createTime" />
                <el-option label="最多浏览" value="viewCount" />
                <el-option label="最多点赞" value="likeCount" />
              </el-select>
            </div>
          </div>

          <!-- 搜索结果统计 -->
          <div class="search-stats" v-if="hasSearched">
            <span v-if="total > 0">
              找到 <strong>{{ total }}</strong> 篇相关文章
              <span v-if="keyword"> 关键词：<el-tag size="small">{{ keyword }}</el-tag></span>
            </span>
            <span v-else class="no-result-hint">未找到相关文章</span>
          </div>

          <!-- 热门标签（未搜索时显示） -->
          <div class="hot-tags" v-if="!hasSearched && tags.length > 0">
            <div class="section-title">
              <el-icon><CollectionTag /></el-icon>
              热门标签
            </div>
            <div class="tag-cloud">
              <el-tag
                v-for="tag in tags"
                :key="tag.id"
                class="tag-item"
                :type="selectedTag === tag.id ? 'primary' : 'info'"
                :effect="selectedTag === tag.id ? 'dark' : 'plain'"
                @click="searchByTag(tag)"
                style="cursor: pointer; margin: 4px;"
              >
                {{ tag.name }}
              </el-tag>
            </div>
          </div>

          <!-- 搜索结果列表 -->
          <div v-loading="loading" class="result-list">
            <div
              v-for="article in articles"
              :key="article.id"
              class="result-card"
              @click="goToArticle(article.id)"
            >
              <div class="result-cover" v-if="article.coverImage">
                <img :src="article.coverImage" :alt="article.title" />
              </div>
              <div class="result-info">
                <h3 class="result-title" v-html="highlightKeyword(article.title)"></h3>
                <p class="result-summary" v-html="highlightKeyword(article.summary || '暂无摘要')"></p>
                <div class="result-meta">
                  <span class="meta-item">
                    <el-icon><Calendar /></el-icon>
                    {{ formatDate(article.createTime) }}
                  </span>
                  <span class="meta-item">
                    <el-icon><View /></el-icon>
                    {{ article.viewCount || 0 }}
                  </span>
                  <span class="meta-item">
                    <el-icon><Star /></el-icon>
                    {{ article.likeCount || 0 }}
                  </span>
                  <el-tag v-if="article.categoryName" size="small" type="info">
                    {{ article.categoryName }}
                  </el-tag>
                  <el-tag
                    v-for="tag in (article.tags || [])"
                    :key="tag.id"
                    size="small"
                    style="margin-left: 4px;"
                  >
                    {{ tag.name }}
                  </el-tag>
                </div>
              </div>
            </div>

            <el-empty
              v-if="!loading && hasSearched && articles.length === 0"
              description="没有找到相关文章"
            >
              <el-button @click="handleClear">清除搜索条件</el-button>
            </el-empty>
          </div>

          <!-- 分页 -->
          <el-pagination
            v-if="total > pageSize"
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :total="total"
            layout="prev, pager, next"
            @current-change="doSearch"
            class="pagination"
          />
        </div>
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '../store/user'
import { getArticles } from '../api/article'
import { getCategories } from '../api/category'
import { getTags } from '../api/tag'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Search, Calendar, View, Star, CollectionTag } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const keyword = ref('')
const articles = ref([])
const categories = ref([])
const tags = ref([])
const loading = ref(false)
const hasSearched = ref(false)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const selectedCategory = ref(null)
const selectedTag = ref(null)
const sortBy = ref('createTime')

const handleSearch = () => {
  currentPage.value = 1
  hasSearched.value = true
  doSearch()
}

const doSearch = async () => {
  loading.value = true
  try {
    const params = {
      current: currentPage.value,
      size: pageSize.value,
      status: 2,
      sortBy: sortBy.value
    }
    if (keyword.value.trim()) {
      params.keyword = keyword.value.trim()
    }
    if (selectedCategory.value) {
      params.categoryId = selectedCategory.value
    }
    if (selectedTag.value) {
      params.tagId = selectedTag.value
    }

    const res = await getArticles(params)
    articles.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (error) {
    ElMessage.error('搜索失败')
  } finally {
    loading.value = false
  }
}

const handleClear = () => {
  keyword.value = ''
  selectedCategory.value = null
  selectedTag.value = null
  hasSearched.value = false
  articles.value = []
  total.value = 0
}

const searchByTag = (tag) => {
  selectedTag.value = tag.id
  keyword.value = ''
  hasSearched.value = true
  currentPage.value = 1
  doSearch()
}

const goToArticle = (id) => {
  router.push(`/article/${id}`)
}

const highlightKeyword = (text) => {
  if (!keyword.value || !text) return text
  const escaped = keyword.value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  const regex = new RegExp(`(${escaped})`, 'gi')
  return text.replace(regex, '<mark class="highlight">$1</mark>')
}

const formatDate = (date) => {
  if (!date) return ''
  const d = new Date(date)
  const now = new Date()
  const diff = now - d
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  if (days === 0) return '今天'
  if (days === 1) return '昨天'
  if (days < 7) return `${days}天前`
  return d.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' })
}

onMounted(async () => {
  // 从路由参数获取初始关键词
  if (route.query.q) {
    keyword.value = route.query.q
    handleSearch()
  }
  try {
    const [catRes, tagRes] = await Promise.all([getCategories(), getTags()])
    categories.value = catRes.data || []
    tags.value = tagRes.data || []
  } catch (e) {
    console.error('加载分类/标签失败', e)
  }
})
</script>

<style scoped>
.search-page {
  min-height: 100vh;
  background: #f5f7fa;
}

.page-header {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  padding: 0;
  height: 64px;
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-left h1 {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: #1a1a2e;
}

.header-right {
  display: flex;
  align-items: center;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #606266;
}

.search-container {
  max-width: 900px;
  margin: 0 auto;
  padding: 40px 24px;
}

.search-box {
  margin-bottom: 24px;
}

.search-input {
  margin-bottom: 16px;
}

.search-filters {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.search-stats {
  margin-bottom: 20px;
  font-size: 14px;
  color: #606266;
  padding: 12px 16px;
  background: white;
  border-radius: 8px;
  border-left: 4px solid #409eff;
}

.no-result-hint {
  color: #909399;
}

.hot-tags {
  background: white;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
}

.tag-cloud {
  display: flex;
  flex-wrap: wrap;
}

.result-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.result-card {
  display: flex;
  gap: 16px;
  background: white;
  border-radius: 12px;
  padding: 20px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  border: 1px solid #f0f0f0;
}

.result-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  border-color: #409eff;
}

.result-cover {
  width: 120px;
  height: 80px;
  flex-shrink: 0;
  border-radius: 8px;
  overflow: hidden;
}

.result-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.result-info {
  flex: 1;
  min-width: 0;
}

.result-title {
  margin: 0 0 8px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.result-summary {
  margin: 0 0 12px;
  font-size: 13px;
  color: #909399;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.result-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #909399;
}

.pagination {
  margin-top: 32px;
  display: flex;
  justify-content: center;
}

:deep(.highlight) {
  background: #fff3cd;
  color: #856404;
  padding: 0 2px;
  border-radius: 2px;
  font-weight: 600;
}
</style>
