<template>
  <div class="tag-list">
    <div class="page-header">
      <h2>标签管理</h2>
      <el-button type="primary" :icon="Plus" @click="openCreateDialog">新建标签</el-button>
    </div>

    <!-- 搜索栏 -->
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="filterForm">
        <el-form-item label="标签名称">
          <el-input
            v-model="filterForm.keyword"
            placeholder="搜索标签名称"
            clearable
            style="width: 200px"
            @keyup.enter="loadTags"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadTags">搜索</el-button>
          <el-button @click="resetFilter">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 标签表格 -->
    <el-card shadow="never">
      <el-table :data="tags" style="width: 100%" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="标签名称" min-width="150">
          <template #default="scope">
            <el-tag :color="scope.row.color" :style="scope.row.color ? { color: '#fff' } : {}">
              {{ scope.row.name }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="color" label="颜色" width="120">
          <template #default="scope">
            <div v-if="scope.row.color" class="color-preview">
              <span class="color-dot" :style="{ background: scope.row.color }"></span>
              {{ scope.row.color }}
            </div>
            <span v-else class="text-muted">无</span>
          </template>
        </el-table-column>
        <el-table-column prop="articleCount" label="文章数" width="100">
          <template #default="scope">
            <el-badge :value="scope.row.articleCount || 0" type="info" />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="scope">
            <el-button size="small" :icon="Edit" @click="openEditDialog(scope.row)">编辑</el-button>
            <el-button size="small" type="danger" :icon="Delete" @click="deleteTag(scope.row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-if="total > pageSize"
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="loadTags"
        style="margin-top: 16px; justify-content: flex-end; display: flex;"
      />
    </el-card>

    <!-- 创建/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="editingTag ? '编辑标签' : '新建标签'"
      width="480px"
      @close="resetForm"
    >
      <el-form :model="tagForm" :rules="rules" ref="formRef" label-width="80px">
        <el-form-item label="标签名称" prop="name">
          <el-input v-model="tagForm.name" placeholder="请输入标签名称" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="颜色">
          <div class="color-picker-row">
            <el-color-picker v-model="tagForm.color" show-alpha />
            <el-input v-model="tagForm.color" placeholder="#409eff" style="width: 140px; margin-left: 12px;" />
            <el-button text @click="tagForm.color = ''" style="margin-left: 8px;">清除</el-button>
          </div>
        </el-form-item>
        <el-form-item label="预览">
          <el-tag :color="tagForm.color" :style="tagForm.color ? { color: '#fff' } : {}">
            {{ tagForm.name || '标签预览' }}
          </el-tag>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveTag" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getTags, createTag, updateTag, deleteTag as apiDeleteTag } from '../api/tag'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Edit, Delete } from '@element-plus/icons-vue'

const tags = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editingTag = ref(null)
const formRef = ref(null)
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)

const filterForm = ref({ keyword: '' })
const tagForm = ref({ name: '', color: '' })

const rules = {
  name: [
    { required: true, message: '请输入标签名称', trigger: 'blur' },
    { min: 1, max: 50, message: '长度在 1 到 50 个字符', trigger: 'blur' }
  ]
}

const loadTags = async () => {
  loading.value = true
  try {
    const params = {
      current: currentPage.value,
      size: pageSize.value
    }
    if (filterForm.value.keyword) {
      params.keyword = filterForm.value.keyword
    }
    const res = await getTags(params)
    // 兼容分页和列表两种返回格式
    if (res.data?.records) {
      tags.value = res.data.records
      total.value = res.data.total || 0
    } else {
      tags.value = res.data || []
      total.value = tags.value.length
    }
  } catch (error) {
    ElMessage.error('加载标签失败')
  } finally {
    loading.value = false
  }
}

const resetFilter = () => {
  filterForm.value.keyword = ''
  currentPage.value = 1
  loadTags()
}

const openCreateDialog = () => {
  editingTag.value = null
  tagForm.value = { name: '', color: '' }
  dialogVisible.value = true
}

const openEditDialog = (tag) => {
  editingTag.value = tag
  tagForm.value = { name: tag.name, color: tag.color || '' }
  dialogVisible.value = true
}

const resetForm = () => {
  formRef.value?.resetFields()
  tagForm.value = { name: '', color: '' }
}

const saveTag = async () => {
  try {
    await formRef.value?.validate()
    saving.value = true
    if (editingTag.value) {
      await updateTag(editingTag.value.id, tagForm.value)
      ElMessage.success('标签已更新')
    } else {
      await createTag(tagForm.value)
      ElMessage.success('标签已创建')
    }
    dialogVisible.value = false
    loadTags()
  } catch (error) {
    if (error !== false) ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

const deleteTag = async (id) => {
  try {
    await ElMessageBox.confirm('确定删除该标签吗？删除后不可恢复。', '警告', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning',
      confirmButtonClass: 'el-button--danger'
    })
    await apiDeleteTag(id)
    ElMessage.success('标签已删除')
    loadTags()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

onMounted(() => {
  loadTags()
})
</script>

<style scoped>
.tag-list {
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

.color-preview {
  display: flex;
  align-items: center;
  gap: 8px;
}

.color-dot {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  display: inline-block;
  border: 1px solid rgba(0,0,0,0.1);
}

.text-muted {
  color: #c0c4cc;
}

.color-picker-row {
  display: flex;
  align-items: center;
}
</style>
