<template>
  <div class="comment-list">
    <div class="page-header">
      <h2>评论管理</h2>
    </div>

    <!-- 筛选栏 -->
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="filterForm">
        <el-form-item label="状态">
          <el-select v-model="filterForm.status" placeholder="全部" clearable style="width: 130px">
            <el-option label="待审核" :value="0" />
            <el-option label="已通过" :value="1" />
            <el-option label="已拒绝" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input
            v-model="filterForm.keyword"
            placeholder="搜索评论内容"
            clearable
            style="width: 200px"
            @keyup.enter="loadComments"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadComments">搜索</el-button>
          <el-button @click="resetFilter">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 批量操作 -->
    <div class="batch-actions" v-if="selectedIds.length > 0">
      <el-alert type="info" :closable="false" style="margin-bottom: 12px;">
        <template #default>
          已选择 {{ selectedIds.length }} 条评论
          <el-button size="small" type="success" @click="batchApprove" style="margin-left: 12px;">批量通过</el-button>
          <el-button size="small" type="danger" @click="batchDelete" style="margin-left: 8px;">批量删除</el-button>
        </template>
      </el-alert>
    </div>

    <!-- 评论表格 -->
    <el-card shadow="never">
      <el-table
        :data="comments"
        style="width: 100%"
        v-loading="loading"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" />
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="评论内容" min-width="200">
          <template #default="scope">
            <div class="comment-content-cell">
              <p class="comment-text">{{ scope.row.content }}</p>
              <div class="comment-meta-small">
                <span v-if="scope.row.parentNickname" class="reply-info">
                  回复 @{{ scope.row.parentNickname }}
                </span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="评论者" width="130">
          <template #default="scope">
            <div class="author-cell">
              <el-avatar :size="28" style="margin-right: 6px;">
                {{ (scope.row.nickname || 'U').charAt(0).toUpperCase() }}
              </el-avatar>
              <span>{{ scope.row.nickname }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="所属文章" width="180" show-overflow-tooltip>
          <template #default="scope">
            <el-link type="primary" @click="viewArticle(scope.row.articleId)">
              {{ scope.row.articleTitle || `文章#${scope.row.articleId}` }}
            </el-link>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.status === 0" type="warning" size="small">待审核</el-tag>
            <el-tag v-else-if="scope.row.status === 1" type="success" size="small">已通过</el-tag>
            <el-tag v-else-if="scope.row.status === 2" type="danger" size="small">已拒绝</el-tag>
            <el-tag v-else type="info" size="small">未知</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="评论时间" width="170" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <el-button
              v-if="scope.row.status !== 1"
              size="small"
              type="success"
              @click="approveComment(scope.row.id)"
            >
              通过
            </el-button>
            <el-button
              v-if="scope.row.status !== 2"
              size="small"
              type="warning"
              @click="rejectComment(scope.row.id)"
            >
              拒绝
            </el-button>
            <el-button
              size="small"
              type="danger"
              @click="deleteComment(scope.row.id)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-if="total > pageSize"
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="loadComments"
        style="margin-top: 16px; justify-content: flex-end; display: flex;"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { adminGetComments, adminDeleteComment, adminApproveComment, adminRejectComment } from '../api/comment'
import { ElMessage, ElMessageBox } from 'element-plus'
import { openUserSite } from '../utils/siteUrl'

const router = useRouter()
const comments = ref([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)
const selectedIds = ref([])

const filterForm = ref({
  status: null,
  keyword: ''
})

const loadComments = async () => {
  loading.value = true
  try {
    const params = {
      current: currentPage.value,
      size: pageSize.value
    }
    if (filterForm.value.status !== null && filterForm.value.status !== '') {
      params.status = filterForm.value.status
    }
    if (filterForm.value.keyword) {
      params.keyword = filterForm.value.keyword
    }
    const res = await adminGetComments(params)
    comments.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    ElMessage.error('加载评论失败')
  } finally {
    loading.value = false
  }
}

const resetFilter = () => {
  filterForm.value = { status: null, keyword: '' }
  currentPage.value = 1
  loadComments()
}

const handleSelectionChange = (selection) => {
  selectedIds.value = selection.map(item => item.id)
}

const approveComment = async (id) => {
  try {
    await adminApproveComment(id)
    ElMessage.success('评论已通过')
    loadComments()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const rejectComment = async (id) => {
  try {
    await adminRejectComment(id)
    ElMessage.success('评论已拒绝')
    loadComments()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const deleteComment = async (id) => {
  try {
    await ElMessageBox.confirm('确定删除该评论吗？', '警告', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await adminDeleteComment(id)
    ElMessage.success('评论已删除')
    loadComments()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

const batchApprove = async () => {
  try {
    await ElMessageBox.confirm(`确定批量通过 ${selectedIds.value.length} 条评论吗？`, '确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'info'
    })
    await Promise.all(selectedIds.value.map(id => adminApproveComment(id)))
    ElMessage.success('批量通过成功')
    loadComments()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const batchDelete = async () => {
  try {
    await ElMessageBox.confirm(`确定批量删除 ${selectedIds.value.length} 条评论吗？`, '警告', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await Promise.all(selectedIds.value.map(id => adminDeleteComment(id)))
    ElMessage.success('批量删除成功')
    loadComments()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const viewArticle = (articleId) => {
  openUserSite(`/article/${articleId}`)
}

onMounted(() => {
  loadComments()
})
</script>

<style scoped>
.comment-list {
  padding: 0;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: #303133;
}

.filter-card {
  margin-bottom: 16px;
  border-radius: 8px;
}

.comment-content-cell {
  padding: 4px 0;
}

.comment-text {
  margin: 0 0 4px;
  font-size: 13px;
  color: #303133;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.comment-meta-small {
  font-size: 12px;
  color: #909399;
}

.reply-info {
  color: #409eff;
}

.author-cell {
  display: flex;
  align-items: center;
}
</style>
