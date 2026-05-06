<template>
  <div class="article-list">
    <div class="page-header">
      <h2>文章管理</h2>
      <el-button type="primary" :icon="Plus" @click="openCreateDialog">新建文章</el-button>
    </div>

    <!-- 筛选栏 -->
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="filterForm">
        <el-form-item label="状态">
          <el-select v-model="filterForm.status" placeholder="全部" clearable style="width: 130px">
            <el-option label="草稿" :value="0" />
            <el-option label="待审核" :value="1" />
            <el-option label="已发布" :value="2" />
            <el-option label="已下架" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="审核状态">
          <el-select v-model="filterForm.reviewStatus" placeholder="全部" clearable style="width: 130px">
            <el-option label="无需审核" :value="0" />
            <el-option label="待审核" :value="1" />
            <el-option label="已通过" :value="2" />
            <el-option label="已拒绝" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input
            v-model="filterForm.keyword"
            placeholder="搜索标题"
            clearable
            style="width: 200px"
            @keyup.enter="loadArticles"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadArticles">搜索</el-button>
          <el-button @click="resetFilter">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 文章表格 -->
    <el-card shadow="never">
      <el-table :data="articles" style="width: 100%" v-loading="loading">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip>
          <template #default="scope">
            <el-link type="primary" @click="previewArticle(scope.row.id)">
              {{ scope.row.title }}
            </el-link>
          </template>
        </el-table-column>
        <el-table-column prop="authorName" label="作者" width="110" />
        <el-table-column prop="viewCount" label="浏览" width="80" />
        <el-table-column prop="likeCount" label="点赞" width="80" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.status === 0" type="info" size="small">草稿</el-tag>
            <el-tag v-else-if="scope.row.status === 1" type="warning" size="small">待审核</el-tag>
            <el-tag v-else-if="scope.row.status === 2" type="success" size="small">已发布</el-tag>
            <el-tag v-else-if="scope.row.status === 3" type="danger" size="small">已下架</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reviewStatus" label="审核" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.reviewStatus === 0" type="success" size="small">无需审核</el-tag>
            <el-tag v-else-if="scope.row.reviewStatus === 1" type="warning" size="small">待审核</el-tag>
            <el-tag v-else-if="scope.row.reviewStatus === 2" type="success" size="small">已通过</el-tag>
            <el-tag v-else-if="scope.row.reviewStatus === 3" type="danger" size="small">已拒绝</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="scope">
            <!-- 审核操作 -->
            <template v-if="scope.row.reviewStatus === 1">
              <el-button size="small" type="success" @click="approveArticle(scope.row.id)">通过</el-button>
              <el-button size="small" type="warning" @click="rejectArticle(scope.row.id)">拒绝</el-button>
            </template>
            <!-- 上下架操作 -->
            <el-button
              v-if="scope.row.status === 2"
              size="small"
              type="warning"
              @click="offlineArticle(scope.row.id)"
            >下架</el-button>
            <el-button
              v-if="scope.row.status === 3"
              size="small"
              type="success"
              @click="onlineArticle(scope.row.id)"
            >上架</el-button>
            <el-button size="small" :icon="Edit" @click="editArticle(scope.row)">编辑</el-button>
            <el-button size="small" type="danger" :icon="Delete" @click="deleteArticle(scope.row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-if="total > pageSize"
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="loadArticles"
        style="margin-top: 16px; justify-content: flex-end; display: flex;"
      />
    </el-card>

    <!-- 创建/编辑对话框 -->
    <el-dialog
      v-model="showDialog"
      :title="editingArticle ? '编辑文章' : '新建文章'"
      width="860px"
      :close-on-click-modal="false"
      @close="handleCancel"
    >
      <el-form :model="articleForm" label-width="80px">
        <el-form-item label="标题">
          <el-input v-model="articleForm.title" placeholder="请输入文章标题" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="摘要">
          <el-input v-model="articleForm.summary" type="textarea" :rows="3" placeholder="请输入文章摘要" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="内容">
          <WysiwygMarkdownEditor
            ref="editorRef"
            v-model="articleForm.content"
            @markdown-uploaded="handleMarkdownUploaded"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="articleForm.status">
            <el-radio :label="0">草稿</el-radio>
            <el-radio :label="2">发布</el-radio>
            <el-radio :label="3">下架</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleCancel">取消</el-button>
        <el-button type="primary" @click="saveArticle" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import {
  adminGetArticles,
  adminCreateArticle,
  adminUpdateArticle,
  adminDeleteArticle,
  adminApproveArticle,
  adminRejectArticle,
  adminOfflineArticle,
  adminOnlineArticle
} from '../api/article'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Edit, Delete } from '@element-plus/icons-vue'
import WysiwygMarkdownEditor from '../components/WysiwygMarkdownEditor.vue'
import { openUserSite } from '../utils/siteUrl'

const articles = ref([])
const loading = ref(false)
const saving = ref(false)
const showDialog = ref(false)
const editingArticle = ref(null)
const editorRef = ref(null)
const currentPage = ref(1)
const pageSize = ref(15)
const total = ref(0)

const filterForm = ref({
  status: null,
  reviewStatus: null,
  keyword: ''
})

const articleForm = ref({
  title: '',
  summary: '',
  content: '',
  status: 2
})

const loadArticles = async () => {
  loading.value = true
  try {
    const params = {
      current: currentPage.value,
      size: pageSize.value
    }
    if (filterForm.value.status !== null && filterForm.value.status !== '') {
      params.status = filterForm.value.status
    }
    if (filterForm.value.reviewStatus !== null && filterForm.value.reviewStatus !== '') {
      params.reviewStatus = filterForm.value.reviewStatus
    }
    if (filterForm.value.keyword) {
      params.keyword = filterForm.value.keyword
    }
    const res = await adminGetArticles(params)
    articles.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    ElMessage.error('加载文章失败')
  } finally {
    loading.value = false
  }
}

const resetFilter = () => {
  filterForm.value = { status: null, reviewStatus: null, keyword: '' }
  currentPage.value = 1
  loadArticles()
}

const openCreateDialog = () => {
  editingArticle.value = null
  articleForm.value = { title: '', summary: '', content: '', status: 2 }
  showDialog.value = true
}

const editArticle = (article) => {
  editingArticle.value = article
  articleForm.value = {
    title: article.title,
    summary: article.summary || '',
    content: article.content || '',
    status: article.status
  }
  showDialog.value = true
}

const handleCancel = () => {
  showDialog.value = false
  editingArticle.value = null
  articleForm.value = { title: '', summary: '', content: '', status: 2 }
}

const handleMarkdownUploaded = (data) => {
  if (data.title) articleForm.value.title = data.title
  if (data.content) articleForm.value.content = data.content
}

const saveArticle = async () => {
  if (!articleForm.value.title.trim()) {
    ElMessage.warning('请输入文章标题')
    return
  }
  saving.value = true
  try {
    if (editingArticle.value) {
      await adminUpdateArticle(editingArticle.value.id, articleForm.value)
      ElMessage.success('文章已更新')
    } else {
      await adminCreateArticle(articleForm.value)
      ElMessage.success('文章已创建')
    }
    showDialog.value = false
    loadArticles()
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

const approveArticle = async (id) => {
  try {
    await adminApproveArticle(id)
    ElMessage.success('文章审核通过')
    loadArticles()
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
    loadArticles()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const offlineArticle = async (id) => {
  try {
    await ElMessageBox.confirm('确定下架该文章吗？', '确认', { type: 'warning' })
    await adminOfflineArticle(id)
    ElMessage.success('文章已下架')
    loadArticles()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const onlineArticle = async (id) => {
  try {
    await adminOnlineArticle(id)
    ElMessage.success('文章已上架')
    loadArticles()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const deleteArticle = async (id) => {
  try {
    await ElMessageBox.confirm('确定删除该文章吗？删除后不可恢复。', '警告', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await adminDeleteArticle(id)
    ElMessage.success('文章已删除')
    loadArticles()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

const previewArticle = (id) => {
  openUserSite(`/article/${id}`)
}

onMounted(() => {
  loadArticles()
})
</script>

<style scoped>
.article-list {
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
</style>
