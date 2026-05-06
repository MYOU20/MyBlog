<template>
  <div class="yq-editor-page">
    <!-- 顶部栏 -->
    <header class="yq-editor-header">
      <div class="yq-editor-header__inner">
        <div class="yq-editor-header__left">
          <button class="yq-iconbtn" @click="handleCancel" title="返回">
            <el-icon><ArrowLeft /></el-icon>
          </button>
          <span class="yq-editor-header__title">
            {{ isEdit ? '编辑文章' : '新建文章' }}
          </span>
          <span class="yq-editor-header__status" v-if="autoStatus">
            {{ autoStatus }}
          </span>
        </div>
        <div class="yq-editor-header__right">
          <button class="yq-btn yq-btn--ghost" @click="settingsOpen = !settingsOpen">
            <el-icon><Setting /></el-icon>
            <span>设置</span>
          </button>
          <button
            class="yq-btn yq-btn--primary"
            :disabled="saving"
            @click="saveArticle"
          >
            {{ saving ? '保存中…' : (articleForm.status === 2 ? '发布' : '保存草稿') }}
          </button>
        </div>
      </div>
    </header>

    <!-- 主体 -->
    <main class="yq-editor-main">
      <div class="yq-editor-canvas">
        <!-- 标题输入：直接放在文档顶部，无边框，巨字 -->
        <input
          v-model="articleForm.title"
          class="yq-title-input"
          placeholder="请输入文章标题…"
          maxlength="200"
        />

        <!-- 元信息行：分类/标签/字数 -->
        <div class="yq-editor-meta">
          <span v-if="currentCategoryName" class="yq-editor-meta__chip">
            <el-icon><Folder /></el-icon>
            {{ currentCategoryName }}
          </span>
          <span v-else class="yq-editor-meta__chip is-muted" @click="settingsOpen = true">
            <el-icon><Folder /></el-icon>
            选择分类
          </span>
          <span
            v-for="tag in selectedTagsDisplay"
            :key="tag.id || tag.name"
            class="yq-editor-meta__tag"
          >
            #{{ tag.name }}
          </span>
          <span class="yq-editor-meta__chip is-muted" @click="settingsOpen = true">
            <el-icon><Plus /></el-icon>
            标签
          </span>
          <span class="yq-editor-meta__divider"></span>
          <span class="yq-editor-meta__hint">{{ wordCountLabel }}</span>
        </div>

        <!-- 编辑器主体 -->
        <div class="yq-editor-body">
          <WysiwygEditor
            ref="wysiwygEditorRef"
            v-model="articleForm.content"
            placeholder="开始你的写作。支持 Markdown 语法、斜杠命令、拖拽图片…"
          />
        </div>
      </div>
    </main>

    <!-- 右侧设置抽屉 -->
    <transition name="yq-drawer">
      <aside v-if="settingsOpen" class="yq-drawer">
        <div class="yq-drawer__header">
          <span class="yq-drawer__title">文章设置</span>
          <button class="yq-iconbtn" @click="settingsOpen = false" title="关闭">
            <el-icon><Close /></el-icon>
          </button>
        </div>
        <div class="yq-drawer__body">
          <div class="yq-field">
            <label class="yq-field__label">分类</label>
            <el-cascader
              v-model="selectedCategoryPath"
              :options="categoryTree"
              :props="cascaderProps"
              placeholder="选择分类"
              clearable
              style="width: 100%"
              @change="handleCategoryChange"
            />
          </div>

          <div class="yq-field">
            <label class="yq-field__label">标签</label>
            <el-select
              v-model="selectedTagIds"
              multiple
              filterable
              allow-create
              default-first-option
              placeholder="选择或创建标签"
              style="width: 100%"
              @change="handleTagChange"
            >
              <el-option
                v-for="tag in allTags"
                :key="tag.id"
                :label="tag.name"
                :value="tag.id"
              />
            </el-select>
          </div>

          <div class="yq-field">
            <label class="yq-field__label">摘要</label>
            <el-input
              v-model="articleForm.summary"
              type="textarea"
              :rows="4"
              placeholder="一句话概括你的文章（可选）"
              maxlength="500"
              show-word-limit
            />
          </div>

          <div class="yq-field">
            <label class="yq-field__label">封面</label>
            <div v-if="articleForm.coverImage" class="yq-cover-preview">
              <img :src="articleForm.coverImage" alt="封面" />
              <button class="yq-link" @click="articleForm.coverImage = ''">移除封面</button>
            </div>
            <el-upload
              v-else
              :action="uploadFileUrl"
              :headers="uploadHeaders"
              :on-success="handleImageUpload"
              :on-error="handleUploadError"
              :show-file-list="false"
              accept="image/*"
              class="yq-upload"
            >
              <div class="yq-upload__btn">
                <el-icon><Picture /></el-icon>
                <span>上传封面图</span>
              </div>
            </el-upload>
          </div>

          <div class="yq-field">
            <label class="yq-field__label">发布状态</label>
            <el-radio-group v-model="articleForm.status">
              <el-radio :label="0">草稿</el-radio>
              <el-radio :label="2">发布</el-radio>
            </el-radio-group>
            <p class="yq-field__hint">
              高级用户发布无需审核，普通用户需要管理员审核后才会公开显示
            </p>
          </div>

          <div class="yq-field">
            <label class="yq-field__label">从压缩包导入</label>
            <el-upload
              :action="uploadMarkdownUrl"
              :headers="uploadHeaders"
              :on-success="handleMarkdownUpload"
              :on-error="handleUploadError"
              :show-file-list="false"
              accept=".zip,.rar,.7z"
              :before-upload="beforeMarkdownUpload"
              class="yq-upload"
            >
              <div class="yq-upload__btn">
                <el-icon><Upload /></el-icon>
                <span>上传 Markdown 压缩包</span>
              </div>
            </el-upload>
            <p class="yq-field__hint">支持 .zip / .rar / .7z，10MB 以内</p>
          </div>
        </div>
      </aside>
    </transition>

    <!-- 抽屉遮罩 -->
    <div
      v-if="settingsOpen"
      class="yq-drawer__mask"
      @click="settingsOpen = false"
    ></div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createArticle, updateArticle, getArticle } from '../api/article'
import { getCategoryTree, getCategories } from '../api/category'
import { getTags } from '../api/tag'
import { getArticleTags } from '../api/articleTag'
import { ElMessage } from 'element-plus'
import {
  Upload,
  Setting,
  ArrowLeft,
  Close,
  Folder,
  Plus,
  Picture
} from '@element-plus/icons-vue'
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
const settingsOpen = ref(false)

const articleForm = reactive({
  title: '',
  summary: '',
  content: '',
  categoryId: null,
  coverImage: '',
  status: 2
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
  checkStrictly: true,
  emitPath: true
}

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
        value: cat.id,
        label: cat.name,
        children: buildCategoryTree(allCategories, cat.id)
      }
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
    articleForm.categoryId = value[value.length - 1]
  } else {
    articleForm.categoryId = null
  }
}

const handleTagChange = (value) => {
  const newTagNames = value.filter(v => typeof v === 'string')
  const existingTagIds = value.filter(v => typeof v === 'number')
  if (newTagNames.length > 0) {
    selectedTagIds.value = [...existingTagIds, ...newTagNames]
  } else {
    selectedTagIds.value = existingTagIds
  }
}

const currentCategoryName = computed(() => {
  if (!articleForm.categoryId) return ''
  const cat = categories.value.find(c => c.id === articleForm.categoryId)
  return cat?.name || ''
})

const selectedTagsDisplay = computed(() => {
  return (selectedTagIds.value || []).map(v => {
    if (typeof v === 'number') {
      const t = allTags.value.find(x => x.id === v)
      return t || { id: v, name: '标签' }
    }
    return { id: null, name: String(v) }
  })
})

const wordCountLabel = computed(() => {
  const txt = articleForm.content || ''
  const cn = (txt.match(/[一-龥]/g) || []).length
  const en = (txt.match(/[A-Za-z0-9]+/g) || []).length
  const total = cn + en
  if (!total) return '尚未开始书写'
  const minutes = Math.max(1, Math.round(total / 300))
  return `${total} 字 · 约 ${minutes} 分钟阅读`
})

const autoStatus = computed(() => {
  if (saving.value) return '保存中…'
  return ''
})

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
    if (article.categoryId) {
      selectedCategoryPath.value = findCategoryPath(categories.value, article.categoryId)
    }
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
    categories.value = res.data || []
  } catch (error) {
    console.error('加载分类失败', error)
    try {
      const res2 = await getCategories()
      categories.value = res2.data || []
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
    const requestData = {
      article: {
        ...articleForm,
        content: articleForm.content
      },
      tagIds: selectedTagIds.value.filter(id => typeof id === 'number')
    }
    let articleId
    if (isEdit.value) {
      await updateArticle(route.params.id, requestData)
      articleId = route.params.id
      ElMessage.success(articleForm.status === 2 ? '文章已发布' : '草稿已保存')
    } else {
      const res = await createArticle(requestData)
      articleId = res.data?.id
      ElMessage.success(articleForm.status === 2 ? '文章已发布' : '草稿已保存')
    }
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

const handleCancel = () => {
  router.push('/my/articles')
}
</script>

<style scoped>
.yq-editor-page {
  min-height: 100vh;
  background: var(--yq-bg-page);
  display: flex;
  flex-direction: column;
  font-family: var(--yq-font-sans);
  color: var(--yq-text-primary);
}

/* 顶部栏 */
.yq-editor-header {
  position: sticky;
  top: 0;
  z-index: 50;
  height: var(--yq-header-height);
  background: var(--yq-bg-page);
  border-bottom: 1px solid var(--yq-border-soft);
}

.yq-editor-header__inner {
  height: 100%;
  max-width: var(--yq-page-max);
  margin: 0 auto;
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.yq-editor-header__left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.yq-editor-header__title {
  font-size: var(--yq-fs-md);
  font-weight: 600;
  color: var(--yq-text-title);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-editor-header__status {
  font-size: var(--yq-fs-xs);
  color: var(--yq-text-tertiary);
}

.yq-editor-header__right {
  display: flex;
  align-items: center;
  gap: 8px;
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
  transition: background 0.15s ease;
}
.yq-iconbtn:hover {
  background: var(--yq-fill-hover);
  color: var(--yq-text-primary);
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
  display: inline-flex;
  align-items: center;
  gap: 6px;
  transition: all 0.15s ease;
}
.yq-btn:hover {
  background: var(--yq-fill-hover);
  border-color: var(--yq-border-base);
}
.yq-btn--ghost {
  border-color: transparent;
  background: transparent;
  color: var(--yq-text-secondary);
}
.yq-btn--ghost:hover {
  background: var(--yq-fill-hover);
  border-color: transparent;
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
.yq-btn--primary:disabled {
  background: var(--yq-fill-active);
  border-color: var(--yq-fill-active);
  cursor: not-allowed;
}

/* 主区 */
.yq-editor-main {
  flex: 1;
  padding: 32px 24px 96px;
  overflow-y: auto;
}

.yq-editor-canvas {
  max-width: 880px;
  margin: 0 auto;
}

.yq-title-input {
  width: 100%;
  border: none;
  outline: none;
  background: transparent;
  font-family: inherit;
  font-size: 32px;
  font-weight: 700;
  line-height: 1.4;
  color: var(--yq-text-title);
  letter-spacing: var(--yq-tracking-cn);
  padding: 0;
}
.yq-title-input::placeholder {
  color: var(--yq-text-tertiary);
  font-weight: 600;
}

/* 元信息行 */
.yq-editor-meta {
  margin-top: 14px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-secondary);
  padding-bottom: 18px;
  border-bottom: 1px solid var(--yq-border-soft);
}

.yq-editor-meta__chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border-radius: var(--yq-radius-md);
  background: var(--yq-bg-canvas);
  color: var(--yq-text-secondary);
  cursor: pointer;
  transition: all 0.15s ease;
}
.yq-editor-meta__chip:hover {
  background: var(--yq-fill-hover);
  color: var(--yq-text-primary);
}
.yq-editor-meta__chip.is-muted {
  color: var(--yq-text-tertiary);
  background: transparent;
  border: 1px dashed var(--yq-border-soft);
}
.yq-editor-meta__chip.is-muted:hover {
  border-color: var(--yq-brand);
  color: var(--yq-brand);
  background: transparent;
}

.yq-editor-meta__tag {
  display: inline-flex;
  align-items: center;
  padding: 4px 10px;
  font-size: var(--yq-fs-xs);
  color: var(--yq-brand);
  background: var(--yq-brand-soft);
  border-radius: var(--yq-radius-md);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-editor-meta__divider {
  flex: 1;
}

.yq-editor-meta__hint {
  font-size: var(--yq-fs-xs);
  color: var(--yq-text-tertiary);
}

/* 编辑器容器 */
.yq-editor-body {
  margin-top: 24px;
  background: var(--yq-bg-page);
}

/* 让 Wysiwyg 编辑器内部的样式贴近文章正文 */
.yq-editor-body :deep(.editor-content),
.yq-editor-body :deep(.ProseMirror) {
  font-family: var(--yq-font-sans);
  font-size: var(--yq-fs-lg);
  line-height: var(--yq-lh-reading);
  letter-spacing: var(--yq-tracking-cn);
  color: var(--yq-text-primary);
}

.yq-editor-body :deep(.ProseMirror) {
  min-height: 60vh;
  outline: none;
  padding: 0;
}

.yq-editor-body :deep(.ProseMirror p) {
  margin: 0 0 var(--yq-fs-md);
}

.yq-editor-body :deep(.ProseMirror h1),
.yq-editor-body :deep(.ProseMirror h2),
.yq-editor-body :deep(.ProseMirror h3),
.yq-editor-body :deep(.ProseMirror h4) {
  color: var(--yq-text-title);
  font-weight: 700;
  letter-spacing: var(--yq-tracking-cn);
  margin: 1.6em 0 0.6em;
}

.yq-editor-body :deep(.ProseMirror blockquote) {
  border-left: 3px solid var(--yq-brand);
  background: var(--yq-brand-soft);
  padding: 12px 16px;
  margin: 1.2em 0;
  color: var(--yq-text-secondary);
  border-radius: 0 var(--yq-radius-md) var(--yq-radius-md) 0;
}

.yq-editor-body :deep(.ProseMirror code) {
  background: var(--yq-fill-hover);
  color: #c7254e;
  padding: 2px 6px;
  border-radius: 4px;
  font-family: var(--yq-font-mono);
  font-size: 0.92em;
}

.yq-editor-body :deep(.ProseMirror pre) {
  background: #1f2329;
  color: #e6e8eb;
  padding: 16px 18px;
  border-radius: var(--yq-radius-md);
  overflow-x: auto;
  font-family: var(--yq-font-mono);
  font-size: 14px;
  line-height: 1.6;
  margin: 1.2em 0;
}

.yq-editor-body :deep(.ProseMirror pre code) {
  background: transparent;
  color: inherit;
  padding: 0;
}

.yq-editor-body :deep(.ProseMirror ul),
.yq-editor-body :deep(.ProseMirror ol) {
  padding-left: 1.6em;
  margin: 0 0 var(--yq-fs-md);
}

.yq-editor-body :deep(.ProseMirror li) {
  margin: 0.3em 0;
}

.yq-editor-body :deep(.ProseMirror p.is-editor-empty:first-child::before) {
  content: attr(data-placeholder);
  color: var(--yq-text-tertiary);
  pointer-events: none;
  height: 0;
  float: left;
}

/* 抽屉 */
.yq-drawer {
  position: fixed;
  top: 0;
  right: 0;
  bottom: 0;
  width: 360px;
  z-index: 60;
  background: var(--yq-bg-page);
  border-left: 1px solid var(--yq-border-soft);
  box-shadow: -4px 0 16px rgba(15, 23, 42, 0.08);
  display: flex;
  flex-direction: column;
}

.yq-drawer__header {
  height: var(--yq-header-height);
  padding: 0 16px 0 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--yq-border-soft);
}

.yq-drawer__title {
  font-size: var(--yq-fs-md);
  font-weight: 600;
  color: var(--yq-text-title);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-drawer__body {
  flex: 1;
  overflow-y: auto;
  padding: 24px 20px 40px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.yq-drawer__mask {
  position: fixed;
  inset: 0;
  z-index: 55;
  background: rgba(15, 23, 42, 0.18);
}

.yq-drawer-enter-active,
.yq-drawer-leave-active {
  transition: transform 0.2s ease;
}
.yq-drawer-enter-from,
.yq-drawer-leave-to {
  transform: translateX(100%);
}

/* 表单字段 */
.yq-field {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.yq-field__label {
  font-size: var(--yq-fs-sm);
  font-weight: 500;
  color: var(--yq-text-secondary);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-field__hint {
  margin: 4px 0 0;
  font-size: var(--yq-fs-xs);
  color: var(--yq-text-tertiary);
  line-height: 1.6;
}

/* 上传按钮 */
.yq-upload :deep(.el-upload) {
  width: 100%;
}
.yq-upload__btn {
  width: 100%;
  height: 36px;
  border: 1px dashed var(--yq-border-base);
  border-radius: var(--yq-radius-md);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: var(--yq-text-secondary);
  font-size: var(--yq-fs-sm);
  background: var(--yq-bg-canvas);
  transition: all 0.15s ease;
}
.yq-upload__btn:hover {
  border-color: var(--yq-brand);
  color: var(--yq-brand);
  background: var(--yq-brand-soft);
}

.yq-cover-preview {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.yq-cover-preview img {
  width: 100%;
  max-height: 140px;
  object-fit: cover;
  border-radius: var(--yq-radius-md);
  border: 1px solid var(--yq-border-soft);
}

.yq-link {
  align-self: flex-start;
  background: none;
  border: none;
  color: var(--yq-text-tertiary);
  font-size: var(--yq-fs-xs);
  cursor: pointer;
  padding: 0;
}
.yq-link:hover {
  color: var(--yq-brand);
}

/* 响应式 */
@media (max-width: 768px) {
  .yq-editor-header__inner {
    padding: 0 12px;
  }
  .yq-editor-main {
    padding: 16px 12px 80px;
  }
  .yq-title-input {
    font-size: 24px;
  }
  .yq-drawer {
    width: 100%;
  }
}
</style>
