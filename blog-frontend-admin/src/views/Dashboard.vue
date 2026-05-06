<template>
  <div class="dashboard">
    <div class="page-header">
      <h2>数据概览</h2>
      <el-button :icon="Refresh" @click="loadData" :loading="loading">刷新</el-button>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stat-cards">
      <el-col :span="6">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon articles">
              <el-icon size="32"><Document /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.totalArticles || 0 }}</div>
              <div class="stat-label">文章总数</div>
            </div>
          </div>
          <div class="stat-footer">
            <span class="stat-sub">已发布 {{ stats.publishedArticles || 0 }} 篇</span>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon views">
              <el-icon size="32"><View /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.todayPV || 0 }}</div>
              <div class="stat-label">今日浏览量(PV)</div>
            </div>
          </div>
          <div class="stat-footer">
            <span class="stat-sub">今日独立访客(UV) {{ stats.todayUV || 0 }}</span>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon comments">
              <el-icon size="32"><ChatLineRound /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.totalComments || 0 }}</div>
              <div class="stat-label">评论总数</div>
            </div>
          </div>
          <div class="stat-footer">
            <span class="stat-sub">待审核 {{ stats.pendingComments || 0 }} 条</span>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon pending">
              <el-icon size="32"><Clock /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.pendingArticles || 0 }}</div>
              <div class="stat-label">待审核文章</div>
            </div>
          </div>
          <div class="stat-footer">
            <span class="stat-sub" :class="{ 'has-pending': stats.pendingArticles > 0 }">
              {{ stats.pendingArticles > 0 ? '需要处理' : '暂无待审核' }}
            </span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 待审核文章 -->
    <el-card class="section-card" shadow="never" v-if="pendingArticles.length > 0">
      <template #header>
        <div class="section-header">
          <span>
            <el-icon><Clock /></el-icon>
            待审核文章
          </span>
          <el-button type="primary" size="small" @click="$router.push('/articles?status=1')">
            查看全部
          </el-button>
        </div>
      </template>
      <el-table :data="pendingArticles" style="width: 100%">
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="authorName" label="作者" width="120" />
        <el-table-column prop="createTime" label="提交时间" width="180" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="scope">
            <el-button size="small" type="success" @click="approveArticle(scope.row.id)">通过</el-button>
            <el-button size="small" type="danger" @click="rejectArticle(scope.row.id)">拒绝</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 最新文章 -->
    <el-card class="section-card" shadow="never">
      <template #header>
        <div class="section-header">
          <span>
            <el-icon><Document /></el-icon>
            最新文章
          </span>
          <el-button type="primary" size="small" @click="$router.push('/articles')">
            查看全部
          </el-button>
        </div>
      </template>
      <el-table :data="recentArticles" style="width: 100%" v-loading="loading">
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="authorName" label="作者" width="120" />
        <el-table-column prop="viewCount" label="浏览量" width="100" />
        <el-table-column prop="likeCount" label="点赞数" width="100" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.status === 0" type="info" size="small">草稿</el-tag>
            <el-tag v-else-if="scope.row.status === 1" type="warning" size="small">待审核</el-tag>
            <el-tag v-else-if="scope.row.status === 2" type="success" size="small">已发布</el-tag>
            <el-tag v-else-if="scope.row.status === 3" type="danger" size="small">已下架</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { adminGetArticles, adminApproveArticle, adminRejectArticle } from '../api/article'
import { getTodayStatistics } from '../api/statistics'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, View, ChatLineRound, Clock, Refresh } from '@element-plus/icons-vue'

const router = useRouter()
const loading = ref(false)
const stats = ref({})
const recentArticles = ref([])
const pendingArticles = ref([])

const loadData = async () => {
  loading.value = true
  try {
    const [todayStatsRes, articlesRes, pendingRes] = await Promise.all([
      getTodayStatistics(),
      adminGetArticles({ current: 1, size: 10, sortBy: 'createTime' }),
      adminGetArticles({ current: 1, size: 5, reviewStatus: 1 })
    ])
    const todayStats = todayStatsRes.data || {}
    const allRecords = articlesRes.data?.records || []
    recentArticles.value = allRecords
    pendingArticles.value = pendingRes.data?.records || []
    stats.value = {
      todayPV: todayStats.pv ?? todayStats.todayPV ?? 0,
      todayUV: todayStats.uv ?? todayStats.todayUV ?? 0,
      totalArticles: articlesRes.data?.total || 0,
      publishedArticles: allRecords.filter(a => a.status === 2).length,
      pendingArticles: pendingRes.data?.total || 0,
      totalComments: todayStats.totalComments ?? 0,
      pendingComments: todayStats.pendingComments ?? 0
    }
  } catch (error) {
    console.error('加载数据失败', error)
  } finally {
    loading.value = false
  }
}

const approveArticle = async (id) => {
  try {
    await adminApproveArticle(id)
    ElMessage.success('审核通过')
    loadData()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const rejectArticle = async (id) => {
  try {
    const { value: comment } = await ElMessageBox.prompt('请输入拒绝原因', '拒绝审核', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPlaceholder: '请输入拒绝原因（可选）'
    })
    await adminRejectArticle(id, comment)
    ElMessage.success('已拒绝')
    loadData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.dashboard {
  padding: 0;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-header h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: #303133;
}

.stat-cards {
  margin-bottom: 24px;
}

.stat-card {
  border-radius: 12px;
  overflow: hidden;
  transition: transform 0.2s;
}

.stat-card:hover {
  transform: translateY(-2px);
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 4px 0;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  flex-shrink: 0;
}

.stat-icon.articles { background: linear-gradient(135deg, #667eea, #764ba2); }
.stat-icon.views { background: linear-gradient(135deg, #f093fb, #f5576c); }
.stat-icon.comments { background: linear-gradient(135deg, #4facfe, #00f2fe); }
.stat-icon.pending { background: linear-gradient(135deg, #43e97b, #38f9d7); }

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #303133;
  line-height: 1.2;
}

.stat-label {
  font-size: 13px;
  color: #909399;
  margin-top: 4px;
}

.stat-footer {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #f0f0f0;
}

.stat-sub {
  font-size: 12px;
  color: #909399;
}

.stat-sub.has-pending {
  color: #e6a23c;
  font-weight: 600;
}

.section-card {
  margin-bottom: 24px;
  border-radius: 12px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.section-header span {
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>
