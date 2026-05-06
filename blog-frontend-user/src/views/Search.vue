<template>
  <div class="yq-page">
    <header class="yq-page__header">
      <div class="yq-page__header-inner">
        <div class="yq-page__title-wrap">
          <button class="yq-iconbtn" @click="$router.push('/')" title="返回首页">
            <el-icon><ArrowLeft /></el-icon>
          </button>
          <h1 class="yq-page__title">搜索</h1>
        </div>
        <div class="yq-page__user">
          <button v-if="!userStore.isLoggedIn" class="yq-btn" @click="$router.push('/login')">
            登录
          </button>
          <span v-else class="yq-page__user-name">
            {{ userStore.userInfo?.nickname || userStore.userInfo?.username }}
          </span>
        </div>
      </div>
    </header>

    <main class="yq-page__main">
      <!-- 大搜索框 -->
      <section class="yq-search-hero">
        <div class="yq-search-bar">
          <el-icon class="yq-search-bar__icon"><Search /></el-icon>
          <input
            v-model="keyword"
            type="text"
            class="yq-search-bar__input"
            placeholder="搜索文章标题、摘要或内容"
            @keyup.enter="handleSearch"
          />
          <button
            v-if="keyword"
            class="yq-search-bar__clear"
            @click="handleClear"
            title="清除"
          >
            <el-icon><Close /></el-icon>
          </button>
          <button class="yq-btn yq-btn--primary yq-search-bar__btn" @click="handleSearch">
            搜索
          </button>
        </div>

        <div class="yq-search-filters">
          <el-select
            v-model="selectedCategory"
            placeholder="所有分类"
            clearable
            class="yq-search-filters__item"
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
            class="yq-search-filters__item"
            @change="handleSearch"
          >
            <el-option label="最新发布" value="createTime" />
            <el-option label="最多阅读" value="viewCount" />
            <el-option label="最多喜欢" value="likeCount" />
          </el-select>
        </div>
      </section>

      <!-- 搜索状态提示 -->
      <div v-if="hasSearched" class="yq-search-stats">
        <template v-if="total > 0">
          找到 <strong>{{ total }}</strong> 篇相关文章
          <span v-if="keyword">， 关键词「{{ keyword }}」</span>
        </template>
        <template v-else>未找到相关文章，换个关键词试试</template>
      </div>

      <!-- 热门标签 -->
      <section v-if="!hasSearched && tags.length" class="yq-tags-cloud">
        <div class="yq-tags-cloud__title">
          <el-icon><CollectionTag /></el-icon>
          <span>热门标签</span>
        </div>
        <div class="yq-tags-cloud__list">
          <button
            v-for="tag in tags"
            :key="tag.id"
            class="yq-tag-pill"
            :class="{ 'is-active': selectedTag === tag.id }"
            @click="searchByTag(tag)"
          >
            #{{ tag.name }}
          </button>
        </div>
      </section>

      <!-- 结果列表 -->
      <section class="yq-articles" v-if="hasSearched && (loading || articles.length)" v-loading="loading">
        <article
          v-for="article in articles"
          :key="article.id"
          class="yq-article-row"
          @click="goToArticle(article.id)"
        >
          <div
            v-if="article.coverImage"
            class="yq-article-row__cover"
            :style="{ backgroundImage: `url(${article.coverImage})` }"
          ></div>
          <div class="yq-article-row__main">
            <div class="yq-article-row__meta-top">
              <span v-if="article.categoryName" class="yq-article-row__cat">
                {{ article.categoryName }}
              </span>
            </div>
            <h2 class="yq-article-row__title" v-html="highlightKeyword(article.title)"></h2>
            <p class="yq-article-row__summary" v-html="highlightKeyword(article.summary || '')"></p>
            <div class="yq-article-row__meta-bottom">
              <span>{{ formatDate(article.createTime) }}</span>
              <span><el-icon><View /></el-icon>{{ article.viewCount || 0 }}</span>
              <span><el-icon><Star /></el-icon>{{ article.likeCount || 0 }}</span>
              <span
                v-for="tag in (article.tags || [])"
                :key="tag.id"
                class="yq-article-row__tag"
              >
                #{{ tag.name }}
              </span>
            </div>
          </div>
        </article>

        <div v-if="total > pageSize" class="yq-pagination">
          <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :total="total"
            layout="prev, pager, next"
            background
            @current-change="doSearch"
          />
        </div>
      </section>

      <div v-if="hasSearched && !loading && !articles.length" class="yq-empty">
        <p>未找到相关文章</p>
        <button class="yq-btn" @click="handleClear">清除搜索条件</button>
      </div>
    </main>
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
import { ArrowLeft, Search, View, Star, CollectionTag, Close } from '@element-plus/icons-vue'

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
    if (keyword.value.trim()) params.keyword = keyword.value.trim()
    if (selectedCategory.value) params.categoryId = selectedCategory.value
    if (selectedTag.value) params.tagId = selectedTag.value

    const res = await getArticles(params)
    articles.value = res.data?.records || []
    total.value = res.data?.total || 0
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
  return text.replace(regex, '<mark class="yq-mark">$1</mark>')
}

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

onMounted(async () => {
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
.yq-page {
  min-height: 100vh;
  background: var(--yq-bg-canvas);
  font-family: var(--yq-font-sans);
  color: var(--yq-text-primary);
}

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
}

.yq-page__title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--yq-text-title);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-page__user-name {
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-secondary);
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

.yq-btn {
  height: 32px;
  padding: 0 14px;
  border: 1px solid var(--yq-border-soft);
  background: var(--yq-bg-page);
  color: var(--yq-text-primary);
  border-radius: var(--yq-radius-md);
  font-size: var(--yq-fs-sm);
  cursor: pointer;
  letter-spacing: var(--yq-tracking-cn);
  transition: all 0.15s ease;
}
.yq-btn:hover {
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

.yq-page__main {
  max-width: 920px;
  margin: 0 auto;
  padding: 32px 24px;
}

/* 大搜索框 */
.yq-search-hero {
  margin-bottom: 24px;
}

.yq-search-bar {
  display: flex;
  align-items: center;
  height: 48px;
  background: var(--yq-bg-page);
  border: 1px solid var(--yq-border-soft);
  border-radius: var(--yq-radius-md);
  padding: 0 8px 0 14px;
  gap: 8px;
  transition: border-color 0.15s ease;
}
.yq-search-bar:focus-within {
  border-color: var(--yq-brand);
  box-shadow: 0 0 0 3px var(--yq-brand-soft);
}

.yq-search-bar__icon {
  color: var(--yq-text-tertiary);
  font-size: 18px;
}

.yq-search-bar__input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  height: 100%;
  font-size: var(--yq-fs-md);
  font-family: inherit;
  color: var(--yq-text-primary);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-search-bar__clear {
  width: 28px;
  height: 28px;
  border: none;
  background: transparent;
  border-radius: var(--yq-radius-sm);
  color: var(--yq-text-tertiary);
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.yq-search-bar__clear:hover {
  background: var(--yq-fill-hover);
  color: var(--yq-text-primary);
}

.yq-search-bar__btn {
  height: 36px;
  margin-left: 4px;
}

.yq-search-filters {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 12px;
}
.yq-search-filters__item {
  width: 160px;
}

/* 状态提示 */
.yq-search-stats {
  margin-bottom: 16px;
  padding: 12px 16px;
  background: var(--yq-brand-soft);
  border-radius: var(--yq-radius-md);
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-primary);
  letter-spacing: var(--yq-tracking-cn);
}
.yq-search-stats strong {
  color: var(--yq-brand);
  font-weight: 600;
}

/* 热门标签 */
.yq-tags-cloud {
  background: var(--yq-bg-page);
  border: 1px solid var(--yq-border-soft);
  border-radius: var(--yq-radius-md);
  padding: 20px 24px;
  margin-bottom: 24px;
}

.yq-tags-cloud__title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--yq-fs-md);
  font-weight: 600;
  color: var(--yq-text-title);
  letter-spacing: var(--yq-tracking-cn);
  margin-bottom: 14px;
}

.yq-tags-cloud__list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.yq-tag-pill {
  height: 28px;
  padding: 0 12px;
  border: 1px solid var(--yq-border-soft);
  background: var(--yq-bg-canvas);
  color: var(--yq-text-secondary);
  border-radius: 999px;
  font-size: var(--yq-fs-sm);
  cursor: pointer;
  letter-spacing: var(--yq-tracking-cn);
  transition: all 0.15s ease;
}
.yq-tag-pill:hover {
  border-color: var(--yq-brand);
  color: var(--yq-brand);
  background: var(--yq-bg-page);
}
.yq-tag-pill.is-active {
  background: var(--yq-brand);
  color: #fff;
  border-color: var(--yq-brand);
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

.yq-article-row__cover {
  width: 96px;
  height: 64px;
  flex-shrink: 0;
  border-radius: var(--yq-radius-md);
  background-size: cover;
  background-position: center;
  background-color: var(--yq-bg-canvas);
}

.yq-article-row__main {
  flex: 1;
  min-width: 0;
}

.yq-article-row__meta-top {
  margin-bottom: 4px;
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
  line-height: 1.5;
  letter-spacing: var(--yq-tracking-cn);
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
  gap: 12px;
  flex-wrap: wrap;
  font-size: var(--yq-fs-xs);
  color: var(--yq-text-tertiary);
  letter-spacing: var(--yq-tracking-cn);
}
.yq-article-row__meta-bottom > span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.yq-article-row__tag {
  color: var(--yq-brand);
  background: var(--yq-brand-soft);
  padding: 2px 8px;
  border-radius: var(--yq-radius-sm);
}

/* 高亮 */
:deep(.yq-mark) {
  background: rgba(255, 153, 0, 0.18);
  color: #b06e00;
  padding: 0 2px;
  border-radius: 2px;
  font-weight: 500;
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
  .yq-search-filters__item { width: 100%; }
  .yq-article-row { padding: 16px; flex-direction: column; }
  .yq-article-row__cover { width: 100%; height: 140px; }
}
</style>
