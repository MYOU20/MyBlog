<template>
  <div class="tiptap-wrapper" :class="{ 'is-focused': isFocused }">
    <!-- 顶部工具栏 -->
    <div class="tt-toolbar">
      <div class="tt-group">
        <button class="tt-btn" @click="toggleHeading(1)" :class="{ active: isActive('heading', { level: 1 }) }" title="标题 1">H1</button>
        <button class="tt-btn" @click="toggleHeading(2)" :class="{ active: isActive('heading', { level: 2 }) }" title="标题 2">H2</button>
        <button class="tt-btn" @click="toggleHeading(3)" :class="{ active: isActive('heading', { level: 3 }) }" title="标题 3">H3</button>
      </div>
      <span class="tt-sep" />
      <div class="tt-group">
        <button class="tt-btn" @click="run(c => c.toggleBold())" :class="{ active: isActive('bold') }" title="加粗 (Ctrl+B)"><b>B</b></button>
        <button class="tt-btn" @click="run(c => c.toggleItalic())" :class="{ active: isActive('italic') }" title="斜体 (Ctrl+I)"><i>I</i></button>
        <button class="tt-btn" @click="run(c => c.toggleUnderline())" :class="{ active: isActive('underline') }" title="下划线"><u>U</u></button>
        <button class="tt-btn" @click="run(c => c.toggleStrike())" :class="{ active: isActive('strike') }" title="删除线"><s>S</s></button>
        <button class="tt-btn" @click="run(c => c.toggleHighlight())" :class="{ active: isActive('highlight') }" title="高亮"><span class="hl-mark">H</span></button>
        <button class="tt-btn" @click="run(c => c.toggleCode())" :class="{ active: isActive('code') }" title="行内代码">&lt;/&gt;</button>
      </div>
      <span class="tt-sep" />
      <div class="tt-group">
        <button class="tt-btn" @click="run(c => c.toggleBulletList())" :class="{ active: isActive('bulletList') }" title="无序列表">•</button>
        <button class="tt-btn" @click="run(c => c.toggleOrderedList())" :class="{ active: isActive('orderedList') }" title="有序列表">1.</button>
        <button class="tt-btn" @click="run(c => c.toggleBlockquote())" :class="{ active: isActive('blockquote') }" title="引用">❝</button>
        <button class="tt-btn" @click="run(c => c.toggleCodeBlock())" :class="{ active: isActive('codeBlock') }" title="代码块">{ }</button>
        <button class="tt-btn" @click="run(c => c.setHorizontalRule())" title="分割线">―</button>
      </div>
      <span class="tt-sep" />
      <div class="tt-group">
        <button class="tt-btn" @click="promptLink" :class="{ active: isActive('link') }" title="插入链接">🔗</button>
        <button class="tt-btn" @click="triggerImagePick" title="插入图片">🖼</button>
      </div>
      <span class="tt-sep" />
      <div class="tt-group">
        <button class="tt-btn" @click="run(c => c.undo())" title="撤销 (Ctrl+Z)">↶</button>
        <button class="tt-btn" @click="run(c => c.redo())" title="重做 (Ctrl+Shift+Z)">↷</button>
      </div>

      <div class="tt-toolbar-right">
        <span class="tt-hint">输入 <kbd>/</kbd> 唤出命令面板</span>
        <el-upload
          :http-request="handleMarkdownUploadRequest"
          :show-file-list="false"
          accept=".md,.zip"
          :before-upload="beforeMarkdownUpload"
        >
          <button type="button" class="tt-text-btn">导入 Markdown</button>
        </el-upload>
      </div>
    </div>

    <!-- 隐藏的图片选择器 -->
    <input
      ref="imageInputRef"
      type="file"
      accept="image/*"
      style="display:none"
      @change="onImagePicked"
    />

    <!-- 编辑器主体 -->
    <div class="tt-body" @click="focusEditor">
      <editor-content :editor="editor" class="tt-content" />
    </div>

    <!-- 浮动工具条（选中文字时） -->
    <div
      ref="bubbleMenuRef"
      class="tt-bubble-menu"
      v-show="showBubbleMenu"
      :style="bubbleMenuStyle"
      @mousedown.prevent
    >
      <button class="bm-btn" @click="run(c => c.toggleBold())" :class="{ active: isActive('bold') }"><b>B</b></button>
      <button class="bm-btn" @click="run(c => c.toggleItalic())" :class="{ active: isActive('italic') }"><i>I</i></button>
      <button class="bm-btn" @click="run(c => c.toggleUnderline())" :class="{ active: isActive('underline') }"><u>U</u></button>
      <button class="bm-btn" @click="run(c => c.toggleStrike())" :class="{ active: isActive('strike') }"><s>S</s></button>
      <button class="bm-btn" @click="run(c => c.toggleHighlight())" :class="{ active: isActive('highlight') }"><span class="hl-mark">H</span></button>
      <button class="bm-btn" @click="run(c => c.toggleCode())" :class="{ active: isActive('code') }">&lt;/&gt;</button>
      <span class="bm-sep" />
      <button class="bm-btn" @click="promptLink" :class="{ active: isActive('link') }">🔗</button>
    </div>

    <!-- Slash 命令面板 -->
    <div
      class="tt-slash-menu"
      v-show="showSlashMenu"
      :style="slashMenuStyle"
      @mousedown.prevent
    >
      <div class="slash-header">基础块</div>
      <div
        v-for="(item, idx) in filteredSlashItems"
        :key="item.key"
        class="slash-item"
        :class="{ active: idx === slashIndex }"
        @click="executeSlash(item)"
        @mouseenter="slashIndex = idx"
      >
        <span class="slash-icon">{{ item.icon }}</span>
        <div class="slash-text">
          <div class="slash-title">{{ item.title }}</div>
          <div class="slash-desc">{{ item.desc }}</div>
        </div>
      </div>
      <div v-if="filteredSlashItems.length === 0" class="slash-empty">没有匹配的命令</div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useEditor, EditorContent, VueNodeViewRenderer } from '@tiptap/vue-3'
import StarterKit from '@tiptap/starter-kit'
import CodeBlock from '@tiptap/extension-code-block'
import Underline from '@tiptap/extension-underline'
import Highlight from '@tiptap/extension-highlight'
import Link from '@tiptap/extension-link'
import Image from '@tiptap/extension-image'
import Placeholder from '@tiptap/extension-placeholder'
import { marked } from 'marked'
import TurndownService from 'turndown'
import hljs from 'highlight.js'
import 'highlight.js/styles/github.css'
import { ElMessage, ElMessageBox } from 'element-plus'
import { uploadFile, uploadMarkdown, cleanupTempFiles } from '../api/file'
import CodeBlockView from './CodeBlockView.vue'

// 用 NodeView 包装的代码块：保留 TipTap 原生行为（光标/输入/快捷键），
// 只是在 ProseMirror 视图层多套一个 header（语言选择 + 复制）
const CodeBlockWithUI = CodeBlock.extend({
  addNodeView() {
    return VueNodeViewRenderer(CodeBlockView)
  }
})

const props = defineProps({
  modelValue: { type: String, default: '' },
  placeholder: { type: String, default: '在这里写下你的文字，输入 / 唤出命令面板…' },
  articleId: { type: Number, default: null },
  articleName: { type: String, default: null }
})
const emit = defineEmits(['update:modelValue', 'markdown-uploaded'])

// ========== Markdown ↔ HTML ==========
marked.setOptions({
  gfm: true,
  breaks: true,
  highlight(code, lang) {
    if (lang && hljs.getLanguage(lang)) {
      try { return hljs.highlight(code, { language: lang }).value } catch (e) {}
    }
    return hljs.highlightAuto(code).value
  }
})

const turndown = new TurndownService({
  headingStyle: 'atx',
  codeBlockStyle: 'fenced',
  bulletListMarker: '-',
  emDelimiter: '*'
})
turndown.addRule('underline', {
  filter: ['u'],
  replacement: (content) => `<u>${content}</u>`
})
turndown.addRule('highlight', {
  filter: (node) => node.nodeName === 'MARK',
  replacement: (content) => `==${content}==`
})
turndown.addRule('strikethrough', {
  filter: ['del', 's', 'strike'],
  replacement: (content) => `~~${content}~~`
})

const mdToHtml = (md) => (md ? marked.parse(md) : '')
const htmlToMd = (html) => {
  if (!html) return ''
  // 把 ==文本== 这种自定义高亮先在导入时还原回 <mark>，导出时上面规则会还原
  return turndown.turndown(html).trim()
}

// ========== Editor ==========
const isFocused = ref(false)
let isInternalUpdate = false
const tempFileUrls = ref([])

const editor = useEditor({
  extensions: [
    StarterKit.configure({
      // 关掉 StarterKit 自带的 codeBlock，改用我们带 NodeView 的版本
      codeBlock: false,
      heading: { levels: [1, 2, 3, 4, 5, 6] }
    }),
    CodeBlockWithUI,
    Underline,
    Highlight,
    Link.configure({
      openOnClick: false,
      HTMLAttributes: { rel: 'noopener noreferrer', target: '_blank' }
    }),
    Image.configure({ inline: false, allowBase64: true }),
    Placeholder.configure({
      placeholder: ({ editor: ed }) => {
        if (ed.isEmpty) return props.placeholder
        return ''
      },
      showOnlyWhenEditable: true,
      showOnlyCurrent: false
    })
  ],
  content: mdToHtml(props.modelValue),
  editorProps: {
    attributes: { class: 'tt-prose' },
    handleKeyDown(_view, event) {
      if (showSlashMenu.value) {
        if (event.key === 'ArrowDown') {
          event.preventDefault()
          slashIndex.value = (slashIndex.value + 1) % Math.max(filteredSlashItems.value.length, 1)
          return true
        }
        if (event.key === 'ArrowUp') {
          event.preventDefault()
          const len = filteredSlashItems.value.length
          slashIndex.value = (slashIndex.value - 1 + len) % Math.max(len, 1)
          return true
        }
        if (event.key === 'Enter') {
          event.preventDefault()
          const item = filteredSlashItems.value[slashIndex.value]
          if (item) executeSlash(item)
          return true
        }
        if (event.key === 'Escape') {
          event.preventDefault()
          showSlashMenu.value = false
          return true
        }
      }
      return false
    },
    handlePaste(_view, event) {
      const items = event.clipboardData?.items
      if (!items) return false
      for (const item of items) {
        if (item.type && item.type.startsWith('image/')) {
          const file = item.getAsFile()
          if (file) {
            event.preventDefault()
            uploadAndInsertImage(file)
            return true
          }
        }
      }
      return false
    },
    handleDrop(_view, event) {
      const files = event.dataTransfer?.files
      if (!files || files.length === 0) return false
      let handled = false
      for (const file of files) {
        if (file.type.startsWith('image/')) {
          uploadAndInsertImage(file)
          handled = true
        }
      }
      if (handled) event.preventDefault()
      return handled
    }
  },
  onUpdate({ editor: ed }) {
    isInternalUpdate = true
    const html = ed.getHTML()
    const md = htmlToMd(html)
    emit('update:modelValue', md)
    queueMicrotask(() => { isInternalUpdate = false })
    updateSlashMenu()
    updateBubbleMenu()
  },
  onSelectionUpdate() {
    updateBubbleMenu()
    updateSlashMenu()
  },
  onFocus() { isFocused.value = true },
  onBlur() { isFocused.value = false }
})

// 父组件外部修改 markdown 时同步
watch(() => props.modelValue, (val) => {
  if (isInternalUpdate) return
  const ed = editor.value
  if (!ed) return
  const current = htmlToMd(ed.getHTML())
  if (val !== current) {
    ed.commands.setContent(mdToHtml(val || ''), { emitUpdate: false })
  }
})

const run = (fn) => {
  const ed = editor.value
  if (!ed) return
  fn(ed.chain().focus()).run()
}
const isActive = (name, attrs) => {
  const ed = editor.value
  if (!ed) return false
  return attrs ? ed.isActive(name, attrs) : ed.isActive(name)
}
const toggleHeading = (level) => run(c => c.toggleHeading({ level }))
const focusEditor = () => editor.value?.commands.focus()

// ========== Bubble Menu ==========
const showBubbleMenu = ref(false)
const bubbleMenuStyle = ref({})
const bubbleMenuRef = ref(null)

const updateBubbleMenu = () => {
  const ed = editor.value
  if (!ed) return
  const { state, view } = ed
  const { from, to, empty } = state.selection
  if (empty) {
    showBubbleMenu.value = false
    return
  }
  // 仅当选区有实际文本时显示
  const selectedText = state.doc.textBetween(from, to, '\n')
  if (!selectedText.trim()) {
    showBubbleMenu.value = false
    return
  }
  const start = view.coordsAtPos(from)
  const end = view.coordsAtPos(to)
  const left = (start.left + end.left) / 2
  const top = Math.min(start.top, end.top)
  bubbleMenuStyle.value = {
    position: 'fixed',
    left: `${left}px`,
    top: `${top - 48}px`,
    transform: 'translateX(-50%)',
    zIndex: 1000
  }
  showBubbleMenu.value = true
}

// ========== Slash Menu ==========
const showSlashMenu = ref(false)
const slashMenuStyle = ref({})
const slashQuery = ref('')
const slashIndex = ref(0)
const slashStartPos = ref(0)

const slashItems = [
  { key: 'h1', icon: 'H1', title: '一级标题', desc: '大段落标题', kw: 'h1 heading title 一级标题', cmd: c => c.toggleHeading({ level: 1 }) },
  { key: 'h2', icon: 'H2', title: '二级标题', desc: '中段落标题', kw: 'h2 heading 二级标题', cmd: c => c.toggleHeading({ level: 2 }) },
  { key: 'h3', icon: 'H3', title: '三级标题', desc: '小段落标题', kw: 'h3 heading 三级标题', cmd: c => c.toggleHeading({ level: 3 }) },
  { key: 'p', icon: '¶', title: '正文段落', desc: '普通文本', kw: 'p paragraph 段落 正文', cmd: c => c.setParagraph() },
  { key: 'ul', icon: '•', title: '无序列表', desc: '项目符号列表', kw: 'ul bullet list 无序列表', cmd: c => c.toggleBulletList() },
  { key: 'ol', icon: '1.', title: '有序列表', desc: '编号列表', kw: 'ol ordered list 有序列表 编号', cmd: c => c.toggleOrderedList() },
  { key: 'quote', icon: '❝', title: '引用', desc: '引用块', kw: 'quote blockquote 引用', cmd: c => c.toggleBlockquote() },
  { key: 'code', icon: '{ }', title: '代码块', desc: '多行代码', kw: 'code codeblock 代码块', cmd: c => c.toggleCodeBlock() },
  { key: 'hr', icon: '―', title: '分割线', desc: '水平分隔', kw: 'hr divider 分割线', cmd: c => c.setHorizontalRule() },
  { key: 'image', icon: '🖼', title: '图片', desc: '上传图片', kw: 'image picture 图片', cmd: () => triggerImagePick() }
]

const filteredSlashItems = computed(() => {
  const q = slashQuery.value.trim().toLowerCase()
  if (!q) return slashItems
  return slashItems.filter(it => it.kw.toLowerCase().includes(q) || it.title.includes(q))
})

const updateSlashMenu = () => {
  const ed = editor.value
  if (!ed) return
  const { state, view } = ed
  const { selection } = state
  if (!selection.empty) {
    showSlashMenu.value = false
    return
  }
  const $from = selection.$from
  // 当前块的内容起点
  const blockStart = $from.start($from.depth)
  const cursorPos = $from.pos
  const textBefore = state.doc.textBetween(blockStart, cursorPos, '\n', '\0')
  // 仅当当前块只包含 "/xxx"（行首 / 后跟字母数字/中文）时弹出
  const match = textBefore.match(/^\/([\w一-龥]*)$/)
  if (!match) {
    showSlashMenu.value = false
    return
  }
  slashStartPos.value = blockStart
  slashQuery.value = match[1] || ''
  slashIndex.value = 0
  const coords = view.coordsAtPos(cursorPos)
  slashMenuStyle.value = {
    position: 'fixed',
    left: `${coords.left}px`,
    top: `${coords.bottom + 6}px`,
    zIndex: 1001
  }
  showSlashMenu.value = true
}

const executeSlash = (item) => {
  const ed = editor.value
  if (!ed) return
  // 删除 "/<query>" 前缀
  const from = slashStartPos.value
  const to = ed.state.selection.from
  ed.chain().focus().deleteRange({ from, to }).run()
  showSlashMenu.value = false
  if (item.key === 'image') {
    triggerImagePick()
    return
  }
  item.cmd(ed.chain().focus()).run()
}

// ========== Image Upload ==========
const imageInputRef = ref(null)
const triggerImagePick = () => imageInputRef.value?.click()
const onImagePicked = (e) => {
  const file = e.target.files?.[0]
  if (!file) return
  uploadAndInsertImage(file)
  e.target.value = ''
}
const uploadAndInsertImage = async (file) => {
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('只能上传图片')
    return
  }
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.warning('图片不能超过 10MB')
    return
  }
  try {
    const articleName = props.articleName || `article_${Date.now()}`
    const res = await uploadFile(file, true, props.articleId, articleName)
    if (res.code === 200 && res.data?.url) {
      const url = res.data.url
      if (res.data.isTemporary) tempFileUrls.value.push(url)
      editor.value?.chain().focus().setImage({ src: url, alt: file.name }).run()
    } else {
      ElMessage.error(res.message || '图片上传失败')
    }
  } catch (err) {
    ElMessage.error('图片上传失败')
  }
}

// ========== Link ==========
const promptLink = async () => {
  const ed = editor.value
  if (!ed) return
  const previous = ed.getAttributes('link')?.href || ''
  try {
    const { value } = await ElMessageBox.prompt('输入链接 URL', '插入链接', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputValue: previous,
      inputPattern: /^(https?:\/\/.+|mailto:.+|\/.+)$/,
      inputErrorMessage: '请输入合法的 URL'
    })
    const url = value?.trim()
    if (!url) {
      ed.chain().focus().extendMarkRange('link').unsetLink().run()
      return
    }
    ed.chain().focus().extendMarkRange('link').setLink({ href: url }).run()
  } catch (e) { /* cancelled */ }
}

// ========== Markdown 文件导入 ==========
const beforeMarkdownUpload = (file) => {
  const ok = file.name.toLowerCase().endsWith('.md') || file.name.toLowerCase().endsWith('.zip')
  if (!ok) ElMessage.error('只能上传 .md 或 .zip')
  return ok
}
const handleMarkdownUploadRequest = async ({ file }) => {
  let articleName = file.name.replace(/\.(md|zip)$/i, '')
  try {
    const res = await uploadMarkdown(file, props.articleId, articleName)
    if (res.code === 200 && res.data) {
      const md = res.data.content || ''
      // 收集图片到临时清理列表
      const imgUrls = (md.match(/!\[[^\]]*\]\(([^)]+)\)/g) || [])
        .map(m => m.match(/\(([^)]+)\)/)?.[1])
        .filter(Boolean)
      imgUrls.forEach(u => { if (!tempFileUrls.value.includes(u)) tempFileUrls.value.push(u) })
      // 写入编辑器
      editor.value?.commands.setContent(mdToHtml(md))
      emit('update:modelValue', md)
      emit('markdown-uploaded', res.data)
      ElMessage.success('Markdown 导入成功')
    } else {
      ElMessage.error(res.message || '导入失败')
    }
  } catch (e) {
    ElMessage.error('导入失败')
  }
}

// ========== 滚动/窗口变化时刷新浮层位置 ==========
const onWindowChange = () => {
  if (showBubbleMenu.value) updateBubbleMenu()
  if (showSlashMenu.value) updateSlashMenu()
}
onMounted(() => {
  window.addEventListener('scroll', onWindowChange, true)
  window.addEventListener('resize', onWindowChange)
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', onWindowChange, true)
  window.removeEventListener('resize', onWindowChange)
  // 清理真正未保存的临时文件（useEditor 会自己 destroy 编辑器，这里不要再手动调）
  const toClean = tempFileUrls.value.filter(u => u && u.startsWith('/uploads/temp/'))
  if (toClean.length > 0) {
    cleanupTempFiles(toClean).catch(() => {})
  }
})

// 暴露给父组件用
defineExpose({
  get editor() { return editor.value },
  markFilesAsPermanent() {
    // 文章保存后调用：把已经在内容里出现的图片从临时列表里移除
    const md = htmlToMd(editor.value?.getHTML() || '')
    const used = new Set()
    const re = /!\[[^\]]*\]\(([^)]+)\)/g
    let m
    while ((m = re.exec(md)) !== null) used.add(m[1])
    tempFileUrls.value = tempFileUrls.value.filter(u => !used.has(u))
  }
})
</script>

<style scoped>
.tiptap-wrapper {
  border: 1px solid #e1e4e8;
  border-radius: 8px;
  background: #fff;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: border-color .2s;
}
.tiptap-wrapper.is-focused {
  border-color: #667eea;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, .1);
}

/* 顶部工具栏 */
.tt-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
  padding: 6px 10px;
  background: #fafbfc;
  border-bottom: 1px solid #e1e4e8;
  position: sticky;
  top: 0;
  z-index: 5;
}
.tt-group { display: inline-flex; gap: 2px; }
.tt-sep { width: 1px; height: 20px; background: #e1e4e8; margin: 0 4px; }
.tt-btn {
  min-width: 30px;
  height: 30px;
  padding: 0 8px;
  border: 1px solid transparent;
  background: transparent;
  border-radius: 6px;
  font-size: 13px;
  cursor: pointer;
  color: #586069;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  transition: all .15s;
}
.tt-btn:hover { background: #eef0f3; color: #24292e; }
.tt-btn.active { background: #e6f0ff; color: #0366d6; border-color: rgba(3,102,214,.2); }
.tt-text-btn {
  border: 1px solid #d0d7de;
  background: #fff;
  height: 28px;
  padding: 0 10px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 12px;
  color: #24292e;
}
.tt-text-btn:hover { background: #f6f8fa; }
.hl-mark { background: #fff3a3; padding: 0 3px; border-radius: 2px; }
.tt-toolbar-right {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 12px;
}
.tt-hint { color: #909399; font-size: 12px; }
.tt-hint kbd {
  background: #f6f8fa;
  border: 1px solid #d0d7de;
  border-radius: 3px;
  padding: 0 6px;
  font-family: monospace;
  font-size: 11px;
}

/* 正文 */
.tt-body {
  flex: 1;
  min-height: 480px;
  overflow: auto;
  cursor: text;
  background: #fff;
}
.tt-content { padding: 32px 56px; }

/* ProseMirror 内容样式 */
:deep(.tt-prose) {
  outline: none;
  font-size: 16px;
  line-height: 1.8;
  color: #24292e;
  min-height: 420px;
}
:deep(.tt-prose p) { margin: 0 0 14px; }
:deep(.tt-prose h1),
:deep(.tt-prose h2),
:deep(.tt-prose h3),
:deep(.tt-prose h4),
:deep(.tt-prose h5),
:deep(.tt-prose h6) {
  margin: 28px 0 12px;
  font-weight: 700;
  line-height: 1.3;
  color: #1a1a2e;
}
:deep(.tt-prose h1) { font-size: 2em; border-bottom: 1px solid #eaecef; padding-bottom: 6px; }
:deep(.tt-prose h2) { font-size: 1.5em; border-bottom: 1px solid #eaecef; padding-bottom: 4px; }
:deep(.tt-prose h3) { font-size: 1.25em; }
:deep(.tt-prose ul),
:deep(.tt-prose ol) { padding-left: 1.6em; margin-bottom: 14px; }
:deep(.tt-prose li) { margin: 4px 0; }
:deep(.tt-prose blockquote) {
  border-left: 3px solid #d0d7de;
  padding: 4px 14px;
  color: #586069;
  margin: 14px 0;
  background: #f6f8fa;
  border-radius: 0 6px 6px 0;
}
:deep(.tt-prose code) {
  background: rgba(175, 184, 193, .2);
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 90%;
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
}
:deep(.tt-prose pre) {
  background: #0d1117;
  color: #e6edf3;
  padding: 16px 18px;
  border-radius: 8px;
  overflow-x: auto;
  margin: 14px 0;
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
  font-size: 13.5px;
  line-height: 1.6;
}
:deep(.tt-prose pre code) { background: transparent; padding: 0; color: inherit; }
:deep(.tt-prose hr) {
  border: none;
  border-top: 1px solid #e1e4e8;
  margin: 28px 0;
}
:deep(.tt-prose img) {
  max-width: 100%;
  border-radius: 6px;
  display: block;
  margin: 14px auto;
  box-shadow: 0 2px 12px rgba(0,0,0,.08);
}
:deep(.tt-prose a) { color: #0366d6; text-decoration: underline; text-underline-offset: 2px; }
:deep(.tt-prose mark) { background: #fff3a3; padding: 0 3px; border-radius: 2px; color: inherit; }
:deep(.tt-prose u) { text-decoration: underline; text-underline-offset: 3px; }

/* placeholder */
:deep(.tt-prose p.is-editor-empty:first-child::before) {
  content: attr(data-placeholder);
  float: left;
  color: #b1b6bd;
  pointer-events: none;
  height: 0;
}

/* 浮动选区菜单 */
.tt-bubble-menu {
  display: flex;
  align-items: center;
  background: #1f2328;
  color: #fff;
  border-radius: 8px;
  padding: 4px;
  box-shadow: 0 8px 24px rgba(0,0,0,.18);
  gap: 2px;
}
.bm-btn {
  background: transparent;
  border: none;
  color: #fff;
  width: 30px;
  height: 30px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  cursor: pointer;
  font-size: 13px;
  transition: background .15s;
}
.bm-btn:hover { background: rgba(255,255,255,.12); }
.bm-btn.active { background: #0366d6; }
.bm-sep { width: 1px; height: 18px; background: rgba(255,255,255,.18); margin: 0 4px; }

/* Slash 菜单 */
.tt-slash-menu {
  background: #fff;
  border: 1px solid #e1e4e8;
  border-radius: 10px;
  box-shadow: 0 12px 36px rgba(0,0,0,.12);
  width: 280px;
  padding: 6px;
  max-height: 320px;
  overflow-y: auto;
}
.slash-header {
  font-size: 11px;
  color: #909399;
  padding: 6px 10px 4px;
  text-transform: uppercase;
  letter-spacing: .5px;
}
.slash-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 6px;
  cursor: pointer;
  transition: background .12s;
}
.slash-item.active,
.slash-item:hover { background: #eef0f3; }
.slash-icon {
  width: 28px;
  height: 28px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: #f6f8fa;
  border: 1px solid #e1e4e8;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #24292e;
  flex-shrink: 0;
}
.slash-text { flex: 1; min-width: 0; }
.slash-title { font-size: 13px; font-weight: 600; color: #24292e; }
.slash-desc { font-size: 11px; color: #909399; margin-top: 1px; }
.slash-empty {
  padding: 18px;
  text-align: center;
  color: #909399;
  font-size: 12px;
}
</style>
