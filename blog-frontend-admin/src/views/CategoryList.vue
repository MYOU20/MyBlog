<template>
  <div class="category-list">
    <div class="toolbar">
      <el-button type="primary" @click="showDialog = true">新建分类</el-button>
    </div>
    
    <el-table :data="categories" style="width: 100%">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="description" label="描述" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'info'">
            {{ scope.row.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="scope">
          <el-button size="small" @click="editCategory(scope.row)">编辑</el-button>
          <el-button size="small" type="danger" @click="deleteCategory(scope.row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <el-dialog v-model="showDialog" :title="editingCategory ? '编辑分类' : '新建分类'" width="500px">
      <el-form :model="categoryForm" label-width="80px">
        <el-form-item label="名称">
          <el-input v-model="categoryForm.name" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="categoryForm.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" @click="saveCategory">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { 
  adminGetCategories, 
  adminCreateCategory, 
  adminUpdateCategory, 
  adminDeleteCategory 
} from '../api/category'
import { ElMessage, ElMessageBox } from 'element-plus'

const categories = ref([])
const showDialog = ref(false)
const editingCategory = ref(null)
const categoryForm = ref({
  name: '',
  description: ''
})

const loadCategories = async () => {
  try {
    const res = await adminGetCategories()
    categories.value = res.data
  } catch (error) {
    ElMessage.error('加载分类失败')
  }
}

const editCategory = (category) => {
  editingCategory.value = category
  categoryForm.value = {
    name: category.name,
    description: category.description
  }
  showDialog.value = true
}

const saveCategory = async () => {
  try {
    if (editingCategory.value) {
      await adminUpdateCategory(editingCategory.value.id, categoryForm.value)
      ElMessage.success('更新成功')
    } else {
      await adminCreateCategory(categoryForm.value)
      ElMessage.success('创建成功')
    }
    showDialog.value = false
    editingCategory.value = null
    categoryForm.value = { name: '', description: '' }
    loadCategories()
  } catch (error) {
    ElMessage.error('保存失败')
  }
}

const deleteCategory = async (id) => {
  try {
    await ElMessageBox.confirm('确定要删除这个分类吗？', '提示', {
      type: 'warning'
    })
    await adminDeleteCategory(id)
    ElMessage.success('删除成功')
    loadCategories()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

onMounted(() => {
  loadCategories()
})
</script>

<style scoped>
.toolbar {
  margin-bottom: 20px;
}
</style>
