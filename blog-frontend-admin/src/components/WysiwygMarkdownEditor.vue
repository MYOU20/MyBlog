<template>
  <div class="wysiwyg-markdown-editor">
    <div class="editor-toolbar">
      <el-button-group>
        <el-dropdown @command="setHeading">
          <el-button size="small">
            标题 <i class="el-icon-arrow-down"></i>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="h1">标题 1</el-dropdown-item>
              <el-dropdown-item command="h2">标题 2</el-dropdown-item>
              <el-dropdown-item command="h3">标题 3</el-dropdown-item>
              <el-dropdown-item command="h4">标题 4</el-dropdown-item>
              <el-dropdown-item command="h5">标题 5</el-dropdown-item>
              <el-dropdown-item command="h6">标题 6</el-dropdown-item>
              <el-dropdown-item command="p" divided>正文</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button size="small" @click="formatText('bold')" title="加粗">
          <strong>B</strong>
        </el-button>
        <el-button size="small" @click="formatText('italic')" title="斜体">
          <em>I</em>
        </el-button>
        <el-button size="small" @click="formatText('code')" title="行内代码">
          &lt;/&gt;
        </el-button>
        <el-button size="small" @click="insertCodeBlock" title="代码块">
          { }
        </el-button>
        <el-button size="small" @click="insertList('ul')" title="无序列表">
          •
        </el-button>
        <el-button size="small" @click="insertList('ol')" title="有序列表">
          1.
        </el-button>
        <el-button size="small" @click="insertBlockquote" title="引用">
          "
        </el-button>
        <el-button size="small" @click="insertImage" title="插入图片">
          🖼
        </el-button>
        <el-button size="small" @click="insertLink" title="插入链接">
          🔗
        </el-button>
        <el-button size="small" @click="insertTable" title="插入表格">
          ⧉
        </el-button>
      </el-button-group>
      
      <div class="toolbar-right">
        <el-upload
          :action="uploadUrl"
          :headers="uploadHeaders"
          :on-success="handleImageUpload"
          :on-error="handleUploadError"
          :show-file-list="false"
          accept="image/*"
          :before-upload="beforeImageUpload"
        >
          <el-button size="small" type="primary">上传图片</el-button>
        </el-upload>
        <el-upload
          :action="uploadMarkdownUrl"
          :headers="uploadHeaders"
          :on-success="handleMarkdownUpload"
          :on-error="handleUploadError"
          :show-file-list="false"
          accept=".md,.zip"
          :before-upload="beforeMarkdownUpload"
          style="margin-left: 10px;"
        >
          <el-button size="small">上传Markdown/压缩包</el-button>
        </el-upload>
        <el-button size="small" @click="toggleView" style="margin-left: 10px;">
          {{ showSource ? '预览' : '源码' }}
        </el-button>
      </div>
    </div>
    
    <div class="editor-container">
      <div v-if="showSource" class="source-editor">
        <textarea
          ref="sourceTextarea"
          v-model="markdownSource"
          class="source-textarea"
          :placeholder="placeholder"
          @input="handleSourceInput"
        />
      </div>
      <div
        v-else
        ref="editorRef"
        class="wysiwyg-editor"
        contenteditable="true"
        :placeholder="placeholder"
        @input="handleInput"
        @keydown="handleKeydown"
        @paste="handlePaste"
        @drop="handleDrop"
        @dragover.prevent
        @focus="handleFocus"
        @blur="handleBlur"
      ></div>
    </div>
  </div>
</template>

<script>
import { marked } from 'marked'
import hljs from 'highlight.js'
import 'highlight.js/styles/github.css'
import { uploadFile, uploadMarkdown, cleanupTempFiles } from '../api/file'
import { ElMessage } from 'element-plus'

export default {
  name: 'WysiwygMarkdownEditor',
  props: {
    modelValue: {
      type: String,
      default: ''
    },
    placeholder: {
      type: String,
      default: '开始输入...'
    }
  },
  emits: ['update:modelValue', 'markdown-uploaded'],
  data() {
    return {
      markdownSource: '',
      showSource: false,
      uploadUrl: '/api/files/upload',
      uploadMarkdownUrl: '/api/files/upload-markdown',
      isComposing: false,
      tempFileUrls: [] // 记录临时文件URL，用于取消时清理
    }
  },
  beforeUnmount() {
    // 组件销毁时清理临时文件
    this.cleanupTempFiles()
  },
  watch: {
    modelValue(newVal) {
      if (newVal !== this.markdownSource) {
        this.markdownSource = newVal
        if (!this.showSource && this.$refs.editorRef) {
          this.updateEditorContent()
        }
      }
    },
    markdownSource(newVal) {
      this.$emit('update:modelValue', newVal)
    },
    showSource(newVal) {
      if (newVal) {
        // 切换到源码模式，从编辑器获取markdown
        this.markdownSource = this.getMarkdownFromEditor()
      } else {
        // 切换到预览模式，更新编辑器内容
        this.$nextTick(() => {
          this.updateEditorContent()
        })
      }
    }
  },
  mounted() {
    this.markdownSource = this.modelValue || ''
    if (!this.showSource) {
      this.updateEditorContent()
    }
  },
  computed: {
    uploadHeaders() {
      const token = localStorage.getItem('token')
      return token ? { Authorization: `Bearer ${token}` } : {}
    }
  },
  methods: {
    updateEditorContent() {
      if (!this.$refs.editorRef) return
      
      const html = this.markdownToHtml(this.markdownSource)
      if (this.$refs.editorRef.innerHTML !== html) {
        this.$refs.editorRef.innerHTML = html
      }
    },
    
    markdownToHtml(markdown) {
      if (!markdown) return ''
      
      marked.setOptions({
        highlight: function(code, lang) {
          if (lang && hljs.getLanguage(lang)) {
            try {
              return hljs.highlight(code, { language: lang }).value
            } catch (err) {}
          }
          return hljs.highlightAuto(code).value
        },
        breaks: true,
        gfm: true
      })
      
      return marked(markdown)
    },
    
    htmlToMarkdown(html) {
      // 简单的HTML到Markdown转换
      let markdown = html
      
      // 处理标题
      markdown = markdown.replace(/<h1[^>]*>(.*?)<\/h1>/gi, '# $1\n\n')
      markdown = markdown.replace(/<h2[^>]*>(.*?)<\/h2>/gi, '## $1\n\n')
      markdown = markdown.replace(/<h3[^>]*>(.*?)<\/h3>/gi, '### $1\n\n')
      markdown = markdown.replace(/<h4[^>]*>(.*?)<\/h4>/gi, '#### $1\n\n')
      markdown = markdown.replace(/<h5[^>]*>(.*?)<\/h5>/gi, '##### $1\n\n')
      markdown = markdown.replace(/<h6[^>]*>(.*?)<\/h6>/gi, '###### $1\n\n')
      
      // 处理段落
      markdown = markdown.replace(/<p[^>]*>(.*?)<\/p>/gi, '$1\n\n')
      
      // 处理加粗
      markdown = markdown.replace(/<strong[^>]*>(.*?)<\/strong>/gi, '**$1**')
      markdown = markdown.replace(/<b[^>]*>(.*?)<\/b>/gi, '**$1**')
      
      // 处理斜体
      markdown = markdown.replace(/<em[^>]*>(.*?)<\/em>/gi, '*$1*')
      markdown = markdown.replace(/<i[^>]*>(.*?)<\/i>/gi, '*$1*')
      
      // 处理代码
      markdown = markdown.replace(/<code[^>]*>(.*?)<\/code>/gi, '`$1`')
      markdown = markdown.replace(/<pre[^>]*><code[^>]*>(.*?)<\/code><\/pre>/gis, '```\n$1\n```\n\n')
      
      // 处理列表
      markdown = markdown.replace(/<ul[^>]*>(.*?)<\/ul>/gis, '$1\n')
      markdown = markdown.replace(/<ol[^>]*>(.*?)<\/ol>/gis, '$1\n')
      markdown = markdown.replace(/<li[^>]*>(.*?)<\/li>/gi, '- $1\n')
      
      // 处理引用
      markdown = markdown.replace(/<blockquote[^>]*>(.*?)<\/blockquote>/gis, '> $1\n\n')
      
      // 处理图片
      markdown = markdown.replace(/<img[^>]*src="([^"]*)"[^>]*alt="([^"]*)"[^>]*>/gi, '![$2]($1)')
      markdown = markdown.replace(/<img[^>]*src="([^"]*)"[^>]*>/gi, '![]($1)')
      
      // 处理链接
      markdown = markdown.replace(/<a[^>]*href="([^"]*)"[^>]*>(.*?)<\/a>/gi, '[$2]($1)')
      
      // 清理多余的换行和HTML标签
      markdown = markdown.replace(/<[^>]+>/g, '')
      markdown = markdown.replace(/\n{3,}/g, '\n\n')
      markdown = markdown.trim()
      
      return markdown
    },
    
    getMarkdownFromEditor() {
      if (!this.$refs.editorRef) return this.markdownSource
      const html = this.$refs.editorRef.innerHTML
      return this.htmlToMarkdown(html)
    },
    
    handleInput() {
      if (this.isComposing) return
      const markdown = this.getMarkdownFromEditor()
      this.markdownSource = markdown
    },
    
    handleSourceInput() {
      this.$emit('update:modelValue', this.markdownSource)
    },
    
    handleKeydown(e) {
      // Ctrl+B: 加粗
      if (e.ctrlKey && e.key === 'b') {
        e.preventDefault()
        this.formatText('bold')
      }
      // Ctrl+I: 斜体
      if (e.ctrlKey && e.key === 'i') {
        e.preventDefault()
        this.formatText('italic')
      }
      // Ctrl+K: 插入链接
      if (e.ctrlKey && e.key === 'k') {
        e.preventDefault()
        this.insertLink()
      }
    },
    
    handlePaste(e) {
      e.preventDefault()
      const clipboardData = e.clipboardData || window.clipboardData
      
      // 处理图片粘贴
      const items = clipboardData.items
      for (let i = 0; i < items.length; i++) {
        if (items[i].type.indexOf('image') !== -1) {
          const blob = items[i].getAsFile()
          this.uploadImageFile(blob)
          return
        }
      }
      
      // 处理文本粘贴
      const text = clipboardData.getData('text/plain')
      const html = clipboardData.getData('text/html')
      
      if (html) {
        // 粘贴HTML，转换为markdown
        const tempDiv = document.createElement('div')
        tempDiv.innerHTML = html
        const markdown = this.htmlToMarkdown(tempDiv.innerHTML)
        this.insertTextAtCursor(markdown)
      } else if (text) {
        this.insertTextAtCursor(text)
      }
    },
    
    handleDrop(e) {
      e.preventDefault()
      const files = e.dataTransfer.files
      if (files.length > 0) {
        for (let file of files) {
          if (file.type.startsWith('image/')) {
            this.uploadImageFile(file)
          }
        }
      }
    },
    
    handleFocus() {
      this.$refs.editorRef.classList.add('focused')
    },
    
    handleBlur() {
      this.$refs.editorRef.classList.remove('focused')
      // 保存当前内容
      const markdown = this.getMarkdownFromEditor()
      this.markdownSource = markdown
    },
    
    insertTextAtCursor(text) {
      const selection = window.getSelection()
      if (selection.rangeCount > 0) {
        const range = selection.getRangeAt(0)
        range.deleteContents()
        const textNode = document.createTextNode(text)
        range.insertNode(textNode)
        range.setStartAfter(textNode)
        range.collapse(true)
        selection.removeAllRanges()
        selection.addRange(range)
      }
    },
    
    setHeading(level) {
      const selection = window.getSelection()
      if (selection.rangeCount === 0) return
      
      const range = selection.getRangeAt(0)
      const container = range.commonAncestorContainer
      let element = container.nodeType === 3 ? container.parentElement : container
      
      // 向上查找块级元素
      while (element && !['H1', 'H2', 'H3', 'H4', 'H5', 'H6', 'P', 'DIV'].includes(element.tagName)) {
        element = element.parentElement
      }
      
      if (!element) return
      
      const text = element.textContent || element.innerText
      const newElement = document.createElement(level === 'p' ? 'p' : level)
      newElement.textContent = text
      
      element.parentNode.replaceChild(newElement, element)
      
      // 更新markdown
      this.handleInput()
    },
    
    formatText(command) {
      document.execCommand(command, false, null)
      this.handleInput()
    },
    
    insertCodeBlock() {
      const code = prompt('请输入代码：', '')
      if (code !== null) {
        const lang = prompt('请输入语言（可选）：', '')
        const codeBlock = lang ? `\`\`\`${lang}\n${code}\n\`\`\`` : `\`\`\`\n${code}\n\`\`\``
        this.insertTextAtCursor(codeBlock)
        this.updateEditorContent()
      }
    },
    
    insertList(type) {
      const selection = window.getSelection()
      if (selection.rangeCount === 0) return
      
      const range = selection.getRangeAt(0)
      const list = document.createElement(type === 'ul' ? 'ul' : 'ol')
      const item = document.createElement('li')
      item.textContent = '列表项'
      list.appendChild(item)
      
      range.insertNode(list)
      this.handleInput()
    },
    
    insertBlockquote() {
      const blockquote = document.createElement('blockquote')
      blockquote.textContent = '引用内容'
      this.insertNodeAtCursor(blockquote)
      this.handleInput()
    },
    
    insertImage() {
      const url = prompt('请输入图片URL：', '')
      if (url) {
        const alt = prompt('请输入图片描述（可选）：', '') || ''
        const img = document.createElement('img')
        img.src = url
        img.alt = alt
        img.style.maxWidth = '100%'
        this.insertNodeAtCursor(img)
        this.handleInput()
      }
    },
    
    insertLink() {
      const url = prompt('请输入链接URL：', '')
      if (url) {
        const text = prompt('请输入链接文本：', url) || url
        const link = document.createElement('a')
        link.href = url
        link.textContent = text
        this.insertNodeAtCursor(link)
        this.handleInput()
      }
    },
    
    insertTable() {
      const rows = parseInt(prompt('请输入行数：', '3')) || 3
      const cols = parseInt(prompt('请输入列数：', '3')) || 3
      
      const table = document.createElement('table')
      const thead = document.createElement('thead')
      const tbody = document.createElement('tbody')
      
      // 表头
      const headerRow = document.createElement('tr')
      for (let i = 0; i < cols; i++) {
        const th = document.createElement('th')
        th.textContent = `标题${i + 1}`
        headerRow.appendChild(th)
      }
      thead.appendChild(headerRow)
      
      // 表格内容
      for (let i = 0; i < rows - 1; i++) {
        const row = document.createElement('tr')
        for (let j = 0; j < cols; j++) {
          const td = document.createElement('td')
          td.textContent = `内容${i + 1}-${j + 1}`
          row.appendChild(td)
        }
        tbody.appendChild(row)
      }
      
      table.appendChild(thead)
      table.appendChild(tbody)
      this.insertNodeAtCursor(table)
      this.handleInput()
    },
    
    insertNodeAtCursor(node) {
      const selection = window.getSelection()
      if (selection.rangeCount > 0) {
        const range = selection.getRangeAt(0)
        range.insertNode(node)
        range.setStartAfter(node)
        range.collapse(true)
        selection.removeAllRanges()
        selection.addRange(range)
      }
    },
    
    toggleView() {
      if (this.showSource) {
        // 从源码切换到预览
        this.markdownSource = this.$refs.sourceTextarea.value
      } else {
        // 从预览切换到源码
        this.markdownSource = this.getMarkdownFromEditor()
      }
      this.showSource = !this.showSource
    },
    
    beforeImageUpload(file) {
      const isImage = file.type.startsWith('image/')
      if (!isImage) {
        ElMessage.error('只能上传图片文件')
        return false
      }
      const isLt10M = file.size / 1024 / 1024 < 10
      if (!isLt10M) {
        ElMessage.error('图片大小不能超过10MB')
        return false
      }
      return true
    },
    
    beforeMarkdownUpload(file) {
      const isMd = file.name.toLowerCase().endsWith('.md')
      const isZip = file.name.toLowerCase().endsWith('.zip')
      if (!isMd && !isZip) {
        ElMessage.error('只能上传Markdown文件(.md)或压缩包(.zip)')
        return false
      }
      return true
    },
    
    handleImageUpload(response) {
      if (response.code === 200 && response.data) {
        const url = response.data.url
        // 记录临时文件URL
        if (response.data.isTemporary) {
          this.tempFileUrls.push(url)
        }
        const img = document.createElement('img')
        img.src = url
        img.style.maxWidth = '100%'
        this.insertNodeAtCursor(img)
        this.handleInput()
        ElMessage.success('图片上传成功')
      } else {
        ElMessage.error(response.message || '上传失败')
      }
    },
    
    uploadImageFile(file) {
      uploadFile(file, true).then(response => {
        if (response.code === 200 && response.data) {
          const url = response.data.url
          // 记录临时文件URL
          if (response.data.isTemporary) {
            this.tempFileUrls.push(url)
          }
          const img = document.createElement('img')
          img.src = url
          img.style.maxWidth = '100%'
          this.insertNodeAtCursor(img)
          this.handleInput()
          ElMessage.success('图片上传成功')
        } else {
          ElMessage.error(response.message || '上传失败')
        }
      }).catch(error => {
        ElMessage.error('图片上传失败：' + (error.message || '未知错误'))
      })
    },
    
    cleanupTempFiles() {
      // 清理临时文件
      if (this.tempFileUrls.length > 0) {
        cleanupTempFiles(this.tempFileUrls).then(() => {
          console.log('临时文件清理完成')
        }).catch(error => {
          console.error('清理临时文件失败', error)
        })
        this.tempFileUrls = []
      }
    },
    
    // 标记文件为正式文件（保存文章时调用）
    markFilesAsPermanent() {
      // 从markdown内容中提取所有图片URL
      const imageUrls = this.extractImageUrls(this.markdownSource)
      // 从临时文件列表中移除已保存的图片
      this.tempFileUrls = this.tempFileUrls.filter(url => !imageUrls.includes(url))
    },
    
    // 从markdown中提取图片URL
    extractImageUrls(markdown) {
      const urls = []
      const imagePattern = /!\[.*?\]\((.*?)\)/g
      let match
      while ((match = imagePattern.exec(markdown)) !== null) {
        const url = match[1]
        if (url && (url.startsWith('http://') || url.startsWith('https://') || url.startsWith('/'))) {
          urls.push(url)
        }
      }
      return urls
    },
    
    handleMarkdownUpload(response) {
      if (response.code === 200 && response.data) {
        const data = response.data
        this.markdownSource = data.content || this.markdownSource
        if (!this.showSource) {
          this.updateEditorContent()
        }
        ElMessage.success('Markdown文件上传成功')
        this.$emit('markdown-uploaded', data)
      } else {
        ElMessage.error(response.message || '上传失败')
      }
    },
    
    handleUploadError(error) {
      ElMessage.error('文件上传失败：' + (error.message || '未知错误'))
    }
  }
}
</script>

<style scoped>
.wysiwyg-markdown-editor {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  overflow: hidden;
  background: white;
}

.editor-toolbar {
  padding: 10px;
  background: #f5f7fa;
  border-bottom: 1px solid #dcdfe6;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.toolbar-right {
  display: flex;
  align-items: center;
}

.editor-container {
  min-height: 500px;
  position: relative;
}

.source-editor {
  height: 100%;
}

.source-textarea {
  width: 100%;
  min-height: 500px;
  padding: 20px;
  border: none;
  outline: none;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 14px;
  line-height: 1.6;
  resize: vertical;
  background: #fafafa;
}

.wysiwyg-editor {
  min-height: 500px;
  padding: 20px;
  outline: none;
  font-size: 16px;
  line-height: 1.8;
  color: #333;
  background: white;
}

.wysiwyg-editor:empty:before {
  content: attr(placeholder);
  color: #999;
  pointer-events: none;
}

.wysiwyg-editor.focused {
  outline: none;
}

.wysiwyg-editor :deep(h1),
.wysiwyg-editor :deep(h2),
.wysiwyg-editor :deep(h3),
.wysiwyg-editor :deep(h4),
.wysiwyg-editor :deep(h5),
.wysiwyg-editor :deep(h6) {
  margin-top: 24px;
  margin-bottom: 16px;
  font-weight: 600;
  line-height: 1.25;
  color: #24292e;
}

.wysiwyg-editor :deep(h1) {
  font-size: 2em;
  border-bottom: 1px solid #eaecef;
  padding-bottom: 0.3em;
}

.wysiwyg-editor :deep(h2) {
  font-size: 1.5em;
  border-bottom: 1px solid #eaecef;
  padding-bottom: 0.3em;
}

.wysiwyg-editor :deep(h3) {
  font-size: 1.25em;
}

.wysiwyg-editor :deep(h4) {
  font-size: 1em;
}

.wysiwyg-editor :deep(h5) {
  font-size: 0.875em;
}

.wysiwyg-editor :deep(h6) {
  font-size: 0.85em;
  color: #6a737d;
}

.wysiwyg-editor :deep(p) {
  margin-bottom: 16px;
  line-height: 1.6;
}

.wysiwyg-editor :deep(ul),
.wysiwyg-editor :deep(ol) {
  margin-bottom: 16px;
  padding-left: 2em;
}

.wysiwyg-editor :deep(li) {
  margin-bottom: 4px;
}

.wysiwyg-editor :deep(blockquote) {
  padding: 0 1em;
  color: #6a737d;
  border-left: 0.25em solid #dfe2e5;
  margin-bottom: 16px;
}

.wysiwyg-editor :deep(code) {
  padding: 0.2em 0.4em;
  margin: 0;
  font-size: 85%;
  background-color: rgba(27, 31, 35, 0.05);
  border-radius: 3px;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
}

.wysiwyg-editor :deep(pre) {
  padding: 16px;
  overflow: auto;
  background-color: #f6f8fa;
  border-radius: 6px;
  margin-bottom: 16px;
}

.wysiwyg-editor :deep(pre code) {
  display: block;
  padding: 0;
  margin: 0;
  overflow: visible;
  background: transparent;
  border: 0;
}

.wysiwyg-editor :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 4px;
  margin: 16px 0;
  cursor: pointer;
}

.wysiwyg-editor :deep(img:hover) {
  opacity: 0.8;
}

.wysiwyg-editor :deep(table) {
  border-collapse: collapse;
  margin-bottom: 16px;
  width: 100%;
}

.wysiwyg-editor :deep(table th),
.wysiwyg-editor :deep(table td) {
  padding: 6px 13px;
  border: 1px solid #dfe2e5;
}

.wysiwyg-editor :deep(table th) {
  background-color: #f6f8fa;
  font-weight: 600;
}

.wysiwyg-editor :deep(a) {
  color: #0366d6;
  text-decoration: none;
}

.wysiwyg-editor :deep(a:hover) {
  text-decoration: underline;
}

.wysiwyg-editor :deep(strong),
.wysiwyg-editor :deep(b) {
  font-weight: 600;
}

.wysiwyg-editor :deep(em),
.wysiwyg-editor :deep(i) {
  font-style: italic;
}
</style>

