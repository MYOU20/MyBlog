<template>
  <div class="article-editor">
    <el-container>
      <el-header class="editor-header">
        <div class="header-content">
          <h1>{{ isEdit ? '编辑文章' : '新建文章' }}</h1>
          <div class="header-actions">
            <el-button size="small" @click="handleCancel">取消</el-button>
            <el-button size="small" type="primary" @click="saveArticle" :loading="saving">保存</el-button>
          </div>
        </div>
      </el-header>

      <el-main class="editor-main">
        <div class="editor-layout">
          <!-- 左侧：文章信息 -->
          <div class="left-panel">
            <el-card shadow="never" class="info-card">
              <template #header>
                <div class="settings-header">文章信息</div>
              </template>
              <div class="settings-content">
                <div class="setting-item">
                  <label class="setting-label">标题</label>
                  <el-input
                      v-model="articleForm.title"
                      placeholder="请输入文章标题..."
                      maxlength="200"
                      size="small"
                  />
                </div>

                <div class="setting-item">
                  <label class="setting-label">分类</label>
                  <el-cascader
                      v-model="selectedCategoryPath"
                      :options="categoryTree"
                      :props="cascaderProps"
                      placeholder="选择分类"
                      clearable
                      style="width: 100%"
                      size="small"
                      @change="handleCategoryChange"
                  />
                </div>

                <div class="setting-item">
                  <label class="setting-label">标签</label>
                  <el-select
                      v-model="selectedTagIds"
                      multiple
                      filterable
                      allow-create
                      default-first-option
                      placeholder="选择或创建标签"
                      style="width: 100%"
                      size="small"
                      @change="handleTagChange"
                  >
                    <el-option
                        v-for="tag in allTags"
                        :key="tag.id"
                        :label="tag.name"
                        :value="tag.id"
                    >
                      <span style="float: left">{{ tag.name }}</span>
                      <span v-if="tag.color" :style="{ float: 'right', color: tag.color, fontSize: '12px' }">●</span>
                    </el-option>
                  </el-select>
                </div>

                <div class="setting-item">
                  <label class="setting-label">摘要</label>
                  <el-input
                      v-model="articleForm.summary"
                      type="textarea"
                      :rows="4"
                      placeholder="请输入文章摘要（可选）"
                      maxlength="500"
                      show-word-limit
                      size="small"
                  />
                </div>

                <div class="setting-item">
                  <label class="setting-label">封面图片</label>
                  <el-upload
                      :action="uploadFileUrl"
                      :headers="uploadHeaders"
                      :on-success="handleImageUpload"
                      :on-error="handleUploadError"
                      :show-file-list="false"
                      accept="image/*"
                  >
                    <el-button size="small" style="width: 100%;">上传封面</el-button>
                  </el-upload>
                  <div v-if="articleForm.coverImage" style="margin-top: 10px;">
                    <img :src="articleForm.coverImage" style="width: 100%; max-height: 120px; object-fit: cover; border-radius: 4px;" />
                    <el-button type="text" size="small" @click="articleForm.coverImage = ''" style="width: 100%; margin-top: 8px;">删除</el-button>
                  </div>
                </div>

                <div class="setting-item">
                  <label class="setting-label">发布状态</label>
                  <el-radio-group v-model="articleForm.status" size="small">
                    <el-radio :label="0">草稿</el-radio>
                    <el-radio :label="2">发布</el-radio>
                  </el-radio-group>
                  <div style="margin-top: 6px; color: #909399; font-size: 11px; line-height: 1.4;">
                    高级用户发布文章无需审核，普通用户需要管理员审核
                  </div>
                </div>

                <div class="setting-item">
                  <el-upload
                      :action="uploadMarkdownUrl"
                      :headers="uploadHeaders"
                      :on-success="handleMarkdownUpload"
                      :on-error="handleUploadError"
                      :show-file-list="false"
                      accept=".zip,.rar,.7z"
                      :before-upload="beforeMarkdownUpload"
                  >
                    <el-button size="small" type="info" plain style="width: 100%;">
                      <el-icon><Upload /></el-icon>
                      上传 Markdown
                    </el-button>
                  </el-upload>
                </div>
              </div>
            </el-card>
          </div>

          <!-- 中间：编辑器主体 -->
          <div class="editor-area">
            <div class="editor-body">
              <WysiwygEditor
                  ref="wysiwygEditorRef"
                  v-model="articleForm.content"
                  placeholder="开始输入内容..."
              />
            </div>
          </div>

          <!-- 编辑器内置工具栏已包含全部格式化操作，此处不再叠加 -->

        </div>
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createArticle, updateArticle, getArticle } from '../api/article'
import { getCategoryTree, getCategories } from '../api/category'
import { getTags } from '../api/tag'
import { getArticleTags } from '../api/articleTag'
import { uploadMarkdown, uploadFile } from '../api/file'
import { ElMessage } from 'element-plus'
import { Upload } from '@element-plus/icons-vue'
import WysiwygEditor from '../components/WysiwygEditor.vue'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => !!route.params.id)
const saving = ref(false)
const categories = ref([])
const selectedCategoryPath = ref([])
const allTags = ref([])
const selectedTagIds = ref([])
const wysiwygEditorRef = ref(null)

const articleForm = reactive({
  title: '',
  summary: '',
  content: '',
  categoryId: null,
  coverImage: '',
  status: 2 // 默认发布
})

const uploadFileUrl = '/api/files/upload'
const uploadMarkdownUrl = '/api/files/upload-markdown'
const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { Authorization: `Bearer ${token}` } : {}
})

const cascaderProps = {
  value: 'value',
  label: 'label',
  children: 'children',
  checkStrictly: true, // 允许选择任意级别
  emitPath: true // 返回完整路径
}

// 构建分类树（支持多级）
const categoryTree = computed(() => {
  return buildCategoryTree(categories.value, null)
})

const buildCategoryTree = (allCategories, parentId) => {
  const result = []
  for (const cat of allCategories) {
    const catParentId = cat.parentId
    if ((parentId === null && catParentId === null) ||
        (parentId !== null && catParentId !== null && catParentId === parentId)) {
      const node = {
        value: cat.id, // cascader需要value字段
        label: cat.name, // cascader需要label字段
        children: buildCategoryTree(allCategories, cat.id)
      }
      // 如果没有子分类，删除children字段（cascader会显示为叶子节点）
      if (node.children.length === 0) {
        delete node.children
      }
      result.push(node)
    }
  }
  return result
}

const handleCategoryChange = (value) => {
  if (value && value.length > 0) {
    // 取最后一个值作为选中的分类ID
    articleForm.categoryId = value[value.length - 1]
  } else {
    articleForm.categoryId = null
  }
}

const handleTagChange = (value) => {
  // 处理新创建的标签（字符串）
  const newTagNames = value.filter(v => typeof v === 'string')
  const existingTagIds = value.filter(v => typeof v === 'number')

  // 如果有新标签，需要创建它们
  if (newTagNames.length > 0) {
    // 这里可以调用API创建新标签，暂时先保存为字符串
    // 实际应该调用创建标签的API
    selectedTagIds.value = [...existingTagIds, ...newTagNames]
  } else {
    selectedTagIds.value = existingTagIds
  }
}

const loadTags = async () => {
  try {
    const res = await getTags()
    allTags.value = res.data || []
  } catch (error) {
    console.error('加载标签失败', error)
  }
}

const loadArticleTags = async () => {
  if (!isEdit.value) return

  try {
    const res = await getArticleTags(route.params.id)
    if (res.data && res.data.length > 0) {
      selectedTagIds.value = res.data.map(tag => tag.id)
    }
  } catch (error) {
    console.error('加载文章标签失败', error)
  }
}


const beforeMarkdownUpload = (file) => {
  const isValidType = file.type === 'application/zip' ||
      file.type === 'application/x-rar-compressed' ||
      file.type === 'application/x-7z-compressed' ||
      file.name.endsWith('.zip') ||
      file.name.endsWith('.rar') ||
      file.name.endsWith('.7z')

  if (!isValidType) {
    ElMessage.error('只能上传 .zip、.rar 或 .7z 格式的压缩包')
    return false
  }

  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    ElMessage.error('压缩包大小不能超过 10MB')
    return false
  }

  return true
}

const handleMarkdownUpload = async (response) => {
  if (response.code === 200 && response.data) {
    try {
      // 如果返回的是文章内容，直接填充
      if (response.data.content) {
        articleForm.content = response.data.content
        if (response.data.title && !articleForm.title) {
          articleForm.title = response.data.title
        }
        if (response.data.summary && !articleForm.summary) {
          articleForm.summary = response.data.summary
        }
        ElMessage.success('Markdown 文件上传并解析成功')
      } else {
        ElMessage.success('上传成功')
      }
    } catch (error) {
      ElMessage.error('处理上传结果失败')
    }
  } else {
    ElMessage.error(response.message || '上传失败')
  }
}

const handleImageUpload = (response) => {
  if (response.code === 200 && response.data) {
    articleForm.coverImage = response.data.url
    ElMessage.success('封面图片上传成功')
  } else {
    ElMessage.error(response.message || '上传失败')
  }
}

const handleUploadError = (error) => {
  ElMessage.error('文件上传失败：' + (error.message || '未知错误'))
}

const loadArticle = async () => {
  if (!isEdit.value) return

  try {
    const res = await getArticle(route.params.id)
    const article = res.data

    articleForm.title = article.title || ''
    articleForm.summary = article.summary || ''
    articleForm.content = article.content || ''
    articleForm.categoryId = article.categoryId
    articleForm.coverImage = article.coverImage || ''
    articleForm.status = article.status !== null ? article.status : 2

    // 设置分类路径
    if (article.categoryId) {
      selectedCategoryPath.value = findCategoryPath(categories.value, article.categoryId)
    }

    // 加载文章标签
    await loadArticleTags()
  } catch (error) {
    ElMessage.error('加载文章失败')
    router.push('/my/articles')
  }
}

const findCategoryPath = (allCategories, categoryId) => {
  const category = allCategories.find(cat => cat.id === categoryId)
  if (!category) return []

  const path = [categoryId]
  let current = category
  while (current.parentId) {
    path.unshift(current.parentId)
    current = allCategories.find(cat => cat.id === current.parentId)
    if (!current) break
  }
  return path
}

const loadCategories = async () => {
  try {
    const res = await getCategoryTree()
    categories.value = res.data
  } catch (error) {
    console.error('加载分类失败', error)
    // 如果树接口失败，尝试普通接口
    try {
      const res2 = await getCategories()
      categories.value = res2.data
    } catch (e) {
      console.error('加载分类失败', e)
    }
  }
}

onMounted(async () => {
  await loadCategories()
  await loadTags()
  if (isEdit.value) {
    await loadArticle()
  }
})

const saveArticle = async () => {
  if (!articleForm.title) {
    ElMessage.warning('请输入文章标题')
    return
  }

  if (!articleForm.content) {
    ElMessage.warning('请输入文章内容')
    return
  }

  saving.value = true
  try {
    // articleForm.content 已经是Markdown格式（由编辑器自动转换）
    // 准备请求数据，包含文章信息和标签ID列表
    const requestData = {
      article: {
        ...articleForm,
        content: articleForm.content // 确保是Markdown格式
      },
      tagIds: selectedTagIds.value.filter(id => typeof id === 'number') // 只发送已存在的标签ID
    }

    let articleId
    if (isEdit.value) {
      await updateArticle(route.params.id, requestData)
      articleId = route.params.id
      ElMessage.success('文章更新成功')
    } else {
      const res = await createArticle(requestData)
      articleId = res.data?.id
      ElMessage.success('文章创建成功')
    }

    // 如果文章已发布，跳转到文章详情页；否则跳转到文章列表
    // 使用 replace 避免浏览器返回时回到编辑页面
    if (articleForm.status === 2 && articleId) {
      router.replace(`/article/${articleId}`)
    } else {
      router.replace('/my/articles')
    }
  } catch (error) {
    ElMessage.error(isEdit.value ? '更新失败' : '创建失败')
  } finally {
    saving.value = false
  }
}

// 取消编辑
const handleCancel = () => {
  router.push('/my/articles')
}

</script>

<style scoped>
.article-editor {
  min-height: 100vh;
  background: #fafbfc;
  display: flex;
  flex-direction: column;
}

.editor-header {
  height: 60px;
  padding: 0;
  background: #fff;
  border-bottom: 1px solid #e1e4e8;
  flex-shrink: 0;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 100%;
  padding: 0 32px;
  background: #fff;
  max-width: 1600px;
  margin: 0 auto;
  width: 100%;
}

.header-actions {
  display: flex;
  gap: 12px;
}

.header-content h1 {
  margin: 0;
  color: #24292e;
  font-size: 18px;
  font-weight: 600;
}

.editor-main {
  flex: 1;
  padding: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  min-height: 0;
  background: #fafbfc;
}

.editor-layout {
  flex: 1;
  display: flex;
  gap: 0;
  height: 100%;
  max-width: 1600px;
  margin: 0 auto;
  width: 100%;
  overflow: hidden;
}

/* 左侧：文章信息 */
.left-panel {
  width: 280px;
  flex-shrink: 0;
  background: #fafbfc;
  border-right: 1px solid #e1e4e8;
  overflow-y: auto;
  max-height: calc(100vh - 60px);
  padding: 16px;
}

.info-card {
  border: none;
  box-shadow: none;
}

.info-card :deep(.el-card__body) {
  padding: 12px;
}

/* 中间：编辑器区域 */
.editor-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
  min-width: 0;
  overflow: hidden;
}

.editor-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
  padding: 24px 48px;
  background: #fff;
}

.settings-card {
  border: none;
  box-shadow: none;
}

.settings-header {
  font-size: 14px;
  font-weight: 600;
  color: #24292e;
}

.settings-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.setting-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.setting-label {
  font-size: 13px;
  font-weight: 500;
  color: #586069;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .editor-layout {
    flex-direction: column;
  }

  .left-panel,
  .right-panel {
    width: 100%;
    max-height: 300px;
  }

  .left-panel {
    border-right: none;
    border-bottom: 1px solid #e1e4e8;
  }

  .right-panel {
    border-left: none;
    border-top: 1px solid #e1e4e8;
  }

  .editor-body {
    padding: 20px 32px;
  }
}

@media (max-width: 768px) {
  .header-content {
    padding: 0 16px;
  }

  .left-panel,
  .right-panel {
    padding: 12px;
  }

  .editor-body {
    padding: 16px 20px;
  }
}

</style>


