<template>
  <div class="markdown-editor">
    <div class="editor-toolbar">
      <el-button-group>
        <el-button size="small" @click="insertText('**', '**')" title="加粗">
          <strong>B</strong>
        </el-button>
        <el-button size="small" @click="insertText('*', '*')" title="斜体">
          <em>I</em>
        </el-button>
        <el-button size="small" @click="insertText('`', '`')" title="代码">
          &lt;/&gt;
        </el-button>
        <el-button size="small" @click="insertText('```\n', '\n```')" title="代码块">
          { }
        </el-button>
        <el-button size="small" @click="insertText('- ')" title="列表">
          •
        </el-button>
        <el-button size="small" @click="insertText('> ')" title="引用">
          "
        </el-button>
        <el-button size="small" @click="insertText('# ')" title="标题">
          H
        </el-button>
        <el-button size="small" @click="insertText('![', '](url)')" title="图片">
          🖼
        </el-button>
        <el-button size="small" @click="insertText('[', '](url)')" title="链接">
          🔗
        </el-button>
        <el-upload
          :action="uploadUrl"
          :headers="uploadHeaders"
          :on-success="handleUploadSuccess"
          :on-error="handleUploadError"
          :show-file-list="false"
          accept="image/*,.md"
          style="display: inline-block; margin-left: 10px;"
        >
          <el-button size="small" type="primary">上传文件</el-button>
        </el-upload>
      </el-button-group>
    </div>
    
    <div class="editor-container">
      <div class="editor-tabs">
        <el-tabs v-model="activeTab" type="card">
          <el-tab-pane label="编辑" name="edit">
            <textarea
              ref="editorRef"
              v-model="content"
              class="markdown-textarea"
              :placeholder="placeholder"
              @input="handleInput"
            />
          </el-tab-pane>
          <el-tab-pane label="预览" name="preview">
            <div class="markdown-preview" v-html="renderedContent"></div>
          </el-tab-pane>
          <el-tab-pane label="分屏" name="split" v-if="showSplit">
            <div class="split-container">
              <textarea
                v-model="content"
                class="markdown-textarea split-left"
                @input="handleInput"
              />
              <div class="markdown-preview split-right" v-html="renderedContent"></div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>
  </div>
</template>

<script>
import { marked } from 'marked'
import hljs from 'highlight.js'
import 'highlight.js/styles/github.css'
import { uploadFile } from '../api/file'
import { ElMessage } from 'element-plus'

export default {
  name: 'MarkdownEditor',
  props: {
    modelValue: {
      type: String,
      default: ''
    },
    placeholder: {
      type: String,
      default: '请输入Markdown内容...'
    },
    showSplit: {
      type: Boolean,
      default: true
    }
  },
  emits: ['update:modelValue'],
  data() {
    return {
      content: this.modelValue,
      activeTab: 'edit',
      uploadUrl: '/api/files/upload'
    }
  },
  computed: {
    renderedContent() {
      if (!this.content) return ''
      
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
      
      return marked(this.content)
    },
    uploadHeaders() {
      const token = localStorage.getItem('token')
      return token ? { Authorization: `Bearer ${token}` } : {}
    }
  },
  watch: {
    modelValue(newVal) {
      this.content = newVal
    },
    content(newVal) {
      this.$emit('update:modelValue', newVal)
    }
  },
  methods: {
    handleInput() {
      this.$emit('update:modelValue', this.content)
    },
    
    insertText(before, after = '') {
      const textarea = this.$refs.editorRef
      if (!textarea) return
      
      const start = textarea.selectionStart
      const end = textarea.selectionEnd
      const selectedText = this.content.substring(start, end)
      const newText = before + selectedText + after
      
      this.content = 
        this.content.substring(0, start) + 
        newText + 
        this.content.substring(end)
      
      this.$nextTick(() => {
        textarea.focus()
        const newPosition = start + before.length + selectedText.length
        textarea.setSelectionRange(newPosition, newPosition)
      })
    },
    
    handleUploadSuccess(response) {
      if (response.code === 200 && response.data) {
        const url = response.data.url
        const filename = response.data.filename
        
        if (url.match(/\.(jpg|jpeg|png|gif|webp)$/i)) {
          this.insertText(`![${filename}](${url})`)
        } else {
          this.insertText(`[${filename}](${url})`)
        }
        
        ElMessage.success('文件上传成功')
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
.markdown-editor {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  overflow: hidden;
}

.editor-toolbar {
  padding: 10px;
  background: #f5f7fa;
  border-bottom: 1px solid #dcdfe6;
}

.editor-container {
  min-height: 400px;
}

.markdown-textarea {
  width: 100%;
  min-height: 400px;
  padding: 15px;
  border: none;
  outline: none;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 14px;
  line-height: 1.6;
  resize: vertical;
}

.markdown-preview {
  padding: 15px;
  min-height: 400px;
  background: white;
  overflow-y: auto;
}

.split-container {
  display: flex;
  height: 500px;
}

.split-left {
  flex: 1;
  border-right: 1px solid #dcdfe6;
  min-height: 500px;
}

.split-right {
  flex: 1;
  overflow-y: auto;
  min-height: 500px;
}

.markdown-preview :deep(h1),
.markdown-preview :deep(h2),
.markdown-preview :deep(h3),
.markdown-preview :deep(h4),
.markdown-preview :deep(h5),
.markdown-preview :deep(h6) {
  margin-top: 24px;
  margin-bottom: 16px;
  font-weight: 600;
  line-height: 1.25;
}

.markdown-preview :deep(h1) {
  font-size: 2em;
  border-bottom: 1px solid #eaecef;
  padding-bottom: 0.3em;
}

.markdown-preview :deep(h2) {
  font-size: 1.5em;
  border-bottom: 1px solid #eaecef;
  padding-bottom: 0.3em;
}

.markdown-preview :deep(p) {
  margin-bottom: 16px;
  line-height: 1.6;
}

.markdown-preview :deep(ul),
.markdown-preview :deep(ol) {
  margin-bottom: 16px;
  padding-left: 2em;
}

.markdown-preview :deep(li) {
  margin-bottom: 4px;
}

.markdown-preview :deep(blockquote) {
  padding: 0 1em;
  color: #6a737d;
  border-left: 0.25em solid #dfe2e5;
  margin-bottom: 16px;
}

.markdown-preview :deep(code) {
  padding: 0.2em 0.4em;
  margin: 0;
  font-size: 85%;
  background-color: rgba(27, 31, 35, 0.05);
  border-radius: 3px;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
}

.markdown-preview :deep(pre) {
  padding: 16px;
  overflow: auto;
  background-color: #f6f8fa;
  border-radius: 6px;
  margin-bottom: 16px;
}

.markdown-preview :deep(pre code) {
  display: inline;
  padding: 0;
  margin: 0;
  overflow: visible;
  background: transparent;
  border: 0;
}

.markdown-preview :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 4px;
  margin: 16px 0;
}

.markdown-preview :deep(table) {
  border-collapse: collapse;
  margin-bottom: 16px;
  width: 100%;
}

.markdown-preview :deep(table th),
.markdown-preview :deep(table td) {
  padding: 6px 13px;
  border: 1px solid #dfe2e5;
}

.markdown-preview :deep(table th) {
  background-color: #f6f8fa;
  font-weight: 600;
}

.markdown-preview :deep(a) {
  color: #0366d6;
  text-decoration: none;
}

.markdown-preview :deep(a:hover) {
  text-decoration: underline;
}
</style>












































