<template>
  <div class="yq-home">
    <!-- 顶部导航栏 -->
    <header class="yq-header">
      <div class="yq-header__inner">
        <div class="yq-header__left">
          <h1 class="yq-logo" @click="$router.push('/')">
            <span class="yq-logo__mark">墨</span>
            <span class="yq-logo__text">个人博客</span>
          </h1>
        </div>

        <div class="yq-header__center">
          <div class="yq-search" @click="$router.push('/search')">
            <el-icon class="yq-search__icon"><Search /></el-icon>
            <span class="yq-search__placeholder">搜索文章…</span>
            <span class="yq-search__shortcut">/</span>
          </div>
        </div>

        <div class="yq-header__right">
          <el-button
            class="yq-icon-btn"
            link
            @click="toggleTheme"
            :title="isDark ? '切换为亮色' : '切换为暗色'"
          >
            <el-icon><component :is="isDark ? Sunny : Moon" /></el-icon>
          </el-button>

          <el-button
            v-if="userStore.isLoggedIn"
            type="primary"
            class="yq-write-btn"
            @click="$router.push('/article/new')"
          >
            <el-icon><EditPen /></el-icon>
            <span>写文章</span>
          </el-button>

          <el-button v-if="!userStore.isLoggedIn" link @click="$router.push('/login')">
            登录
          </el-button>

          <el-dropdown v-else trigger="click">
            <span class="yq-user">
              <el-avatar :size="28" class="yq-user__avatar">
                {{ (userStore.userInfo?.nickname || userStore.userInfo?.username || 'U').charAt(0).toUpperCase() }}
              </el-avatar>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>
                  <div class="yq-user-info">
                    <div class="yq-user-info__name">
                      {{ userStore.userInfo?.nickname || userStore.userInfo?.username }}
                    </div>
                    <div class="yq-user-info__sub">个人空间</div>
                  </div>
                </el-dropdown-item>
                <el-dropdown-item divided @click="$router.push('/my/articles')">
                  <el-icon><Document /></el-icon>
                  我的文章
                </el-dropdown-item>
                <el-dropdown-item @click="$router.push('/my/favorites')">
                  <el-icon><Star /></el-icon>
                  我的收藏
                </el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <!-- 三栏主体 -->
    <main class="yq-main">
      <!-- 左侧目录树 -->
      <aside class="yq-sidebar">
        <div class="yq-sidebar__section">
          <div class="yq-sidebar__title">
            <span>知识库</span>
          </div>
          <nav class="yq-nav">
            <a
              class="yq-nav__item"
              :class="{ 'is-active': articleMode === 'all' && !selectedCategoryId && !selectedTagId }"
              @click="switchArticleMode('all')"
            >
              <el-icon class="yq-nav__icon"><Reading /></el-icon>
              <span class="yq-nav__label">全部文章</span>
              <span class="yq-nav__count">{{ articleMode === 'all' ? total : '' }}</span>
            </a>
            <a
              v-if="userStore.isLoggedIn"
              class="yq-nav__item"
              :class="{ 'is-active': articleMode === 'my' }"
              @click="switchArticleMode('my')"
            >
              <el-icon class="yq-nav__icon"><User /></el-icon>
              <span class="yq-nav__label">我的文章</span>
              <span class="yq-nav__count">{{ articleMode === 'my' ? total : '' }}</span>
            </a>
            <a
              v-if="userStore.isLoggedIn"
              class="yq-nav__item"
              @click="$router.push('/my/favorites')"
            >
              <el-icon class="yq-nav__icon"><Star /></el-icon>
              <span class="yq-nav__label">我的收藏</span>
            </a>
          </nav>
        </div>

        <div class="yq-sidebar__section">
          <div class="yq-sidebar__title">
            <span>分类</span>
            <button
              v-if="selectedCategoryId"
              class="yq-sidebar__action"
              @click="filterByCategory(selectedCategoryId)"
            >
              清除
            </button>
          </div>
          <nav class="yq-nav">
            <a
              v-for="category in categories"
              :key="category.id"
              class="yq-nav__item"
              :class="{ 'is-active': selectedCategoryId === category.id }"
              @click="filterByCategory(category.id)"
            >
              <el-icon class="yq-nav__icon"><Folder /></el-icon>
              <span class="yq-nav__label">{{ category.name }}</span>
              <span class="yq-nav__count">{{ category.articleCount || 0 }}</span>
            </a>
            <div v-if="!categories.length" class="yq-nav__empty">暂无分类</div>
          </nav>
        </div>

        <div class="yq-sidebar__section">
          <div class="yq-sidebar__title">
            <span>标签</span>
            <button
              v-if="selectedTagId"
              class="yq-sidebar__action"
              @click="clearTagFilter"
            >
              清除
            </button>
          </div>
          <div class="yq-tags">
            <span
              v-for="tag in tags"
              :key="tag.id"
              class="yq-tag"
              :class="{ 'is-active': selectedTagId === tag.id }"
              @click="filterByTag(tag.id)"
            >
              {{ tag.name }}
            </span>
            <div v-if="!tags.length" class="yq-nav__empty">暂无标签</div>
          </div>
        </div>
      </aside>

      <!-- 中间文章流 -->
      <section class="yq-content">
        <div class="yq-content__header">
          <h2 class="yq-content__title">
            {{ contentTitle }}
          </h2>
          <div class="yq-content__meta">
            共 <strong>{{ total }}</strong> 篇文章
          </div>
        </div>

        <div class="yq-article-list">
          <article
            v-for="article in articles"
            :key="article.id"
            class="yq-article-item"
            @click="goToArticle(article.id)"
          >
            <div class="yq-article-item__main">
              <div class="yq-article-item__head">
                <h3 class="yq-article-item__title">
                  <el-icon v-if="article.isTop" class="yq-pin"><Top /></el-icon>
                  {{ article.title }}
                </h3>
              </div>
              <p class="yq-article-item__summary">
                {{ article.summary || '暂无摘要' }}
              </p>
              <div class="yq-article-item__foot">
                <span class="yq-meta" v-if="article.categoryName">
                  <el-icon><Folder /></el-icon>
                  {{ article.categoryName }}
                </span>
                <span class="yq-meta">
                  <el-icon><Calendar /></el-icon>
                  {{ formatDate(article.createTime) }}
                </span>
                <span class="yq-meta">
                  <el-icon><View /></el-icon>
                  {{ article.viewCount || 0 }} 阅读
                </span>
                <span class="yq-meta">
                  <el-icon><Star /></el-icon>
                  {{ article.likeCount || 0 }} 喜欢
                </span>
              </div>
            </div>
            <div class="yq-article-item__cover" v-if="article.coverImage">
              <img :src="article.coverImage" :alt="article.title" />
            </div>
          </article>

          <!-- 空状态 -->
          <div v-if="articles.length === 0" class="yq-empty">
            <el-icon class="yq-empty__icon"><DocumentRemove /></el-icon>
            <p class="yq-empty__text">还没有文章</p>
            <el-button
              v-if="userStore.isLoggedIn && articleMode === 'my'"
              type="primary"
              @click="$router.push('/article/new')"
            >
              写第一篇文章
            </el-button>
          </div>
        </div>

        <!-- 分页 -->
        <div v-if="total > pageSize" class="yq-pagination">
          <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :total="total"
            layout="prev, pager, next, jumper"
            @current-change="loadArticles"
            background
          />
        </div>
      </section>

      <!-- 右侧信息区 -->
      <aside class="yq-aside">
        <div class="yq-aside__card">
          <div class="yq-aside__title">关于</div>
          <div class="yq-aside__about">
            <div class="yq-aside__about-line">
              <span class="yq-aside__label">文章</span>
              <span class="yq-aside__value">{{ total }}</span>
            </div>
            <div class="yq-aside__about-line">
              <span class="yq-aside__label">分类</span>
              <span class="yq-aside__value">{{ categories.length }}</span>
            </div>
            <div class="yq-aside__about-line">
              <span class="yq-aside__label">标签</span>
              <span class="yq-aside__value">{{ tags.length }}</span>
            </div>
          </div>
        </div>

        <div class="yq-aside__card" v-if="hotTags.length">
          <div class="yq-aside__title">热门标签</div>
          <div class="yq-tags">
            <span
              v-for="tag in hotTags"
              :key="tag.id"
              class="yq-tag"
              :class="{ 'is-active': selectedTagId === tag.id }"
              @click="filterByTag(tag.id)"
            >
              {{ tag.name }}
            </span>
          </div>
        </div>
      </aside>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted, onActivated, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { getCategories } from '../api/category'
import { getTags } from '../api/tag'
import { ElMessage } from 'element-plus'
import {
  Document, Star, Calendar, View, Sunny, Moon, Top, User, Folder,
  Search, EditPen, Reading, SwitchButton, DocumentRemove
} from '@element-plus/icons-vue'
import { toggleTheme as toggleThemeUtil, getTheme } from '../utils/theme'
import { getArticles, getMyArticles } from '../api/article'

const router = useRouter()
const userStore = useUserStore()

const articles = ref([])
const categories = ref([])
const tags = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const isDark = ref(getTheme() === 'dark')
const articleMode = ref('all')
const selectedCategoryId = ref(null)
const selectedTagId = ref(null)

const hotTags = computed(() => tags.value.slice(0, 12))

const contentTitle = computed(() => {
  if (selectedCategoryId.value) {
    const c = categories.value.find(x => x.id === selectedCategoryId.value)
    return c ? c.name : '分类'
  }
  if (selectedTagId.value) {
    const t = tags.value.find(x => x.id === selectedTagId.value)
    return t ? `# ${t.name}` : '标签'
  }
  if (articleMode.value === 'my') return '我的文章'
  return '全部文章'
})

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
    if (selectedTagId.value) params.tagId = selectedTagId.value
    if (selectedCategoryId.value) params.categoryId = selectedCategoryId.value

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

const goToArticle = (id) => router.push(`/article/${id}`)

const formatDate = (date) => {
  if (!date) return ''
  const d = new Date(date)
  const now = new Date()
  const diff = now - d
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  if (days === 0) return '今天'
  if (days === 1) return '昨天'
  if (days < 7) return `${days} 天前`
  return d.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' })
}

const filterByCategory = (categoryId) => {
  if (selectedCategoryId.value === categoryId) {
    selectedCategoryId.value = null
  } else {
    selectedCategoryId.value = categoryId
    selectedTagId.value = null
  }
  currentPage.value = 1
  loadArticles()
}

const filterByTag = (tagId) => {
  if (selectedTagId.value === tagId) {
    clearTagFilter()
  } else {
    selectedTagId.value = tagId
    selectedCategoryId.value = null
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
  if (!userStore.isLoggedIn) articleMode.value = 'all'
  loadArticles()
  loadCategories()
  loadTags()
  if (userStore.isLoggedIn && !userStore.userInfo) {
    userStore.fetchUserInfo()
  }
})

onActivated(() => loadArticles())
</script>

<style scoped>
/* ============ 整体框架 ============ */
.yq-home {
  min-height: 100vh;
  background: var(--yq-bg-canvas);
}

/* ============ 顶部导航 ============ */
.yq-header {
  position: sticky;
  top: 0;
  z-index: 100;
  height: var(--yq-header-height);
  background: var(--yq-bg-page);
  border-bottom: 1px solid var(--yq-border-light);
  backdrop-filter: saturate(1.1);
}
.yq-header__inner {
  display: grid;
  grid-template-columns: 1fr minmax(280px, 480px) 1fr;
  align-items: center;
  height: 100%;
  max-width: var(--yq-page-max);
  margin: 0 auto;
  padding: 0 var(--yq-space-6);
  gap: var(--yq-space-4);
}
.yq-header__left { display: flex; align-items: center; }
.yq-header__center { display: flex; justify-content: center; }
.yq-header__right { display: flex; justify-content: flex-end; align-items: center; gap: var(--yq-space-2); }

/* Logo */
.yq-logo {
  display: flex;
  align-items: center;
  gap: var(--yq-space-2);
  cursor: pointer;
  font-size: var(--yq-fs-lg);
  font-weight: var(--yq-fw-semibold);
  color: var(--yq-text-title);
  letter-spacing: -0.01em;
  user-select: none;
}
.yq-logo__mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: var(--yq-radius-md);
  background: var(--yq-brand);
  color: #fff;
  font-size: var(--yq-fs-md);
  font-weight: var(--yq-fw-bold);
  font-family: var(--yq-font-serif);
}
.yq-logo:hover .yq-logo__mark { background: var(--yq-brand-hover); }

/* 搜索框 */
.yq-search {
  display: flex;
  align-items: center;
  gap: var(--yq-space-2);
  width: 100%;
  height: 32px;
  padding: 0 var(--yq-space-3);
  background: var(--yq-bg-canvas);
  border: 1px solid var(--yq-border-light);
  border-radius: var(--yq-radius-md);
  cursor: pointer;
  transition: all var(--yq-transition-fast);
}
.yq-search:hover {
  background: var(--yq-bg-page);
  border-color: var(--yq-brand-border);
}
.yq-search__icon { color: var(--yq-text-tertiary); font-size: 16px; }
.yq-search__placeholder { flex: 1; color: var(--yq-text-tertiary); font-size: var(--yq-fs-base); }
.yq-search__shortcut {
  padding: 1px 6px;
  background: var(--yq-bg-page);
  border: 1px solid var(--yq-border);
  border-radius: var(--yq-radius-sm);
  font-family: var(--yq-font-mono);
  font-size: var(--yq-fs-xs);
  color: var(--yq-text-tertiary);
}

/* 写文章按钮 */
.yq-write-btn {
  height: 32px;
  padding: 0 var(--yq-space-4);
  border-radius: var(--yq-radius-md);
  font-weight: var(--yq-fw-medium);
}
.yq-write-btn .el-icon { margin-right: 4px; }

/* 图标按钮 */
.yq-icon-btn {
  width: 32px;
  height: 32px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--yq-radius-md);
  color: var(--yq-text-secondary);
}
.yq-icon-btn:hover {
  background: var(--yq-bg-hover);
  color: var(--yq-text-primary);
}

/* 用户头像 */
.yq-user {
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  padding: 2px;
  border-radius: 50%;
  transition: box-shadow var(--yq-transition-fast);
}
.yq-user:hover { box-shadow: 0 0 0 2px var(--yq-brand-bg); }
.yq-user__avatar {
  background: var(--yq-brand);
  color: #fff;
  font-weight: var(--yq-fw-semibold);
  font-size: var(--yq-fs-sm);
}
.yq-user-info {
  padding: 4px 0;
}
.yq-user-info__name {
  font-weight: var(--yq-fw-semibold);
  color: var(--yq-text-primary);
  font-size: var(--yq-fs-base);
}
.yq-user-info__sub {
  color: var(--yq-text-tertiary);
  font-size: var(--yq-fs-xs);
  margin-top: 2px;
}

/* ============ 三栏主体 ============ */
.yq-main {
  display: grid;
  grid-template-columns: var(--yq-sidebar-width) 1fr 260px;
  gap: var(--yq-space-8);
  max-width: var(--yq-page-max);
  margin: 0 auto;
  padding: var(--yq-space-8) var(--yq-space-6);
  align-items: start;
}

/* ============ 左侧目录 ============ */
.yq-sidebar {
  position: sticky;
  top: calc(var(--yq-header-height) + var(--yq-space-6));
  display: flex;
  flex-direction: column;
  gap: var(--yq-space-6);
}
.yq-sidebar__section { display: flex; flex-direction: column; gap: var(--yq-space-2); }
.yq-sidebar__title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 var(--yq-space-3);
  font-size: var(--yq-fs-xs);
  font-weight: var(--yq-fw-semibold);
  color: var(--yq-text-tertiary);
  text-transform: uppercase;
  letter-spacing: 0.06em;
}
.yq-sidebar__action {
  background: none;
  border: 0;
  padding: 0;
  font-size: var(--yq-fs-xs);
  color: var(--yq-text-link);
  cursor: pointer;
  text-transform: none;
  letter-spacing: 0;
}
.yq-sidebar__action:hover { text-decoration: underline; }

.yq-nav { display: flex; flex-direction: column; gap: 2px; }
.yq-nav__item {
  display: flex;
  align-items: center;
  gap: var(--yq-space-2);
  padding: 6px var(--yq-space-3);
  border-radius: var(--yq-radius-md);
  color: var(--yq-text-secondary);
  font-size: var(--yq-fs-base);
  cursor: pointer;
  transition: background var(--yq-transition-fast), color var(--yq-transition-fast);
  user-select: none;
}
.yq-nav__item:hover {
  background: var(--yq-bg-hover);
  color: var(--yq-text-primary);
}
.yq-nav__item.is-active {
  background: var(--yq-brand-bg);
  color: var(--yq-brand);
  font-weight: var(--yq-fw-medium);
}
.yq-nav__item.is-active .yq-nav__icon { color: var(--yq-brand); }
.yq-nav__icon { font-size: 16px; color: var(--yq-text-tertiary); flex-shrink: 0; }
.yq-nav__label { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.yq-nav__count {
  font-size: var(--yq-fs-xs);
  color: var(--yq-text-tertiary);
  font-variant-numeric: tabular-nums;
}
.yq-nav__empty {
  padding: var(--yq-space-3);
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-tertiary);
}

/* 标签云 */
.yq-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  padding: 0 var(--yq-space-3);
}
.yq-tag {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 10px;
  background: var(--yq-bg-hover);
  color: var(--yq-text-secondary);
  border-radius: var(--yq-radius-sm);
  font-size: var(--yq-fs-xs);
  cursor: pointer;
  transition: all var(--yq-transition-fast);
  user-select: none;
}
.yq-tag:hover {
  background: var(--yq-brand-bg);
  color: var(--yq-brand);
}
.yq-tag.is-active {
  background: var(--yq-brand);
  color: #fff;
}

/* ============ 中间内容 ============ */
.yq-content {
  min-width: 0;
  background: var(--yq-bg-surface);
  border: 1px solid var(--yq-border-light);
  border-radius: var(--yq-radius-lg);
  padding: var(--yq-space-8);
}
.yq-content__header {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  padding-bottom: var(--yq-space-5);
  border-bottom: 1px solid var(--yq-border-light);
  margin-bottom: var(--yq-space-2);
}
.yq-content__title {
  font-size: var(--yq-fs-2xl);
  font-weight: var(--yq-fw-semibold);
  color: var(--yq-text-title);
  letter-spacing: -0.01em;
}
.yq-content__meta {
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-tertiary);
}
.yq-content__meta strong {
  color: var(--yq-text-primary);
  font-weight: var(--yq-fw-semibold);
  font-variant-numeric: tabular-nums;
}

/* 文章列表（语雀文档列表式） */
.yq-article-list { display: flex; flex-direction: column; }
.yq-article-item {
  display: flex;
  gap: var(--yq-space-5);
  padding: var(--yq-space-5) 0;
  border-bottom: 1px solid var(--yq-border-light);
  cursor: pointer;
  transition: background var(--yq-transition-fast);
}
.yq-article-item:last-child { border-bottom: 0; }
.yq-article-item:hover { background: var(--yq-bg-hover); margin: 0 calc(-1 * var(--yq-space-4)); padding-left: var(--yq-space-4); padding-right: var(--yq-space-4); border-radius: var(--yq-radius-md); }
.yq-article-item:hover .yq-article-item__title { color: var(--yq-brand); }

.yq-article-item__main { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: var(--yq-space-2); }
.yq-article-item__head { display: flex; align-items: center; gap: var(--yq-space-2); }
.yq-article-item__title {
  margin: 0;
  font-size: var(--yq-fs-xl);
  font-weight: var(--yq-fw-semibold);
  color: var(--yq-text-title);
  line-height: var(--yq-lh-tight);
  letter-spacing: -0.005em;
  display: flex;
  align-items: center;
  gap: var(--yq-space-2);
  transition: color var(--yq-transition-fast);
}
.yq-pin {
  color: var(--yq-danger);
  font-size: 14px;
}
.yq-article-item__summary {
  font-size: var(--yq-fs-base);
  line-height: var(--yq-lh-normal);
  color: var(--yq-text-secondary);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.yq-article-item__foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--yq-space-4);
  margin-top: var(--yq-space-1);
}
.yq-meta {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: var(--yq-fs-xs);
  color: var(--yq-text-tertiary);
  font-variant-numeric: tabular-nums;
}
.yq-meta .el-icon { font-size: 12px; }

.yq-article-item__cover {
  width: 168px;
  height: 112px;
  flex-shrink: 0;
  overflow: hidden;
  border-radius: var(--yq-radius-md);
  background: var(--yq-bg-muted);
}
.yq-article-item__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform var(--yq-transition-slow);
}
.yq-article-item:hover .yq-article-item__cover img { transform: scale(1.04); }

/* 空状态 */
.yq-empty {
  padding: var(--yq-space-16) var(--yq-space-6);
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--yq-space-4);
}
.yq-empty__icon {
  font-size: 48px;
  color: var(--yq-text-disabled);
}
.yq-empty__text {
  color: var(--yq-text-tertiary);
  font-size: var(--yq-fs-base);
}

/* 分页 */
.yq-pagination {
  margin-top: var(--yq-space-6);
  display: flex;
  justify-content: center;
}
.yq-pagination :deep(.el-pagination.is-background .el-pager li:not(.is-disabled).is-active) {
  background: var(--yq-brand);
  color: #fff;
}
.yq-pagination :deep(.el-pagination.is-background .el-pager li:not(.is-disabled):hover) {
  color: var(--yq-brand);
}

/* ============ 右侧信息 ============ */
.yq-aside {
  position: sticky;
  top: calc(var(--yq-header-height) + var(--yq-space-6));
  display: flex;
  flex-direction: column;
  gap: var(--yq-space-4);
}
.yq-aside__card {
  background: var(--yq-bg-surface);
  border: 1px solid var(--yq-border-light);
  border-radius: var(--yq-radius-lg);
  padding: var(--yq-space-5);
}
.yq-aside__title {
  font-size: var(--yq-fs-sm);
  font-weight: var(--yq-fw-semibold);
  color: var(--yq-text-title);
  margin-bottom: var(--yq-space-3);
}
.yq-aside__about {
  display: flex;
  flex-direction: column;
  gap: var(--yq-space-2);
}
.yq-aside__about-line {
  display: flex;
  justify-content: space-between;
  font-size: var(--yq-fs-sm);
}
.yq-aside__label { color: var(--yq-text-secondary); }
.yq-aside__value {
  color: var(--yq-text-primary);
  font-weight: var(--yq-fw-semibold);
  font-variant-numeric: tabular-nums;
}
.yq-aside__card .yq-tags { padding: 0; }

/* ============ 响应式 ============ */
@media (max-width: 1080px) {
  .yq-main {
    grid-template-columns: var(--yq-sidebar-width) 1fr;
  }
  .yq-aside { display: none; }
}

@media (max-width: 768px) {
  .yq-header__center { display: none; }
  .yq-header__inner { grid-template-columns: 1fr auto; }
  .yq-main {
    grid-template-columns: 1fr;
    padding: var(--yq-space-4);
    gap: var(--yq-space-4);
  }
  .yq-sidebar {
    position: static;
    flex-direction: row;
    overflow-x: auto;
    gap: var(--yq-space-4);
  }
  .yq-sidebar__section { min-width: 200px; }
  .yq-content { padding: var(--yq-space-5); }
  .yq-article-item { gap: var(--yq-space-3); padding: var(--yq-space-4) 0; }
  .yq-article-item__cover { width: 100px; height: 72px; }
  .yq-article-item__title { font-size: var(--yq-fs-lg); }
}
</style>
