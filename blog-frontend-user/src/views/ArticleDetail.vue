<template>
  <div class="yq-detail">
    <!-- 阅读进度条 -->
    <div class="yq-reading-progress" :style="{ width: progressPercent + '%' }"></div>

    <!-- 顶部导航 -->
    <header class="yq-header">
      <div class="yq-header__inner">
        <div class="yq-header__left">
          <h1 class="yq-logo" @click="$router.push('/')">
            <span class="yq-logo__mark">墨</span>
            <span class="yq-logo__text">个人博客</span>
          </h1>
          <nav class="yq-breadcrumb" v-if="breadcrumbs.length">
            <span class="yq-breadcrumb__sep">/</span>
            <a class="yq-breadcrumb__item" @click.prevent="$router.push('/')">首页</a>
            <template v-for="bc in breadcrumbs" :key="bc.id">
              <span class="yq-breadcrumb__sep">/</span>
              <a class="yq-breadcrumb__item" @click.prevent="onBreadcrumbClick(bc)">{{ bc.name }}</a>
            </template>
          </nav>
        </div>

        <div class="yq-header__right">
          <el-button
            v-if="userStore.isLoggedIn"
            type="primary"
            class="yq-write-btn"
            @click="$router.push('/article/new')"
          >
            <el-icon><EditPen /></el-icon>
            <span>写文章</span>
          </el-button>
          <el-button v-if="!userStore.isLoggedIn" link @click="$router.push('/login')">登录</el-button>
          <el-dropdown v-else trigger="click">
            <span class="yq-user">
              <el-avatar :size="28" class="yq-user__avatar">
                {{ (userStore.userInfo?.nickname || userStore.userInfo?.username || 'U').charAt(0).toUpperCase() }}
              </el-avatar>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="$router.push('/')">
                  <el-icon><HomeFilled /></el-icon> 首页
                </el-dropdown-item>
                <el-dropdown-item @click="$router.push('/my/articles')">
                  <el-icon><Document /></el-icon> 我的文章
                </el-dropdown-item>
                <el-dropdown-item @click="$router.push('/my/favorites')">
                  <el-icon><Star /></el-icon> 我的收藏
                </el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <!-- 加载状态 -->
    <div v-if="loading" class="yq-state">
      <el-icon class="is-loading yq-state__icon"><Loading /></el-icon>
      <p class="yq-state__text">加载中…</p>
    </div>

    <div v-else-if="loadError" class="yq-state">
      <el-empty description="文章加载失败">
        <el-button type="primary" @click="$router.push('/')">返回首页</el-button>
      </el-empty>
    </div>

    <!-- 三栏主体 -->
    <main class="yq-main" v-else-if="article">
      <!-- 左：知识库目录树 -->
      <aside class="yq-sidebar">
        <div class="yq-sidebar__section">
          <div class="yq-sidebar__title">知识库</div>
          <nav class="yq-tree">
            <div v-for="category in categoryTree" :key="category.id" class="yq-tree__node">
              <a
                class="yq-tree__item"
                :class="{ 'is-active': activeCategoryId === category.id }"
                @click="selectCategory(category)"
              >
                <el-icon class="yq-tree__caret" v-if="category.children && category.children.length">
                  <ArrowRight :class="{ 'is-expanded': expandedCategories.has(category.id) }" />
                </el-icon>
                <el-icon class="yq-tree__icon" v-else><Folder /></el-icon>
                <span class="yq-tree__label">{{ category.name }}</span>
              </a>
              <div
                v-if="category.children && category.children.length && expandedCategories.has(category.id)"
                class="yq-tree__children"
              >
                <a
                  v-for="child in category.children"
                  :key="child.id"
                  class="yq-tree__item is-child"
                  :class="{ 'is-active': activeCategoryId === child.id }"
                  @click="selectCategory(child)"
                >
                  <el-icon class="yq-tree__icon"><Folder /></el-icon>
                  <span class="yq-tree__label">{{ child.name }}</span>
                </a>
              </div>
            </div>
          </nav>
        </div>

        <div class="yq-sidebar__section" v-if="selectedCategoryId || article?.categoryId">
          <div class="yq-sidebar__title">相关文章</div>
          <nav class="yq-tree">
            <a
              v-for="item in categoryArticles"
              :key="item.id"
              class="yq-tree__item"
              :class="{ 'is-active': item.id === article?.id }"
              @click="goToArticle(item.id)"
              :title="item.title"
            >
              <el-icon class="yq-tree__icon"><Document /></el-icon>
              <span class="yq-tree__label">{{ item.title }}</span>
            </a>
            <div v-if="!loadingCategoryArticles && !categoryArticles.length" class="yq-tree__empty">
              暂无已发布文章
            </div>
          </nav>
        </div>
      </aside>

      <!-- 中：正文 -->
      <article class="yq-article" ref="contentMainRef">
        <header class="yq-article__head">
          <h1 class="yq-article__title">{{ article.title }}</h1>
          <div class="yq-article__meta">
            <span class="yq-meta">
              <el-icon><Calendar /></el-icon>
              {{ formatDate(article.createTime) }}
            </span>
            <span class="yq-meta">
              <el-icon><View /></el-icon>
              {{ article.viewCount || 0 }} 阅读
            </span>
            <span class="yq-meta">
              <el-icon><ChatLineRound /></el-icon>
              {{ totalComments }} 评论
            </span>
            <span class="yq-meta" v-if="readingStats.words > 0" :title="`约 ${readingStats.words} 字`">
              <el-icon><Reading /></el-icon>
              {{ readingStats.minutes }} 分钟阅读
            </span>
          </div>
        </header>

        <div class="yq-article__body yq-prose">
          <MarkdownViewer :content="article.content" @toc-updated="handleTocUpdated" />
        </div>

        <!-- 文末互动 -->
        <div class="yq-article__actions">
          <button
            class="yq-action"
            :class="{ 'is-on': isLiked }"
            @click="handleLike"
            :disabled="likeLoading"
          >
            <el-icon><component :is="isLiked ? StarFilled : Star" /></el-icon>
            <span>{{ isLiked ? '已喜欢' : '喜欢' }}</span>
            <span class="yq-action__count">{{ likeCount }}</span>
          </button>
          <button
            class="yq-action"
            :class="{ 'is-on': isFavorited }"
            @click="handleFavorite"
            :disabled="favoriteLoading"
          >
            <el-icon><component :is="isFavorited ? CollectionTag : Collection" /></el-icon>
            <span>{{ isFavorited ? '已收藏' : '收藏' }}</span>
          </button>
        </div>

        <!-- 评论区 -->
        <section class="yq-comments">
          <div class="yq-comments__header">
            <h2 class="yq-comments__title">评论</h2>
            <span class="yq-comments__count">{{ totalComments }}</span>
          </div>

          <div class="yq-comment-form">
            <div v-if="!userStore.isLoggedIn" class="yq-comment-form__guest">
              <el-input
                v-model="commentForm.nickname"
                placeholder="昵称"
                class="yq-comment-form__input"
              />
              <el-input
                v-model="commentForm.email"
                placeholder="邮箱（可选）"
                class="yq-comment-form__input"
              />
            </div>
            <div v-else class="yq-comment-form__user">
              <el-avatar :size="32" class="yq-user__avatar">
                {{ (userStore.userInfo?.nickname || userStore.userInfo?.username || 'U').charAt(0).toUpperCase() }}
              </el-avatar>
              <span class="yq-comment-form__user-name">
                {{ userStore.userInfo?.nickname || userStore.userInfo?.username }}
              </span>
            </div>
            <el-input
              v-model="commentForm.content"
              type="textarea"
              :rows="3"
              :placeholder="commentForm.parentId ? '回复评论…' : '写下你的想法…'"
              class="yq-comment-form__textarea"
              resize="none"
            />
            <div class="yq-comment-form__foot">
              <span v-if="commentForm.parentId" class="yq-comment-form__hint">
                回复中
                <a @click="cancelReply">取消</a>
              </span>
              <span v-else></span>
              <el-button type="primary" @click="submitComment" :loading="submitting">
                发表评论
              </el-button>
            </div>
          </div>

          <div class="yq-comment-list" v-if="comments.length">
            <CommentItem
              v-for="comment in comments"
              :key="comment.id"
              :comment="comment"
              :article-id="article.id"
              @reply="handleReply"
              @refresh="loadComments"
            />
          </div>
          <div v-else class="yq-comment-empty">
            还没有评论，来留下第一条想法吧
          </div>
        </section>
      </article>

      <!-- 右：大纲 -->
      <aside class="yq-toc" v-if="toc.length">
        <div class="yq-toc__title">目录</div>
        <ul class="yq-toc__list">
          <li
            v-for="item in toc"
            :key="item.id"
            class="yq-toc__item"
            :class="[`is-level-${item.level}`, { 'is-active': item.id === activeTocId }]"
          >
            <a :href="`#${item.id}`" @click.prevent="scrollToHeading(item.id)" :title="item.text">
              {{ item.text }}
            </a>
          </li>
        </ul>
      </aside>
    </main>

    <!-- 回到顶部 -->
    <transition name="back-to-top">
      <button
        v-show="showBackToTop"
        class="yq-back-top"
        @click="scrollToTop"
        title="回到顶部"
      >
        <el-icon><Top /></el-icon>
      </button>
    </transition>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getArticle, toggleLike, getLikeStatus, toggleFavorite, getFavoriteStatus, getArticles } from '../api/article'
import { getCommentTree, createComment } from '../api/comment'
import { getCategoryTree } from '../api/category'
import { ElMessage } from 'element-plus'
import {
  Calendar, View, ChatLineRound, Document, ArrowRight, Star, StarFilled,
  Collection, CollectionTag, HomeFilled, Loading, Reading, Top, Folder,
  EditPen, SwitchButton
} from '@element-plus/icons-vue'
import { useUserStore } from '../store/user'
import CommentItem from '../components/CommentItem.vue'
import MarkdownViewer from '../components/MarkdownViewer.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const handleLogout = () => {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/')
}

const contentMainRef = ref(null)
const loading = ref(true)
const loadError = ref(false)
const article = ref(null)
const categoryTree = ref([])
const categoryArticles = ref([])
const loadingCategoryArticles = ref(false)
const selectedCategoryId = ref(null)
const expandedCategories = ref(new Set())
const activeCategoryId = computed(() => selectedCategoryId.value ?? article.value?.categoryId ?? null)
const comments = ref([])
const submitting = ref(false)
const isLiked = ref(false)
const isFavorited = ref(false)
const likeCount = ref(0)
const likeLoading = ref(false)
const favoriteLoading = ref(false)
const toc = ref([])
const activeTocId = ref('')
const commentForm = ref({
  nickname: '',
  email: '',
  content: '',
  parentId: null
})

const progressPercent = ref(0)
const showBackToTop = ref(false)

onMounted(async () => {
  if (userStore.isLoggedIn && !userStore.userInfo) {
    await userStore.fetchUserInfo()
  }
  if (userStore.userInfo) {
    commentForm.value.nickname = userStore.userInfo.nickname || userStore.userInfo.username
    commentForm.value.email = userStore.userInfo.email || ''
  }
  await loadCategoryTree()
  await loadArticle()
  loadComments()
  loadLikeStatus()
  loadFavoriteStatus()
  if (article.value?.categoryId) {
    await loadCategoryArticles(article.value.categoryId)
    expandCategoryPath(article.value.categoryId)
  }
  window.addEventListener('scroll', handleScroll)
})

onUnmounted(() => window.removeEventListener('scroll', handleScroll))

watch(() => route.params.id, async (newId, oldId) => {
  if (newId && newId !== oldId) {
    activeTocId.value = ''
    selectedCategoryId.value = null
    await loadArticle()
    loadComments()
    loadLikeStatus()
    loadFavoriteStatus()
    if (article.value?.categoryId) {
      await loadCategoryArticles(article.value.categoryId)
      expandCategoryPath(article.value.categoryId)
    }
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
})

const totalComments = computed(() => {
  const count = (list) => {
    if (!Array.isArray(list)) return 0
    let total = 0
    for (const c of list) {
      total += 1
      if (c?.children?.length) total += count(c.children)
    }
    return total
  }
  return count(comments.value)
})

const readingStats = computed(() => {
  const md = article.value?.content || ''
  if (!md) return { words: 0, minutes: 0 }
  const stripped = md
    .replace(/```[\s\S]*?```/g, ' ')
    .replace(/`[^`]*`/g, ' ')
    .replace(/!\[[^\]]*]\([^)]*\)/g, ' ')
    .replace(/\[([^\]]+)]\([^)]*\)/g, '$1')
    .replace(/<[^>]+>/g, ' ')
    .replace(/[#>*_~\-]/g, ' ')
  const cn = (stripped.match(/[一-龥]/g) || []).length
  const en = (stripped.match(/[a-zA-Z0-9]+/g) || []).length
  const words = cn + en
  const minutes = Math.max(1, Math.round((cn / 300) + (en / 220)))
  return { words, minutes }
})

const breadcrumbs = computed(() => {
  const targetId = article.value?.categoryId
  if (!targetId || categoryTree.value.length === 0) return []
  const findPath = (nodes, id, path) => {
    for (const n of nodes) {
      const next = [...path, { id: n.id, name: n.name }]
      if (n.id === id) return next
      if (n.children?.length) {
        const sub = findPath(n.children, id, next)
        if (sub) return sub
      }
    }
    return null
  }
  return findPath(categoryTree.value, targetId, []) || []
})

const onBreadcrumbClick = (bc) => {
  router.push(`/?categoryId=${bc.id}`)
}

const loadCategoryTree = async () => {
  try {
    const res = await getCategoryTree()
    categoryTree.value = res.data || []
  } catch (e) { console.error('加载分类树失败', e) }
}

const loadCategoryArticles = async (categoryId) => {
  loadingCategoryArticles.value = true
  try {
    const res = await getArticles({ current: 1, size: 50, categoryId, status: 2 })
    categoryArticles.value = res.data.records || []
  } catch (e) {
    console.error('加载分类文章失败', e)
    categoryArticles.value = []
  } finally {
    loadingCategoryArticles.value = false
  }
}

const selectCategory = (category) => {
  selectedCategoryId.value = category.id
  loadCategoryArticles(category.id)
  if (category.children?.length) {
    const newSet = new Set(expandedCategories.value)
    newSet.has(category.id) ? newSet.delete(category.id) : newSet.add(category.id)
    expandedCategories.value = newSet
  }
}

const expandCategoryPath = (categoryId) => {
  const findPath = (cats, targetId, path = []) => {
    for (const c of cats) {
      if (c.id === targetId) return [...path, c.id]
      if (c.children?.length) {
        const found = findPath(c.children, targetId, [...path, c.id])
        if (found) return found
      }
    }
    return null
  }
  const path = findPath(categoryTree.value, categoryId)
  if (path) {
    const newSet = new Set(expandedCategories.value)
    path.forEach(id => newSet.add(id))
    expandedCategories.value = newSet
  }
}

const goToArticle = (id) => router.push(`/article/${id}`)

const loadArticle = async () => {
  const isInitialLoad = !article.value
  if (isInitialLoad) loading.value = true
  loadError.value = false
  try {
    const res = await getArticle(route.params.id)
    article.value = res.data
    likeCount.value = res.data.likeCount || 0
  } catch (e) {
    if (isInitialLoad) loadError.value = true
    console.error('加载文章失败', e)
  } finally {
    loading.value = false
  }
}

const loadLikeStatus = async () => {
  if (!userStore.isLoggedIn) return
  try {
    const res = await getLikeStatus(route.params.id)
    isLiked.value = res.data.isLiked || false
    likeCount.value = res.data.likeCount || 0
  } catch (e) { console.debug(e) }
}

const loadFavoriteStatus = async () => {
  if (!userStore.isLoggedIn) return
  try {
    const res = await getFavoriteStatus(route.params.id)
    isFavorited.value = res.data.isFavorited || false
  } catch (e) { console.debug(e) }
}

const handleLike = async () => {
  if (!userStore.isLoggedIn) { ElMessage.warning('请先登录'); return }
  likeLoading.value = true
  try {
    const res = await toggleLike(route.params.id)
    isLiked.value = res.data.isLiked
    likeCount.value = res.data.likeCount
  } catch (e) { ElMessage.error('操作失败') }
  finally { likeLoading.value = false }
}

const handleFavorite = async () => {
  if (!userStore.isLoggedIn) { ElMessage.warning('请先登录'); return }
  favoriteLoading.value = true
  try {
    const res = await toggleFavorite(route.params.id)
    isFavorited.value = res.data.isFavorited
    ElMessage.success(isFavorited.value ? '已收藏' : '已取消')
  } catch (e) { ElMessage.error('操作失败') }
  finally { favoriteLoading.value = false }
}

const loadComments = async () => {
  try {
    const res = await getCommentTree(route.params.id)
    comments.value = res.data || []
  } catch (e) { console.error('加载评论失败', e) }
}

const handleReply = (parentComment) => {
  commentForm.value.parentId = parentComment.id
  commentForm.value.content = `@${parentComment.nickname} `
  document.querySelector('.yq-comment-form')?.scrollIntoView({ behavior: 'smooth' })
}

const cancelReply = () => {
  commentForm.value.parentId = null
  commentForm.value.content = ''
}

const submitComment = async () => {
  if (!userStore.isLoggedIn && !commentForm.value.nickname) {
    ElMessage.warning('请填写昵称或先登录'); return
  }
  if (!commentForm.value.content) {
    ElMessage.warning('请填写评论内容'); return
  }
  submitting.value = true
  try {
    await createComment({ articleId: route.params.id, ...commentForm.value })
    ElMessage.success(commentForm.value.parentId ? '回复成功' : '评论成功')
    const nickname = userStore.userInfo?.nickname || userStore.userInfo?.username || commentForm.value.nickname
    const email = userStore.userInfo?.email || commentForm.value.email
    commentForm.value = {
      nickname: userStore.isLoggedIn ? nickname : '',
      email: userStore.isLoggedIn ? email : '',
      content: '',
      parentId: null
    }
    loadComments()
  } catch (e) {
    ElMessage.error(commentForm.value.parentId ? '回复失败' : '评论失败')
  } finally {
    submitting.value = false
  }
}

const formatDate = (date) => {
  if (!date) return ''
  return new Date(date).toLocaleDateString('zh-CN', {
    year: 'numeric', month: 'long', day: 'numeric'
  })
}

const handleTocUpdated = (tocData) => { toc.value = tocData }

const scrollToHeading = (id) => {
  const el = document.getElementById(id)
  if (el) {
    const elTop = el.getBoundingClientRect().top + window.pageYOffset - 80
    window.scrollTo({ top: elTop, behavior: 'smooth' })
    activeTocId.value = id
  }
}

const handleScroll = () => {
  const headings = document.querySelectorAll('h1[id], h2[id], h3[id], h4[id], h5[id], h6[id]')
  let current = ''
  for (const h of headings) {
    const rect = h.getBoundingClientRect()
    if (rect.top <= 100) current = h.id
    else break
  }
  if (current) activeTocId.value = current

  const scrollTop = window.pageYOffset || document.documentElement.scrollTop || 0
  const total = (document.documentElement.scrollHeight - window.innerHeight) || 1
  progressPercent.value = Math.min(100, Math.max(0, (scrollTop / total) * 100))
  showBackToTop.value = scrollTop > 400
}

const scrollToTop = () => window.scrollTo({ top: 0, behavior: 'smooth' })
</script>

<style scoped>
.yq-detail {
  min-height: 100vh;
  background: var(--yq-bg-canvas);
}

/* ========== 阅读进度条 ========== */
.yq-reading-progress {
  position: fixed;
  top: 0; left: 0;
  height: 2px;
  background: var(--yq-brand);
  z-index: 200;
  transition: width 0.15s linear;
}

/* ========== 头部 ========== */
.yq-header {
  position: sticky;
  top: 0;
  z-index: 100;
  height: var(--yq-header-height);
  background: var(--yq-bg-page);
  border-bottom: 1px solid var(--yq-border-light);
}
.yq-header__inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 100%;
  max-width: var(--yq-page-max);
  margin: 0 auto;
  padding: 0 var(--yq-space-6);
  gap: var(--yq-space-4);
}
.yq-header__left { display: flex; align-items: center; gap: var(--yq-space-4); flex: 1; min-width: 0; }
.yq-header__right { display: flex; align-items: center; gap: var(--yq-space-2); flex-shrink: 0; }

.yq-logo {
  display: flex; align-items: center; gap: var(--yq-space-2);
  cursor: pointer; user-select: none;
  font-size: var(--yq-fs-lg); font-weight: var(--yq-fw-semibold);
  color: var(--yq-text-title); letter-spacing: -0.01em;
  flex-shrink: 0;
}
.yq-logo__mark {
  display: inline-flex; align-items: center; justify-content: center;
  width: 28px; height: 28px;
  border-radius: var(--yq-radius-md);
  background: var(--yq-brand); color: #fff;
  font-size: var(--yq-fs-md); font-weight: var(--yq-fw-bold);
  font-family: var(--yq-font-serif);
}
.yq-logo:hover .yq-logo__mark { background: var(--yq-brand-hover); }

/* 面包屑 */
.yq-breadcrumb {
  display: flex; align-items: center; gap: var(--yq-space-1);
  font-size: var(--yq-fs-sm); color: var(--yq-text-tertiary);
  overflow: hidden; white-space: nowrap;
}
.yq-breadcrumb__sep { color: var(--yq-text-disabled); }
.yq-breadcrumb__item {
  color: var(--yq-text-secondary); cursor: pointer;
  padding: 2px 6px; border-radius: var(--yq-radius-sm);
  transition: background var(--yq-transition-fast);
  text-overflow: ellipsis; overflow: hidden;
}
.yq-breadcrumb__item:hover { background: var(--yq-bg-hover); color: var(--yq-text-primary); }

/* 写文章按钮 */
.yq-write-btn {
  height: 32px; padding: 0 var(--yq-space-4);
  border-radius: var(--yq-radius-md); font-weight: var(--yq-fw-medium);
}
.yq-write-btn .el-icon { margin-right: 4px; }

/* 头像 */
.yq-user {
  cursor: pointer; display: inline-flex; align-items: center;
  padding: 2px; border-radius: 50%;
  transition: box-shadow var(--yq-transition-fast);
}
.yq-user:hover { box-shadow: 0 0 0 2px var(--yq-brand-bg); }
.yq-user__avatar {
  background: var(--yq-brand); color: #fff;
  font-weight: var(--yq-fw-semibold); font-size: var(--yq-fs-sm);
}

/* ========== 加载/错误状态 ========== */
.yq-state {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  padding: var(--yq-space-16); gap: var(--yq-space-3);
}
.yq-state__icon { font-size: 28px; color: var(--yq-brand); }
.yq-state__text { color: var(--yq-text-tertiary); font-size: var(--yq-fs-base); }

/* ========== 三栏 ========== */
.yq-main {
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr) 220px;
  gap: var(--yq-space-8);
  max-width: var(--yq-page-max);
  margin: 0 auto;
  padding: var(--yq-space-8) var(--yq-space-6);
  align-items: start;
}

/* ========== 左侧目录树 ========== */
.yq-sidebar {
  position: sticky;
  top: calc(var(--yq-header-height) + var(--yq-space-6));
  display: flex;
  flex-direction: column;
  gap: var(--yq-space-6);
  max-height: calc(100vh - var(--yq-header-height) - var(--yq-space-12));
  overflow-y: auto;
  padding-right: var(--yq-space-2);
}
.yq-sidebar__section { display: flex; flex-direction: column; gap: var(--yq-space-2); }
.yq-sidebar__title {
  padding: 0 var(--yq-space-3);
  font-size: var(--yq-fs-xs);
  font-weight: var(--yq-fw-semibold);
  color: var(--yq-text-tertiary);
  text-transform: uppercase;
  letter-spacing: 0.06em;
}

.yq-tree { display: flex; flex-direction: column; gap: 2px; }
.yq-tree__node { display: flex; flex-direction: column; }
.yq-tree__item {
  display: flex; align-items: center; gap: var(--yq-space-2);
  padding: 6px var(--yq-space-3);
  border-radius: var(--yq-radius-md);
  color: var(--yq-text-secondary);
  font-size: var(--yq-fs-base);
  cursor: pointer;
  transition: background var(--yq-transition-fast), color var(--yq-transition-fast);
  user-select: none;
}
.yq-tree__item:hover { background: var(--yq-bg-hover); color: var(--yq-text-primary); }
.yq-tree__item.is-active {
  background: var(--yq-brand-bg);
  color: var(--yq-brand);
  font-weight: var(--yq-fw-medium);
}
.yq-tree__item.is-child { padding-left: var(--yq-space-8); }
.yq-tree__caret {
  font-size: 14px;
  color: var(--yq-text-tertiary);
  transition: transform var(--yq-transition-fast);
  flex-shrink: 0;
}
.yq-tree__caret .is-expanded { transform: rotate(90deg); }
.yq-tree__icon { font-size: 14px; color: var(--yq-text-tertiary); flex-shrink: 0; }
.yq-tree__label {
  flex: 1; min-width: 0;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.yq-tree__children { display: flex; flex-direction: column; gap: 2px; }
.yq-tree__empty {
  padding: var(--yq-space-3);
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-tertiary);
}

/* ========== 中间正文 ========== */
.yq-article {
  min-width: 0;
  background: var(--yq-bg-surface);
  border: 1px solid var(--yq-border-light);
  border-radius: var(--yq-radius-lg);
  padding: var(--yq-space-12) var(--yq-space-12);
}

.yq-article__head {
  margin-bottom: var(--yq-space-8);
  padding-bottom: var(--yq-space-5);
  border-bottom: 1px solid var(--yq-border-light);
}
.yq-article__title {
  margin: 0 0 var(--yq-space-4);
  font-size: var(--yq-fs-4xl);
  font-weight: var(--yq-fw-bold);
  line-height: var(--yq-lh-tight);
  color: var(--yq-text-title);
  letter-spacing: -0.015em;
}
.yq-article__meta {
  display: flex; flex-wrap: wrap; align-items: center;
  gap: var(--yq-space-4);
}
.yq-meta {
  display: inline-flex; align-items: center; gap: 4px;
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-tertiary);
  font-variant-numeric: tabular-nums;
}
.yq-meta .el-icon { font-size: 14px; }

/* 正文 prose 由 yq-prose 全局类提供，这里只覆盖容器 */
.yq-article__body {
  font-size: var(--yq-fs-lg);
  line-height: var(--yq-lh-reading);
  color: var(--yq-text-primary);
}

/* 文末互动 */
.yq-article__actions {
  display: flex; gap: var(--yq-space-3);
  margin-top: var(--yq-space-10);
  padding-top: var(--yq-space-6);
  border-top: 1px solid var(--yq-border-light);
}
.yq-action {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 8px var(--yq-space-4);
  background: var(--yq-bg-surface);
  border: 1px solid var(--yq-border);
  border-radius: var(--yq-radius-md);
  color: var(--yq-text-secondary);
  font-size: var(--yq-fs-base);
  cursor: pointer;
  transition: all var(--yq-transition-fast);
  font-family: inherit;
}
.yq-action:hover {
  background: var(--yq-bg-hover);
  border-color: var(--yq-border-strong);
  color: var(--yq-text-primary);
}
.yq-action.is-on {
  background: var(--yq-brand-bg);
  border-color: var(--yq-brand-border);
  color: var(--yq-brand);
}
.yq-action__count {
  font-variant-numeric: tabular-nums;
  font-weight: var(--yq-fw-medium);
}

/* ========== 评论 ========== */
.yq-comments {
  margin-top: var(--yq-space-12);
  padding-top: var(--yq-space-8);
  border-top: 1px solid var(--yq-border-light);
}
.yq-comments__header {
  display: flex; align-items: baseline; gap: var(--yq-space-2);
  margin-bottom: var(--yq-space-5);
}
.yq-comments__title {
  margin: 0;
  font-size: var(--yq-fs-xl);
  font-weight: var(--yq-fw-semibold);
  color: var(--yq-text-title);
}
.yq-comments__count {
  color: var(--yq-text-tertiary);
  font-variant-numeric: tabular-nums;
}

.yq-comment-form {
  margin-bottom: var(--yq-space-8);
  padding: var(--yq-space-5);
  background: var(--yq-bg-canvas);
  border: 1px solid var(--yq-border-light);
  border-radius: var(--yq-radius-lg);
}
.yq-comment-form__guest {
  display: flex; gap: var(--yq-space-2);
  margin-bottom: var(--yq-space-3);
}
.yq-comment-form__user {
  display: flex; align-items: center; gap: var(--yq-space-2);
  margin-bottom: var(--yq-space-3);
  font-size: var(--yq-fs-base);
  color: var(--yq-text-secondary);
}
.yq-comment-form__user-name {
  font-weight: var(--yq-fw-medium);
  color: var(--yq-text-primary);
}
.yq-comment-form__textarea :deep(.el-textarea__inner) {
  font-family: var(--yq-font-sans);
  border-radius: var(--yq-radius-md);
}
.yq-comment-form__foot {
  display: flex; justify-content: space-between; align-items: center;
  margin-top: var(--yq-space-3);
}
.yq-comment-form__hint {
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-tertiary);
}
.yq-comment-form__hint a {
  color: var(--yq-text-link);
  cursor: pointer;
  margin-left: var(--yq-space-2);
}

.yq-comment-list {
  display: flex; flex-direction: column;
}
.yq-comment-empty {
  padding: var(--yq-space-12);
  text-align: center;
  color: var(--yq-text-tertiary);
  font-size: var(--yq-fs-base);
}

/* ========== 右侧目录大纲 ========== */
.yq-toc {
  position: sticky;
  top: calc(var(--yq-header-height) + var(--yq-space-6));
  max-height: calc(100vh - var(--yq-header-height) - var(--yq-space-12));
  overflow-y: auto;
  padding-right: var(--yq-space-2);
}
.yq-toc__title {
  padding: 0 var(--yq-space-3) var(--yq-space-2);
  font-size: var(--yq-fs-xs);
  font-weight: var(--yq-fw-semibold);
  color: var(--yq-text-tertiary);
  text-transform: uppercase;
  letter-spacing: 0.06em;
}
.yq-toc__list {
  list-style: none; padding: 0; margin: 0;
  border-left: 1px solid var(--yq-border-light);
}
.yq-toc__item {
  position: relative;
}
.yq-toc__item a {
  display: block;
  padding: 4px var(--yq-space-3);
  margin-left: -1px;
  color: var(--yq-text-secondary);
  font-size: var(--yq-fs-sm);
  text-decoration: none;
  border-left: 2px solid transparent;
  transition: all var(--yq-transition-fast);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.yq-toc__item a:hover { color: var(--yq-text-primary); }
.yq-toc__item.is-active a {
  color: var(--yq-brand);
  border-left-color: var(--yq-brand);
  background: var(--yq-brand-bg);
}
.yq-toc__item.is-level-1 a { font-weight: var(--yq-fw-medium); }
.yq-toc__item.is-level-2 a { padding-left: var(--yq-space-3); }
.yq-toc__item.is-level-3 a { padding-left: var(--yq-space-6); }
.yq-toc__item.is-level-4 a { padding-left: var(--yq-space-10); font-size: var(--yq-fs-xs); }
.yq-toc__item.is-level-5 a,
.yq-toc__item.is-level-6 a { padding-left: var(--yq-space-12); font-size: var(--yq-fs-xs); }

/* ========== 回到顶部 ========== */
.yq-back-top {
  position: fixed;
  right: var(--yq-space-8);
  bottom: var(--yq-space-10);
  width: 36px; height: 36px;
  border: 1px solid var(--yq-border);
  background: var(--yq-bg-page);
  border-radius: var(--yq-radius-md);
  color: var(--yq-text-secondary);
  cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  box-shadow: var(--yq-shadow-md);
  transition: all var(--yq-transition-fast);
  z-index: 150;
}
.yq-back-top:hover {
  background: var(--yq-bg-hover);
  color: var(--yq-brand);
  border-color: var(--yq-brand-border);
}
.back-to-top-enter-active,
.back-to-top-leave-active { transition: opacity 0.2s, transform 0.2s; }
.back-to-top-enter-from,
.back-to-top-leave-to { opacity: 0; transform: translateY(8px); }

/* ========== 响应式 ========== */
@media (max-width: 1180px) {
  .yq-main { grid-template-columns: 220px minmax(0, 1fr); }
  .yq-toc { display: none; }
}
@media (max-width: 900px) {
  .yq-main { grid-template-columns: 1fr; padding: var(--yq-space-4); }
  .yq-sidebar { position: static; max-height: none; flex-direction: row; overflow-x: auto; }
  .yq-sidebar__section { min-width: 220px; }
  .yq-article { padding: var(--yq-space-6); }
  .yq-article__title { font-size: var(--yq-fs-3xl); }
}
</style>
