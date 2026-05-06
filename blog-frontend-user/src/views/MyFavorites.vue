<template>
  <div class="yq-page">
    <header class="yq-page__header">
      <div class="yq-page__header-inner">
        <div class="yq-page__title-wrap">
          <button class="yq-iconbtn" @click="$router.push('/')" title="返回首页">
            <el-icon><ArrowLeft /></el-icon>
          </button>
          <h1 class="yq-page__title">我的收藏</h1>
          <span class="yq-page__count" v-if="total">共 {{ total }} 篇</span>
        </div>
        <div class="yq-page__user" v-if="userStore.userInfo">
          <span class="yq-page__user-name">
            {{ userStore.userInfo?.nickname || userStore.userInfo?.username }}
          </span>
        </div>
      </div>
    </header>

    <main class="yq-page__main">
      <section class="yq-articles" v-loading="loading">
        <div v-if="!loading && !articles.length" class="yq-empty">
          <p>还没有收藏任何文章</p>
          <button class="yq-btn yq-btn--primary" @click="$router.push('/')">
            去发现文章
          </button>
        </div>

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
            <h2 class="yq-article-row__title">{{ article.title }}</h2>
            <p v-if="article.summary" class="yq-article-row__summary">
              {{ article.summary }}
            </p>
            <div class="yq-article-row__meta-bottom">
              <span>{{ formatDate(article.createTime) }}</span>
              <span><el-icon><View /></el-icon>{{ article.viewCount || 0 }} 阅读</span>
              <span><el-icon><Star /></el-icon>{{ article.likeCount || 0 }} 喜欢</span>
            </div>
          </div>
          <div class="yq-article-row__ops" @click.stop>
            <button
              class="yq-iconbtn yq-iconbtn--danger"
              :disabled="removingId === article.id"
              title="取消收藏"
              @click="removeFavorite(article.id)"
            >
              <el-icon><Delete /></el-icon>
            </button>
          </div>
        </article>

        <div v-if="total > pageSize" class="yq-pagination">
          <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :total="total"
            layout="prev, pager, next"
            background
            @current-change="loadFavorites"
          />
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { getMyFavorites, toggleFavorite } from '../api/article'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Star, View, Delete } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()

const articles = ref([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const removingId = ref(null)

const loadFavorites = async () => {
  loading.value = true
  try {
    const res = await getMyFavorites({
      current: currentPage.value,
      size: pageSize.value
    })
    articles.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    ElMessage.error('加载收藏失败')
  } finally {
    loading.value = false
  }
}

const goToArticle = (id) => {
  router.push(`/article/${id}`)
}

const removeFavorite = async (articleId) => {
  try {
    await ElMessageBox.confirm('确定取消收藏该文章吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    removingId.value = articleId
    await toggleFavorite(articleId)
    ElMessage.success('已取消收藏')
    await loadFavorites()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error('操作失败')
  } finally {
    removingId.value = null
  }
}

const formatDate = (date) => {
  if (!date) return ''
  const d = new Date(date)
  return d.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' })
}

onMounted(() => {
  loadFavorites()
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
.yq-iconbtn--danger:hover {
  background: rgba(245, 63, 63, 0.08);
  color: var(--yq-danger);
}
.yq-iconbtn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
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
  padding: 24px;
}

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
.yq-article-row__meta-bottom span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.yq-article-row__ops {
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
  .yq-article-row__cover { width: 100%; height: 140px; }
}
</style>
