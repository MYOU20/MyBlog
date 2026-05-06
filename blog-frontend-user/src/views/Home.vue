<template>
  <div class="home">
    <el-container>
      <el-header class="home-header">
        <div class="header-content">
          <h1 class="logo" @click="$router.push('/')">个人博客</h1>
          <div class="header-actions">
            <el-button
                circle
                @click="toggleTheme"
                :icon="isDark ? 'Sunny' : 'Moon'"
                title="切换主题"
                style="margin-right: 8px;"
            />
            <el-button
                @click="$router.push('/search')"
                :icon="Search"
                style="margin-right: 8px;"
            >
              搜索
            </el-button>
            <el-button
                v-if="userStore.isLoggedIn"
                type="primary"
                @click="$router.push('/article/new')"
                :icon="Plus"
            >
              写文章
            </el-button>
            <el-button v-if="!userStore.isLoggedIn" @click="$router.push('/login')">登录</el-button>
            <el-dropdown v-else>
              <span class="user-info">
                <el-avatar :size="32" style="margin-right: 8px;">
                  {{ (userStore.userInfo?.nickname || userStore.userInfo?.username || 'U').charAt(0).toUpperCase() }}
                </el-avatar>
                {{ userStore.userInfo?.nickname || userStore.userInfo?.username }}
                <el-icon><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="$router.push('/my/articles')">
                    <el-icon><Document /></el-icon>
                    我的文章
                  </el-dropdown-item>
                  <el-dropdown-item @click="$router.push('/my/favorites')">
                    <el-icon><Star /></el-icon>
                    我的收藏
                  </el-dropdown-item>
                  <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </el-header>

      <el-main class="home-main">
        <div class="home-container">
          <!-- 顶部切换栏 -->
          <div class="content-header">
            <div class="header-tabs">
              <el-button
                  :type="articleMode === 'my' ? 'primary' : ''"
                  :class="{ 'active-tab': articleMode === 'my' }"
                  @click="switchArticleMode('my')"
                  :disabled="!userStore.isLoggedIn"
              >
                <el-icon><User /></el-icon>
                我的文章
              </el-button>
              <el-button
                  :type="articleMode === 'all' ? 'primary' : ''"
                  :class="{ 'active-tab': articleMode === 'all' }"
                  @click="switchArticleMode('all')"
              >
                <el-icon><Document /></el-icon>
                全部文章
              </el-button>
            </div>
            <div class="header-stats" v-if="articles.length > 0">
              <span class="stat-item">共 {{ total }} 篇文章</span>
            </div>
          </div>

          <!-- 主内容区域 -->
          <div class="main-wrapper">
            <!-- 文章网格布局 -->
            <div class="article-grid-container">
              <div class="article-grid">
                <article
                    v-for="article in articles"
                    :key="article.id"
                    class="article-card-grid aurora-card-grid"
                    @click="goToArticle(article.id)"
                >
                  <div class="article-cover-grid" v-if="article.coverImage">
                    <img :src="article.coverImage" :alt="article.title" />
                    <div class="cover-overlay-grid"></div>
                    <div class="cover-badges">
                      <el-tag v-if="article.isTop" type="danger" size="small" effect="dark" class="top-badge-grid">
                        <el-icon><Top /></el-icon>
                        置顶
                      </el-tag>
                      <el-tag v-if="article.categoryName" size="small" class="category-badge-grid">
                        {{ article.categoryName }}
                      </el-tag>
                    </div>
                  </div>
                  <div class="article-cover-placeholder" v-else>
                    <div class="placeholder-gradient"></div>
                    <div class="cover-badges">
                      <el-tag v-if="article.isTop" type="danger" size="small" effect="dark" class="top-badge-grid">
                        <el-icon><Top /></el-icon>
                        置顶
                      </el-tag>
                      <el-tag v-if="article.categoryName" size="small" class="category-badge-grid">
                        {{ article.categoryName }}
                      </el-tag>
                    </div>
                  </div>
                  <div class="article-body-grid">
                    <h3 class="article-title-grid">
                      <span class="title-text-grid">{{ article.title }}</span>
                    </h3>
                    <div class="article-summary-grid">
                      <p>{{ article.summary || '暂无摘要' }}</p>
                    </div>
                    <div class="article-footer-grid">
                      <div class="article-meta-grid">
                        <span class="meta-item-grid">
                          <el-icon class="meta-icon-grid"><Calendar /></el-icon>
                          <span class="meta-text-grid">{{ formatDate(article.createTime) }}</span>
                        </span>
                        <span class="meta-item-grid">
                          <el-icon class="meta-icon-grid"><View /></el-icon>
                          <span class="meta-text-grid">{{ article.viewCount || 0 }}</span>
                        </span>
                        <span class="meta-item-grid">
                          <el-icon class="meta-icon-grid"><Star /></el-icon>
                          <span class="meta-text-grid">{{ article.likeCount || 0 }}</span>
                        </span>
                      </div>
                    </div>
                  </div>
                </article>
              </div>

              <!-- 分页 -->
              <el-pagination
                  v-if="total > 0"
                  v-model:current-page="currentPage"
                  v-model:page-size="pageSize"
                  :total="total"
                  layout="prev, pager, next, jumper"
                  @current-change="loadArticles"
                  class="pagination-grid"
              />

              <!-- 空状态 -->
              <div v-if="articles.length === 0" class="empty-state">
                <el-empty description="暂无文章">
                  <el-button
                      v-if="userStore.isLoggedIn && articleMode === 'my'"
                      type="primary"
                      @click="$router.push('/article/new')"
                  >
                    写第一篇文章
                  </el-button>
                </el-empty>
              </div>
            </div>

            <!-- 侧边栏 -->
            <div class="sidebar-container">
              <el-card class="sidebar-card" shadow="hover">
                <template #header>
                  <div class="card-header" style="display: flex; justify-content: space-between; align-items: center;">
                    <div style="display: flex; align-items: center; gap: 6px;">
                      <el-icon><Folder /></el-icon>
                      <span>分类</span>
                    </div>
                    <el-button
                        v-if="selectedCategoryId"
                        size="small"
                        text
                        @click="filterByCategory(selectedCategoryId)"
                        style="padding: 0; font-size: 12px;"
                    >
                      清除
                    </el-button>
                  </div>
                </template>
                <div class="category-list">
                  <div
                      v-for="category in categories"
                      :key="category.id"
                      class="category-item"
                      :class="{ 'active': selectedCategoryId === category.id }"
                      @click="filterByCategory(category.id)"
                  >
                    <span>{{ category.name }}</span>
                    <span class="category-count">{{ category.articleCount || 0 }}</span>
                  </div>
                </div>
              </el-card>

              <el-card class="sidebar-card" shadow="hover">
                <template #header>
                  <div class="card-header" style="display: flex; justify-content: space-between; align-items: center;">
                    <div style="display: flex; align-items: center; gap: 6px;">
                      <el-icon><CollectionTag /></el-icon>
                      <span>标签</span>
                    </div>
                    <el-button
                        v-if="selectedTagId"
                        size="small"
                        text
                        @click="clearTagFilter"
                        style="padding: 0; font-size: 12px;"
                    >
                      清除
                    </el-button>
                  </div>
                </template>
                <div class="tag-list">
                  <el-tag
                      v-for="tag in tags"
                      :key="tag.id"
                      class="tag-item"
                      :type="selectedTagId === tag.id ? 'primary' : 'info'"
                      :effect="selectedTagId === tag.id ? 'dark' : 'plain'"
                      @click="filterByTag(tag.id)"
                  >
                    {{ tag.name }}
                  </el-tag>
                </div>
              </el-card>
            </div>
          </div>
        </div>
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { ref, onMounted, onActivated } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { getCategories } from '../api/category'
import { getTags } from '../api/tag'
import { ElMessage } from 'element-plus'
import { Plus, ArrowDown, Document, Star, Calendar, View, ChatLineRound, Sunny, Moon, Top, ArrowRight, User, Folder, CollectionTag, Search } from '@element-plus/icons-vue'
import { toggleTheme as toggleThemeUtil, getTheme } from '../utils/theme'
import { getArticles, getMyArticles } from '../api/article'

const router = useRouter()
const userStore = useUserStore()

const articles = ref([])
const categories = ref([])
const tags = ref([])
const currentPage = ref(1)
const pageSize = ref(12)
const total = ref(0)
const isDark = ref(getTheme() === 'dark')
const articleMode = ref('my') // 'my' 或 'all'
const selectedCategoryId = ref(null)
const selectedTagId = ref(null)

const toggleTheme = () => {
  const newTheme = toggleThemeUtil()
  isDark.value = newTheme === 'dark'
}

const loadArticles = async () => {
  try {
    const params = {
      current: currentPage.value,
      size: pageSize.value,
      status: 2
    }
    if (selectedTagId.value) {
      params.tagId = selectedTagId.value
    }
    if (selectedCategoryId.value) {
      params.categoryId = selectedCategoryId.value
    }

    let res
    if (articleMode.value === 'my' && userStore.isLoggedIn) {
      res = await getMyArticles(params)
    } else {
      res = await getArticles(params)
    }

    articles.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (error) {
    ElMessage.error('加载文章失败')
  }
}

const switchArticleMode = (mode) => {
  articleMode.value = mode
  currentPage.value = 1
  selectedTagId.value = null
  selectedCategoryId.value = null
  loadArticles()
}

const loadCategories = async () => {
  try {
    const res = await getCategories()
    categories.value = res.data
  } catch (error) {
    console.error('加载分类失败', error)
  }
}

const loadTags = async () => {
  try {
    const res = await getTags()
    tags.value = res.data
  } catch (error) {
    console.error('加载标签失败', error)
  }
}

const goToArticle = (id) => {
  router.push(`/article/${id}`)
}

const formatDate = (date) => {
  if (!date) return ''
  const d = new Date(date)
  const now = new Date()
  const diff = now - d
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))

  if (days === 0) {
    return '今天'
  } else if (days === 1) {
    return '昨天'
  } else if (days < 7) {
    return `${days}天前`
  } else {
    return d.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' })
  }
}

const filterByCategory = (categoryId) => {
  if (selectedCategoryId.value === categoryId) {
    // 再次点击同一分类，取消筛选
    selectedCategoryId.value = null
  } else {
    selectedCategoryId.value = categoryId
    selectedTagId.value = null
  }
  currentPage.value = 1
  loadArticles()
}

const filterByTag = (tagId) => {
  // 如果点击的是已选中的标签，则取消筛选
  if (selectedTagId.value === tagId) {
    clearTagFilter()
  } else {
    selectedTagId.value = tagId
    currentPage.value = 1
    loadArticles()
  }
}

const clearTagFilter = () => {
  selectedTagId.value = null
  currentPage.value = 1
  loadArticles()
}

const handleLogout = () => {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/')
}

onMounted(() => {
  // 如果未登录，默认显示全部文章
  if (!userStore.isLoggedIn) {
    articleMode.value = 'all'
  }
  loadArticles()
  loadCategories()
  loadTags()
  if (userStore.isLoggedIn && !userStore.userInfo) {
    userStore.fetchUserInfo()
  }
})

// 当页面被激活时（从其他页面返回时）刷新列表
onActivated(() => {
  loadArticles()
})
</script>

<style scoped>
.home {
  min-height: 100vh;
  background: linear-gradient(180deg, #f8f9fa 0%, #ffffff 50%, #f8f9fa 100%);
  background-size: 100% 200%;
  animation: gradientShift 15s ease infinite;
}

@keyframes gradientShift {
  0%, 100% {
    background-position: 0% 0%;
  }
  50% {
    background-position: 0% 100%;
  }
}

.home-header {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  box-shadow: 0 2px 20px rgba(0, 0, 0, 0.08);
  padding: 0;
  height: 70px;
  border-bottom: 1px solid rgba(225, 232, 237, 0.8);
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

.logo {
  margin: 0;
  font-size: 26px;
  font-weight: 800;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 50%, #f093fb 100%);
  background-size: 200% 200%;
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  animation: gradientText 3s ease infinite;
  letter-spacing: -0.5px;
}

@keyframes gradientText {
  0%, 100% {
    background-position: 0% 50%;
  }
  50% {
    background-position: 100% 50%;
  }
}

.logo:hover {
  transform: scale(1.08);
  filter: drop-shadow(0 4px 12px rgba(102, 126, 234, 0.3));
}

.user-info {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 12px;
  border-radius: 20px;
  transition: background 0.2s;
}

.user-info:hover {
  background: #f6f8fa;
}

.home-main {
  padding: 0;
  min-height: calc(100vh - 70px);
  position: relative;
}

.home-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 40px 24px;
  position: relative;
}

.home-container::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 300px;
  background: linear-gradient(180deg, rgba(102, 126, 234, 0.03) 0%, transparent 100%);
  pointer-events: none;
  z-index: 0;
}

/* 顶部切换栏 */
.content-header {
  position: relative;
  z-index: 1;
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 32px;
  padding: 0 4px;
}

.header-tabs {
  display: flex;
  gap: 12px;
}

.header-tabs .el-button {
  border-radius: 20px;
  padding: 10px 24px;
  font-weight: 500;
  transition: all 0.3s;
  border: 2px solid transparent;
}

.header-tabs .el-button.active-tab {
  background: var(--aurora-gradient);
  border-color: transparent;
  color: white;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
}

.header-tabs .el-button:not(.active-tab):hover {
  border-color: var(--aurora-primary);
  color: var(--aurora-primary);
}

.header-stats {
  color: var(--aurora-text-secondary);
  font-size: 14px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 主内容包装器 */
.main-wrapper {
  position: relative;
  z-index: 1;
  display: flex;
  gap: 32px;
  align-items: flex-start;
}

/* 文章网格布局 */
.article-grid-container {
  flex: 1;
  min-width: 0;
}

.article-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 24px;
}

/* 网格卡片样式 */
.aurora-card-grid {
  background: var(--aurora-bg-primary);
  border-radius: 20px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: var(--aurora-shadow-sm);
  border: 1px solid var(--aurora-border-light);
  position: relative;
  display: flex;
  flex-direction: column;
  height: 100%;
}

.aurora-card-grid::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 4px;
  background: var(--aurora-gradient);
  transform: scaleX(0);
  transform-origin: left;
  transition: transform 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  z-index: 1;
}

.aurora-card-grid:hover {
  transform: translateY(-8px);
  box-shadow: var(--aurora-shadow-hover);
  border-color: var(--aurora-primary);
}

.aurora-card-grid:hover::before {
  transform: scaleX(1);
}

/* 封面图 */
.article-cover-grid {
  width: 100%;
  height: 200px;
  overflow: hidden;
  position: relative;
  background: var(--aurora-gradient);
}

.article-cover-grid img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.6s cubic-bezier(0.4, 0, 0.2, 1);
}

.aurora-card-grid:hover .article-cover-grid img {
  transform: scale(1.1);
}

.cover-overlay-grid {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(to bottom, rgba(0, 0, 0, 0) 0%, rgba(0, 0, 0, 0.3) 100%);
  opacity: 0;
  transition: opacity 0.4s;
}

.aurora-card-grid:hover .cover-overlay-grid {
  opacity: 1;
}

/* 封面占位符 */
.article-cover-placeholder {
  width: 100%;
  height: 200px;
  position: relative;
  overflow: hidden;
}

.placeholder-gradient {
  width: 100%;
  height: 100%;
  background: var(--aurora-gradient);
  opacity: 0.8;
}

/* 封面徽章 */
.cover-badges {
  position: absolute;
  top: 12px;
  left: 12px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  z-index: 2;
}

.top-badge-grid {
  background: linear-gradient(135deg, #ff6b6b 0%, #ee5a6f 100%);
  border: none;
  color: white;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 16px;
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
}

.category-badge-grid {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  border: none;
  color: var(--aurora-primary);
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 16px;
  font-size: 11px;
}

/* 文章内容 */
.article-body-grid {
  padding: 20px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.article-title-grid {
  margin: 0 0 12px 0;
  font-size: 18px;
  font-weight: 700;
  color: var(--aurora-text-primary);
  line-height: 1.4;
  transition: color 0.3s;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.title-text-grid {
  background: linear-gradient(135deg, var(--aurora-text-primary) 0%, var(--aurora-text-primary) 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  transition: all 0.3s;
}

.aurora-card-grid:hover .title-text-grid {
  background: var(--aurora-gradient);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.article-summary-grid {
  flex: 1;
  margin-bottom: 16px;
}

.article-summary-grid p {
  color: var(--aurora-text-secondary);
  font-size: 14px;
  line-height: 1.7;
  margin: 0;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.article-footer-grid {
  padding-top: 16px;
  border-top: 1px solid var(--aurora-border-light);
}

.article-meta-grid {
  display: flex;
  gap: 16px;
  align-items: center;
  flex-wrap: wrap;
}

.meta-item-grid {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--aurora-text-tertiary);
  font-size: 12px;
  transition: all 0.3s;
}

.meta-icon-grid {
  font-size: 14px;
  color: var(--aurora-primary);
  opacity: 0.7;
}

.meta-text-grid {
  font-weight: 500;
}

.aurora-card-grid:hover .meta-item-grid {
  color: var(--aurora-text-secondary);
}

.aurora-card-grid:hover .meta-icon-grid {
  opacity: 1;
  transform: scale(1.1);
}

/* 分页 */
.pagination-grid {
  margin-top: 48px;
  display: flex;
  justify-content: center;
  padding: 20px 0;
}

.pagination-grid :deep(.el-pager li) {
  border-radius: 8px;
  margin: 0 4px;
  transition: all 0.3s;
}

.pagination-grid :deep(.el-pager li:hover) {
  background: var(--aurora-gradient);
  color: white;
}

.pagination-grid :deep(.el-pager li.is-active) {
  background: var(--aurora-gradient);
  color: white;
  font-weight: 600;
}

/* 空状态 */
.empty-state {
  margin-top: 100px;
  text-align: center;
}

/* 侧边栏 */
.sidebar-container {
  width: 280px;
  flex-shrink: 0;
  position: sticky;
  top: 110px;
  height: fit-content;
  max-height: calc(100vh - 140px);
  overflow-y: auto;
}

.sidebar-container::-webkit-scrollbar {
  width: 6px;
}

.sidebar-container::-webkit-scrollbar-track {
  background: transparent;
}

.sidebar-container::-webkit-scrollbar-thumb {
  background: rgba(102, 126, 234, 0.3);
  border-radius: 3px;
}

.sidebar-container::-webkit-scrollbar-thumb:hover {
  background: rgba(102, 126, 234, 0.5);
}

.pagination {
  margin-top: 40px;
  display: flex;
  justify-content: center;
  padding: 20px 0;
}

.pagination :deep(.el-pager li) {
  border-radius: 8px;
  margin: 0 4px;
  transition: all 0.3s;
}

.pagination :deep(.el-pager li:hover) {
  background: var(--aurora-gradient);
  color: white;
}

.pagination :deep(.el-pager li.is-active) {
  background: var(--aurora-gradient);
  color: white;
  font-weight: 600;
}

.sidebar-card {
  margin-bottom: 24px;
  border-radius: 16px;
  border: 1px solid var(--aurora-border-light);
  box-shadow: var(--aurora-shadow-sm);
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  overflow: hidden;
}

.sidebar-card:hover {
  box-shadow: var(--aurora-shadow-md);
  transform: translateY(-4px);
  border-color: var(--aurora-primary);
}

.card-header {
  font-weight: 600;
  color: #24292e;
  display: flex;
  align-items: center;
  gap: 8px;
}

.category-list {
  display: flex;
  flex-direction: column;
}

.category-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  cursor: pointer;
  border-radius: 12px;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  margin-bottom: 6px;
  position: relative;
  overflow: hidden;
}

.category-item::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  width: 4px;
  height: 100%;
  background: var(--aurora-gradient);
  transform: scaleY(0);
  transform-origin: top;
  transition: transform 0.3s;
}

.category-item:last-child {
  border-bottom: none;
}

.category-item:hover {
  background: linear-gradient(90deg, rgba(102, 126, 234, 0.08) 0%, rgba(118, 75, 162, 0.05) 100%);
  transform: translateX(6px);
  color: var(--aurora-primary);
  font-weight: 600;
}

.category-item:hover::before {
  transform: scaleY(1);
}

.category-item.active {
  background: linear-gradient(90deg, rgba(102, 126, 234, 0.12) 0%, rgba(118, 75, 162, 0.08) 100%);
  transform: translateX(6px);
  color: var(--aurora-primary);
  font-weight: 600;
}

.category-item.active::before {
  transform: scaleY(1);
}

.category-count {
  color: var(--aurora-text-tertiary);
  font-size: 12px;
  background: var(--aurora-gradient);
  color: white;
  padding: 4px 10px;
  border-radius: 12px;
  font-weight: 600;
  min-width: 32px;
  text-align: center;
  transition: all 0.3s;
}

.category-item:hover .category-count {
  transform: scale(1.1);
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.3);
}

.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tag-item {
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  border-radius: 16px;
  padding: 6px 14px;
  font-weight: 500;
  margin: 4px;
}

.tag-item:hover {
  transform: translateY(-3px) scale(1.05);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.25);
}

/* 空状态优化 */
.article-list:empty::before {
  content: '暂无文章';
  display: block;
  text-align: center;
  padding: 80px 20px;
  color: var(--aurora-text-tertiary);
  font-size: 16px;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .main-wrapper {
    flex-direction: column;
  }

  .sidebar-container {
    width: 100%;
    position: static;
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
    gap: 24px;
    margin-top: 40px;
    max-height: none;
  }
}

@media (max-width: 768px) {
  .home-container {
    padding: 24px 16px;
  }

  .content-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
    margin-bottom: 24px;
  }

  .article-grid {
    grid-template-columns: 1fr;
    gap: 20px;
  }

  .article-cover-grid,
  .article-cover-placeholder {
    height: 180px;
  }

  .article-body-grid {
    padding: 16px;
  }

  .article-title-grid {
    font-size: 16px;
  }

  .sidebar-container {
    grid-template-columns: 1fr;
  }
}
</style>


