<template>
  <div class="my-favorites">
    <el-container>
      <el-header class="page-header">
        <div class="header-content">
          <div class="header-left">
            <el-button :icon="ArrowLeft" @click="$router.push('/')" circle />
            <h1>我的收藏</h1>
          </div>
          <div class="header-right">
            <span class="user-info" v-if="userStore.userInfo">
              <el-avatar :size="32">
                {{ (userStore.userInfo?.nickname || userStore.userInfo?.username || 'U').charAt(0).toUpperCase() }}
              </el-avatar>
              {{ userStore.userInfo?.nickname || userStore.userInfo?.username }}
            </span>
          </div>
        </div>
      </el-header>

      <el-main>
        <div class="favorites-container">
          <div class="page-title-bar">
            <div class="title-info">
              <el-icon class="title-icon"><Star /></el-icon>
              <span>收藏的文章</span>
              <el-tag type="info" size="small" style="margin-left: 8px;">共 {{ total }} 篇</el-tag>
            </div>
          </div>

          <div v-loading="loading" class="article-list">
            <div
              v-for="article in articles"
              :key="article.id"
              class="article-card"
              @click="goToArticle(article.id)"
            >
              <div class="article-cover" v-if="article.coverImage">
                <img :src="article.coverImage" :alt="article.title" />
              </div>
              <div class="article-info">
                <h3 class="article-title">{{ article.title }}</h3>
                <p class="article-summary">{{ article.summary || '暂无摘要' }}</p>
                <div class="article-meta">
                  <span class="meta-item">
                    <el-icon><Calendar /></el-icon>
                    {{ formatDate(article.createTime) }}
                  </span>
                  <span class="meta-item">
                    <el-icon><View /></el-icon>
                    {{ article.viewCount || 0 }} 浏览
                  </span>
                  <span class="meta-item">
                    <el-icon><Star /></el-icon>
                    {{ article.likeCount || 0 }} 点赞
                  </span>
                  <el-tag v-if="article.categoryName" size="small" type="info">
                    {{ article.categoryName }}
                  </el-tag>
                </div>
              </div>
              <div class="article-actions">
                <el-button
                  type="danger"
                  size="small"
                  :icon="Delete"
                  @click.stop="removeFavorite(article.id)"
                  :loading="removingId === article.id"
                >
                  取消收藏
                </el-button>
              </div>
            </div>

            <el-empty
              v-if="!loading && articles.length === 0"
              description="暂无收藏文章"
            >
              <el-button type="primary" @click="$router.push('/')">去发现文章</el-button>
            </el-empty>
          </div>

          <el-pagination
            v-if="total > pageSize"
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :total="total"
            layout="prev, pager, next"
            @current-change="loadFavorites"
            class="pagination"
          />
        </div>
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { getMyFavorites, toggleFavorite } from '../api/article'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Star, Calendar, View, Delete } from '@element-plus/icons-vue'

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
    articles.value = res.data.records || []
    total.value = res.data.total || 0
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
    if (error !== 'cancel') {
      ElMessage.error('操作失败')
    }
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
.my-favorites {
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

.favorites-container {
  max-width: 900px;
  margin: 0 auto;
  padding: 32px 24px;
}

.page-title-bar {
  display: flex;
  align-items: center;
  margin-bottom: 24px;
}

.title-info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.title-icon {
  color: #e6a23c;
  font-size: 20px;
}

.article-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.article-card {
  display: flex;
  align-items: center;
  gap: 16px;
  background: white;
  border-radius: 12px;
  padding: 20px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  border: 1px solid #f0f0f0;
}

.article-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  border-color: #409eff;
}

.article-cover {
  width: 120px;
  height: 80px;
  flex-shrink: 0;
  border-radius: 8px;
  overflow: hidden;
}

.article-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.article-info {
  flex: 1;
  min-width: 0;
}

.article-title {
  margin: 0 0 8px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.article-summary {
  margin: 0 0 12px;
  font-size: 13px;
  color: #909399;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.article-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #909399;
}

.article-actions {
  flex-shrink: 0;
}

.pagination {
  margin-top: 32px;
  display: flex;
  justify-content: center;
}
</style>
