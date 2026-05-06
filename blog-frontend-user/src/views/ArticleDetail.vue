
<template>
  <div class="article-detail">
    <!-- 阅读进度条 -->
    <div class="reading-progress" :style="{ width: progressPercent + '%' }"></div>

    <!-- 回到顶部 -->
    <transition name="back-to-top">
      <button
          v-show="showBackToTop"
          class="back-to-top-btn"
          @click="scrollToTop"
          title="回到顶部"
      >
        <el-icon><Top /></el-icon>
      </button>
    </transition>

    <!-- 顶部导航 -->
    <div class="detail-header">
      <div class="header-content">
        <div class="header-left">
          <h1 class="logo" @click="$router.push('/')">个人博客</h1>
        </div>
        <div class="header-actions">
          <el-button
            type="primary"
            v-if="userStore.isLoggedIn"
            @click="$router.push('/article/new')"
            :icon="Plus"
            size="small"
          >
            写文章
          </el-button>
          <el-button v-if="!userStore.isLoggedIn" @click="$router.push('/login')" size="small">登录</el-button>
          <el-dropdown v-else>
            <span class="user-info">
              <el-avatar :size="30" style="margin-right: 6px;">
                {{ (userStore.userInfo?.nickname || userStore.userInfo?.username || 'U').charAt(0).toUpperCase() }}
              </el-avatar>
              {{ userStore.userInfo?.nickname || userStore.userInfo?.username }}
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="$router.push('/')">
                  <el-icon><HomeFilled /></el-icon>
                  首页
                </el-dropdown-item>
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
    </div>

    <!-- 主内容区 -->
    <div class="detail-main">
        <!-- 加载中 -->
        <div v-if="loading" style="text-align:center; padding: 80px 0;">
          <el-icon class="is-loading" style="font-size: 32px; color: #667eea;"><Loading /></el-icon>
          <p style="margin-top: 16px; color: #909399;">加载中...</p>
        </div>
        <!-- 加载失败 -->
        <div v-else-if="loadError" style="text-align:center; padding: 80px 0;">
          <el-empty description="文章加载失败，请检查后端服务是否启动">
            <el-button type="primary" @click="$router.push('/')">返回首页</el-button>
          </el-empty>
        </div>
        <div class="article-wrapper" v-else-if="article">
          <!-- 左侧导航栏（知识库结构） -->
          <div class="article-sidebar-left">
            <el-card shadow="never" class="sidebar-card">
              <template #header>
                <div class="sidebar-header">
                  <span>知识库</span>
                </div>
              </template>
              <div class="knowledge-base-nav">
                <div
                    v-for="category in categoryTree"
                    :key="category.id"
                    class="nav-category"
                >
                  <div
                      class="nav-item"
                      :class="{ 'active': activeCategoryId === category.id }"
                      @click="selectCategory(category)"
                  >
                    <el-icon v-if="category.children && category.children.length > 0">
                      <ArrowRight :class="{ 'expanded': expandedCategories.has(category.id) }" />
                    </el-icon>
                    <el-icon v-else><Document /></el-icon>
                    <span>{{ category.name }}</span>
                  </div>
                  <div
                      v-if="category.children && category.children.length > 0 && expandedCategories.has(category.id)"
                      class="nav-children"
                  >
                    <div
                        v-for="child in category.children"
                        :key="child.id"
                        class="nav-item child"
                        :class="{ 'active': activeCategoryId === child.id }"
                        @click="selectCategory(child)"
                    >
                      <el-icon><Document /></el-icon>
                      <span>{{ child.name }}</span>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 当前分类下的文章列表 -->
              <div class="category-articles" v-if="selectedCategoryId || article?.categoryId">
                <div class="articles-header">相关文章</div>
                <div
                    v-for="item in categoryArticles"
                    :key="item.id"
                    class="article-item"
                    :class="{ 'current': item.id === article?.id }"
                    @click="goToArticle(item.id)"
                >
                  <el-icon><Document /></el-icon>
                  <span>{{ item.title }}</span>
                </div>
                <div
                    v-if="!loadingCategoryArticles && categoryArticles.length === 0"
                    class="article-item empty"
                >
                  该分类下暂无已发布文章
                </div>
              </div>
            </el-card>
          </div>

          <!-- 中间内容区域 -->
          <div class="article-content-main" ref="contentMainRef">
            <!-- 面包屑 -->
            <nav class="article-breadcrumb" v-if="breadcrumbs.length > 0">
              <a class="bc-item" @click.prevent="$router.push('/')">首页</a>
              <span
                  v-for="bc in breadcrumbs"
                  :key="bc.id"
                  class="bc-segment"
              >
                <span class="bc-sep">/</span>
                <a class="bc-item" @click.prevent="onBreadcrumbClick(bc)">{{ bc.name }}</a>
              </span>
              <span class="bc-segment">
                <span class="bc-sep">/</span>
                <span class="bc-item current">{{ article.title }}</span>
              </span>
            </nav>

            <div class="article-content">
              <h1 class="article-title">{{ article.title }}</h1>
              <div class="article-meta">
                <div class="meta-left">
                <span class="meta-item">
                  <el-icon><Calendar /></el-icon>
                  {{ formatDate(article.createTime) }}
                </span>
                  <span class="meta-item">
                  <el-icon><View /></el-icon>
                  {{ article.viewCount || 0 }}
                </span>
                  <span class="meta-item">
                  <el-icon><ChatLineRound /></el-icon>
                  {{ totalComments }}
                </span>
                  <span class="meta-item" v-if="readingStats.words > 0" :title="`约 ${readingStats.words} 字`">
                  <el-icon><Reading /></el-icon>
                  {{ readingStats.minutes }} 分钟阅读
                </span>
                </div>
                <div class="meta-right">
                  <el-button
                      :type="isLiked ? 'danger' : 'default'"
                      :icon="isLiked ? 'StarFilled' : 'Star'"
                      circle
                      @click="handleLike"
                      :loading="likeLoading"
                      :title="isLiked ? '取消点赞' : '点赞'"
                  >
                    {{ likeCount }}
                  </el-button>
                  <el-button
                      :type="isFavorited ? 'warning' : 'default'"
                      :icon="isFavorited ? 'Collection' : 'Star'"
                      circle
                      @click="handleFavorite"
                      :loading="favoriteLoading"
                      :title="isFavorited ? '取消收藏' : '收藏'"
                  >
                  </el-button>
                </div>
              </div>
              <MarkdownViewer :content="article.content" @toc-updated="handleTocUpdated" />
            </div>

            <el-divider />

            <div class="comment-section">
              <h3>评论 ({{ totalComments }})</h3>

              <!-- 发表评论表单 -->
              <el-form :model="commentForm" class="comment-form">
                <el-form-item v-if="!userStore.isLoggedIn">
                  <el-input
                      v-model="commentForm.nickname"
                      placeholder="昵称"
                      style="width: 200px; margin-right: 10px;"
                  />
                  <el-input
                      v-model="commentForm.email"
                      placeholder="邮箱（可选）"
                      style="width: 200px; margin-right: 10px;"
                  />
                </el-form-item>
                <el-form-item v-else>
                  <el-tag type="info">
                    以 {{ userStore.userInfo?.nickname || userStore.userInfo?.username }} 身份评论
                  </el-tag>
                  <el-button
                      type="text"
                      size="small"
                      @click="userStore.logout()"
                      style="margin-left: 10px;"
                  >
                    退出
                  </el-button>
                </el-form-item>
                <el-form-item>
                  <el-input
                      v-model="commentForm.content"
                      type="textarea"
                      :rows="4"
                      placeholder="请输入评论内容"
                  />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" @click="submitComment" :loading="submitting">
                    发表评论
                  </el-button>
                </el-form-item>
              </el-form>

              <!-- 评论列表（树形结构） -->
              <div class="comments-list" v-if="comments.length > 0">
                <CommentItem
                    v-for="comment in comments"
                    :key="comment.id"
                    :comment="comment"
                    :article-id="article.id"
                    @reply="handleReply"
                    @refresh="loadComments"
                />
              </div>
              <el-empty v-else description="暂无评论，快来发表第一条评论吧！" />
            </div>
          </div>

          <!-- 右侧大纲栏 -->
          <div class="article-sidebar-right">
            <el-card shadow="never" class="sidebar-card toc-card" v-if="toc.length > 0">
              <template #header>
                <div class="sidebar-header">
                  <span>大纲</span>
                </div>
              </template>
              <ul class="toc-list">
                <li
                    v-for="item in toc"
                    :key="item.id"
                    :class="['toc-item', `toc-level-${item.level}`, { 'toc-active': item.id === activeTocId }]"
                >
                  <a
                      :href="`#${item.id}`"
                      @click.prevent="scrollToHeading(item.id)"
                      :title="item.text"
                  >
                    {{ item.text }}
                  </a>
                </li>
              </ul>
            </el-card>
          </div>
        </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getArticle, toggleLike, getLikeStatus, toggleFavorite, getFavoriteStatus } from '../api/article'
import { getCommentTree, createComment } from '../api/comment'
import { ElMessage } from 'element-plus'
import { Calendar, View, ChatLineRound, Document, ArrowRight, Plus, ArrowDown, Star, HomeFilled, Loading, Reading, Top } from '@element-plus/icons-vue'
import { useUserStore } from '../store/user'
import { useRouter } from 'vue-router'
import { getCategoryTree } from '../api/category'
import { getArticles } from '../api/article'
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
// 用户点过分类就亮哪个，没点过才退回当前文章所在分类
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
    // 展开当前文章所在的分类
    expandCategoryPath(article.value.categoryId)
  }
})

// 监听路由参数变化，切换文章时重新加载
// 注意：不要在这里把 article 置 null，否则模板的 v-else-if="article" 会卸载整块布局
// 让 loadArticle 拉到新数据后整体替换，过渡更平滑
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
  const count = (commentList) => {
    let total = 0
    for (const comment of commentList) {
      total += 1
      if (comment.children && comment.children.length > 0) {
        total += count(comment.children)
      }
    }
    return total
  }
  return count(comments.value)
})

// 字数 / 预计阅读时长
const readingStats = computed(() => {
  const md = article.value?.content || ''
  if (!md) return { words: 0, minutes: 0 }
  // 去掉代码块、HTML 标签、链接标记，保留可读文字
  const stripped = md
      .replace(/```[\s\S]*?```/g, ' ')
      .replace(/`[^`]*`/g, ' ')
      .replace(/!\[[^\]]*]\([^)]*\)/g, ' ')
      .replace(/\[([^\]]+)]\([^)]*\)/g, '$1')
      .replace(/<[^>]+>/g, ' ')
      .replace(/[#>*_~\-]/g, ' ')
  // 中文字符按字算，英文按词算
  const cn = (stripped.match(/[一-龥]/g) || []).length
  const en = (stripped.match(/[a-zA-Z0-9]+/g) || []).length
  const words = cn + en
  // 中文 ~300 字/分钟，英文 ~220 词/分钟，取一个折中
  const minutes = Math.max(1, Math.round((cn / 300) + (en / 220)))
  return { words, minutes }
})

// 面包屑：根据当前文章 categoryId 在 categoryTree 上反查路径
const breadcrumbs = computed(() => {
  const targetId = article.value?.categoryId
  if (!targetId || categoryTree.value.length === 0) return []
  const findPath = (nodes, id, path) => {
    for (const n of nodes) {
      const next = [...path, { id: n.id, name: n.name }]
      if (n.id === id) return next
      if (n.children && n.children.length > 0) {
        const sub = findPath(n.children, id, next)
        if (sub) return sub
      }
    }
    return null
  }
  return findPath(categoryTree.value, targetId, []) || []
})

const onBreadcrumbClick = (bc) => {
  // 点击分类面包屑：在左侧选中并加载文章列表，等同点左侧分类
  selectCategory({ id: bc.id, name: bc.name })
  // 滚动到顶部，让左侧侧栏可见
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const loadCategoryTree = async () => {
  try {
    const res = await getCategoryTree()
    categoryTree.value = res.data || []
  } catch (error) {
    console.error('加载分类树失败', error)
  }
}

const loadCategoryArticles = async (categoryId) => {
  loadingCategoryArticles.value = true
  try {
    const res = await getArticles({
      current: 1,
      size: 50,
      categoryId: categoryId,
      status: 2
    })
    categoryArticles.value = res.data.records || []
  } catch (error) {
    console.error('加载分类文章失败', error)
    categoryArticles.value = []
  } finally {
    loadingCategoryArticles.value = false
  }
}

// 点击左侧分类：选中并加载该分类下的文章；如果有子分类则同时切换展开状态
const selectCategory = (category) => {
  selectedCategoryId.value = category.id
  loadCategoryArticles(category.id)
  if (category.children && category.children.length > 0) {
    const newSet = new Set(expandedCategories.value)
    if (newSet.has(category.id)) {
      newSet.delete(category.id)
    } else {
      newSet.add(category.id)
    }
    expandedCategories.value = newSet
  }
}


const expandCategoryPath = (categoryId) => {
  // 找到分类路径并展开
  const findPath = (categories, targetId, path = []) => {
    for (const cat of categories) {
      if (cat.id === targetId) {
        return [...path, cat.id]
      }
      if (cat.children && cat.children.length > 0) {
        const found = findPath(cat.children, targetId, [...path, cat.id])
        if (found) return found
      }
    }
    return null
  }

  const path = findPath(categoryTree.value, categoryId)
  if (path) {
    // 重新赋值触发响应式
    const newSet = new Set(expandedCategories.value)
    path.forEach(id => newSet.add(id))
    expandedCategories.value = newSet
  }
}

const goToArticle = (articleId) => {
  router.push(`/article/${articleId}`)
}

const loadArticle = async () => {
  // 只在第一次（还没有文章数据）时显示全屏 loading；
  // 切换文章时让旧内容继续显示，等新数据回来再整体替换，避免布局抖动
  const isInitialLoad = !article.value
  if (isInitialLoad) {
    loading.value = true
  }
  loadError.value = false
  try {
    const res = await getArticle(route.params.id)
    article.value = res.data
    likeCount.value = res.data.likeCount || 0
  } catch (error) {
    if (isInitialLoad) {
      loadError.value = true
    }
    console.error('加载文章失败', error)
  } finally {
    loading.value = false
  }
}

const loadLikeStatus = async () => {
  // 未登录用户不需要加载点赞状态
  if (!userStore.isLoggedIn) {
    return
  }

  try {
    const res = await getLikeStatus(route.params.id)
    isLiked.value = res.data.isLiked || false
    likeCount.value = res.data.likeCount || 0
  } catch (error) {
    // 静默失败，不影响页面显示
    console.debug('加载点赞状态失败（可能未登录）', error)
  }
}

const loadFavoriteStatus = async () => {
  // 未登录用户不需要加载收藏状态
  if (!userStore.isLoggedIn) {
    return
  }

  try {
    const res = await getFavoriteStatus(route.params.id)
    isFavorited.value = res.data.isFavorited || false
  } catch (error) {
    // 静默失败，不影响页面显示
    console.debug('加载收藏状态失败（可能未登录）', error)
  }
}

const handleLike = async () => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }

  likeLoading.value = true
  try {
    const res = await toggleLike(route.params.id)
    isLiked.value = res.data.isLiked
    likeCount.value = res.data.likeCount
    ElMessage.success(isLiked.value ? '点赞成功' : '取消点赞')
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    likeLoading.value = false
  }
}

const handleFavorite = async () => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }

  favoriteLoading.value = true
  try {
    const res = await toggleFavorite(route.params.id)
    isFavorited.value = res.data.isFavorited
    ElMessage.success(isFavorited.value ? '收藏成功' : '取消收藏')
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    favoriteLoading.value = false
  }
}

const loadComments = async () => {
  try {
    const res = await getCommentTree(route.params.id)
    comments.value = res.data || []
  } catch (error) {
    console.error('加载评论失败', error)
    ElMessage.error('加载评论失败')
  }
}

const handleReply = (parentComment) => {
  commentForm.value.parentId = parentComment.id
  commentForm.value.content = `@${parentComment.nickname} `
  document.querySelector('.comment-form')?.scrollIntoView({ behavior: 'smooth' })
}

const submitComment = async () => {
  if (!userStore.isLoggedIn && !commentForm.value.nickname) {
    ElMessage.warning('请填写昵称或先登录')
    return
  }

  if (!commentForm.value.content) {
    ElMessage.warning('请填写评论内容')
    return
  }

  submitting.value = true
  try {
    await createComment({
      articleId: route.params.id,
      ...commentForm.value
    })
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
  } catch (error) {
    ElMessage.error(commentForm.value.parentId ? '回复失败' : '评论失败')
  } finally {
    submitting.value = false
  }
}

const formatDate = (date) => {
  if (!date) return ''
  return new Date(date).toLocaleString('zh-CN')
}

const handleTocUpdated = (tocData) => {
  toc.value = tocData
}

const scrollToHeading = (id) => {
  const element = document.getElementById(id)
  if (element) {
    // 使用 scrollIntoView 兼容所有滚动容器
    const headerHeight = 80
    const elementTop = element.getBoundingClientRect().top + window.pageYOffset - headerHeight
    window.scrollTo({ top: elementTop, behavior: 'smooth' })
    activeTocId.value = id
  }
}

// 监听滚动，更新当前激活的标题
onMounted(() => {
  window.addEventListener('scroll', handleScroll)
})

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll)
})

// 阅读进度 + 回到顶部
const progressPercent = ref(0)
const showBackToTop = ref(false)

const scrollToTop = () => {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const handleScroll = () => {
  // 标题高亮
  const headings = document.querySelectorAll('h1[id], h2[id], h3[id], h4[id], h5[id], h6[id]')
  let current = ''
  for (const heading of headings) {
    const rect = heading.getBoundingClientRect()
    if (rect.top <= 100) {
      current = heading.id
    } else {
      break
    }
  }
  if (current) {
    activeTocId.value = current
  }

  // 阅读进度（基于 documentElement 总高度）
  const scrollTop = window.pageYOffset || document.documentElement.scrollTop || 0
  const total = (document.documentElement.scrollHeight - window.innerHeight) || 1
  const ratio = Math.min(100, Math.max(0, (scrollTop / total) * 100))
  progressPercent.value = ratio

  // 回到顶部按钮
  showBackToTop.value = scrollTop > 400
}
</script>

<style scoped>
.article-detail {
  min-height: 100vh;
  background: #f5f7fa;
}

/* 阅读进度条 */
.reading-progress {
  position: fixed;
  top: 0;
  left: 0;
  height: 3px;
  background: linear-gradient(90deg, #667eea 0%, #764ba2 50%, #f093fb 100%);
  z-index: 200;
  transition: width .15s linear;
  box-shadow: 0 0 8px rgba(102, 126, 234, .35);
}

/* 回到顶部按钮 */
.back-to-top-btn {
  position: fixed;
  right: 32px;
  bottom: 40px;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: 1px solid rgba(102, 126, 234, .25);
  background: rgba(255, 255, 255, .92);
  backdrop-filter: blur(10px);
  color: #667eea;
  font-size: 18px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 18px rgba(0, 0, 0, .12);
  transition: all .25s ease;
  z-index: 150;
}
.back-to-top-btn:hover {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: #fff;
  transform: translateY(-3px);
  box-shadow: 0 8px 24px rgba(102, 126, 234, .35);
  border-color: transparent;
}
.back-to-top-enter-active,
.back-to-top-leave-active {
  transition: opacity .25s ease, transform .25s ease;
}
.back-to-top-enter-from,
.back-to-top-leave-to {
  opacity: 0;
  transform: translateY(8px);
}

/* 主内容区 */
.detail-main {
  padding-top: 0;
}

.detail-header {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  padding: 0;
  height: 64px;
  position: sticky;
  top: 0;
  z-index: 100;
  border-bottom: 1px solid rgba(225, 232, 237, 0.8);
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 100%;
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 24px;
}

.header-left {
  display: flex;
  align-items: center;
}

.logo {
  margin: 0;
  font-size: 22px;
  font-weight: 800;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 50%, #f093fb 100%);
  background-size: 200% 200%;
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  cursor: pointer;
  transition: all 0.3s;
  animation: gradientText 3s ease infinite;
}

@keyframes gradientText {
  0%, 100% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
}

.logo:hover {
  transform: scale(1.05);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-info {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 20px;
  font-size: 14px;
  color: #303133;
  transition: background 0.2s;
}

.user-info:hover {
  background: #f6f8fa;
}

.article-wrapper {
  max-width: 1400px;
  margin: 0 auto;
  padding: 24px;
  position: relative;
  display: flex;
  gap: 24px;
}

.article-sidebar-left {
  width: 240px;
  flex-shrink: 0;
}

.article-content-main {
  flex: 1;
  min-width: 0;
}

.article-sidebar-right {
  width: 260px;
  flex-shrink: 0;
}

.sidebar-card {
  position: sticky;
  top: 80px;
  max-height: calc(100vh - 100px);
  overflow-y: auto;
}

.sidebar-header {
  font-weight: 600;
  font-size: 14px;
  color: #24292e;
}

.knowledge-base-nav {
  padding: 8px 0;
}

.nav-category {
  margin-bottom: 4px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  cursor: pointer;
  border-radius: 4px;
  color: #586069;
  font-size: 14px;
  transition: all 0.2s;
  user-select: none;
}

.nav-item:hover {
  background-color: #f6f8fa;
}

.nav-item.active {
  background-color: #e6f7ff;
  color: #0366d6;
  font-weight: 500;
}

.nav-item.child {
  padding-left: 32px;
  font-size: 13px;
}

.nav-children {
  margin-left: 20px;
}

.nav-item .el-icon.expanded {
  transform: rotate(90deg);
  transition: transform 0.2s;
}

.category-articles {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #e1e4e8;
}

.articles-header {
  font-size: 12px;
  font-weight: 600;
  color: #586069;
  margin-bottom: 8px;
  padding: 0 12px;
}

.article-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  cursor: pointer;
  border-radius: 4px;
  color: #586069;
  font-size: 13px;
  transition: all 0.2s;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.article-item:hover {
  background-color: #f6f8fa;
  color: #0366d6;
}

.article-item.current {
  background-color: #e6f7ff;
  color: #0366d6;
  font-weight: 500;
}

.article-item.empty {
  cursor: default;
  color: #909399;
  font-style: italic;
  font-size: 12px;
}

.article-item.empty:hover {
  background-color: transparent;
}

.article-item span {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.toc-card {
  padding: 0;
}

.toc-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.toc-item {
  margin-bottom: 6px;
  line-height: 1.5;
}

.toc-item a {
  color: #586069;
  text-decoration: none;
  display: block;
  padding: 4px 0;
  transition: color 0.2s;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
}

.toc-item a:hover {
  color: #0366d6;
}

.toc-item.toc-active a {
  color: #0366d6;
  font-weight: 600;
}

.toc-level-1 { padding-left: 0; }
.toc-level-2 { padding-left: 16px; }
.toc-level-3 { padding-left: 32px; }
.toc-level-4 { padding-left: 48px; }
.toc-level-5 { padding-left: 64px; }
.toc-level-6 { padding-left: 80px; }

/* 响应式设计 */
@media (max-width: 1200px) {
  .article-sidebar-left {
    display: none;
  }

  .article-sidebar-right {
    display: none;
  }

  .article-content-main {
    width: 100%;
  }
}

/* 面包屑 */
.article-breadcrumb {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: #6a737d;
  margin-bottom: 12px;
  padding: 0 4px;
}
.article-breadcrumb .bc-segment {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  max-width: 240px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.article-breadcrumb .bc-item {
  color: #586069;
  cursor: pointer;
  text-decoration: none;
  border-radius: 4px;
  padding: 2px 6px;
  transition: all .15s;
  max-width: 240px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.article-breadcrumb .bc-item:hover {
  color: #0366d6;
  background: rgba(3, 102, 214, .08);
}
.article-breadcrumb .bc-item.current {
  color: #24292e;
  font-weight: 500;
  cursor: default;
}
.article-breadcrumb .bc-item.current:hover {
  background: transparent;
  color: #24292e;
}
.article-breadcrumb .bc-sep {
  color: #c9d1d9;
  user-select: none;
}

.article-content {
  background: white;
  border-radius: 8px;
  padding: 40px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
  margin-bottom: 24px;
}

.article-title {
  font-size: 36px;
  font-weight: 600;
  margin-bottom: 24px;
  color: #24292e;
  line-height: 1.25;
}

.article-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 0;
  margin-bottom: 32px;
  border-bottom: 1px solid #e1e4e8;
}

.meta-left {
  display: flex;
  gap: 24px;
  align-items: center;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #586069;
  font-size: 14px;
}

.meta-item .el-icon {
  font-size: 16px;
}

.meta-right {
  display: flex;
  gap: 12px;
}

.comment-section {
  background: white;
  border-radius: 8px;
  padding: 32px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.comment-section h3 {
  margin-bottom: 24px;
  color: #24292e;
  font-size: 20px;
  font-weight: 600;
}

.comment-form {
  background: #f6f8fa;
  padding: 20px;
  border-radius: 6px;
  margin-bottom: 24px;
  border: 1px solid #e1e4e8;
}

.comments-list {
  margin-top: 24px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .article-wrapper {
    padding: 16px;
  }

  .article-content {
    padding: 24px;
  }

  .article-title {
    font-size: 28px;
  }

  .article-meta {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .meta-right {
    width: 100%;
    justify-content: flex-start;
  }
}
</style>























