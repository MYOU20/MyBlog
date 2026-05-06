<template>
  <node-view-wrapper class="cb-block" :data-lang="language || 'plaintext'">
    <div class="cb-header" contenteditable="false">
      <div class="cb-left">
        <select
          class="cb-lang-select"
          :value="language"
          @change="onLangChange"
        >
          <option value="">plaintext</option>
          <option v-for="l in languages" :key="l" :value="l">{{ l }}</option>
        </select>
      </div>
      <button
        type="button"
        class="cb-copy"
        :class="{ copied }"
        @click="copy"
        title="复制代码"
      >
        <span class="cb-copy-icon">⎘</span>
        <span class="cb-copy-text">{{ copied ? '已复制' : '复制' }}</span>
      </button>
    </div>
    <pre class="cb-body"><node-view-content as="code" :class="['hljs', `language-${language || 'plaintext'}`]" /></pre>
  </node-view-wrapper>
</template>

<script setup>
import { computed, ref } from 'vue'
import { NodeViewWrapper, NodeViewContent, nodeViewProps } from '@tiptap/vue-3'

const props = defineProps(nodeViewProps)

// 常用语言列表
const languages = [
  'bash', 'shell',
  'c', 'cpp', 'csharp',
  'css', 'scss', 'less',
  'diff', 'dockerfile',
  'go', 'graphql',
  'html', 'xml',
  'http',
  'java', 'javascript', 'typescript',
  'json', 'yaml', 'toml', 'ini',
  'kotlin', 'swift',
  'lua', 'makefile', 'markdown',
  'nginx',
  'php', 'python', 'ruby',
  'rust',
  'sql',
  'vue', 'tsx', 'jsx'
]

const language = computed(() => props.node.attrs.language || '')

const onLangChange = (e) => {
  const v = e.target.value || null
  props.updateAttributes({ language: v })
}

const copied = ref(false)
const copy = async () => {
  const text = props.node.textContent || ''
  const done = () => {
    copied.value = true
    setTimeout(() => { copied.value = false }, 1500)
  }
  if (navigator.clipboard && window.isSecureContext) {
    try {
      await navigator.clipboard.writeText(text)
      done()
      return
    } catch (e) { /* fallback */ }
  }
  const ta = document.createElement('textarea')
  ta.value = text
  ta.style.position = 'fixed'
  ta.style.opacity = '0'
  document.body.appendChild(ta)
  ta.select()
  try { document.execCommand('copy') } catch (e) {}
  document.body.removeChild(ta)
  done()
}
</script>

<style>
/* 注意：NodeView 必须挂在 ProseMirror 树里，scoped 样式会让 :deep 难处理，
   改成全局样式（写在 .cb-* 命名空间下，避免污染外部） */
.cb-block {
  margin: 18px 0;
  border-radius: 10px;
  overflow: hidden;
  background: #0d1117;
  border: 1px solid rgba(0, 0, 0, .06);
  box-shadow: 0 2px 12px rgba(0, 0, 0, .06);
}
.cb-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 10px 6px 14px;
  background: linear-gradient(180deg, #1f242c 0%, #161b22 100%);
  color: #8b949e;
  font-size: 12px;
  border-bottom: 1px solid rgba(255, 255, 255, .04);
  user-select: none;
}
.cb-lang-select {
  background: transparent;
  border: 1px solid #30363d;
  color: #c9d1d9;
  font-family: ui-monospace, SFMono-Regular, 'JetBrains Mono', Menlo, Consolas, monospace;
  font-size: 11px;
  font-weight: 600;
  text-transform: lowercase;
  padding: 3px 22px 3px 10px;
  border-radius: 6px;
  cursor: pointer;
  outline: none;
  appearance: none;
  background-image: url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='10' height='6' viewBox='0 0 10 6'><path fill='%238b949e' d='M5 6L0 0h10z'/></svg>");
  background-repeat: no-repeat;
  background-position: right 8px center;
  transition: all .15s;
}
.cb-lang-select:hover {
  background-color: #21262d;
  border-color: #6e7681;
  color: #f0f6fc;
}
.cb-lang-select option {
  background: #161b22;
  color: #c9d1d9;
}
.cb-copy {
  background: transparent;
  border: 1px solid #30363d;
  color: #c9d1d9;
  padding: 3px 10px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 12px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  transition: all .15s;
  font-family: inherit;
}
.cb-copy:hover {
  background: #21262d;
  border-color: #6e7681;
  color: #f0f6fc;
}
.cb-copy.copied {
  color: #56d364;
  border-color: rgba(86, 211, 100, .55);
  background: rgba(86, 211, 100, .08);
}
.cb-copy-icon { font-size: 14px; line-height: 1; }
.cb-body {
  margin: 0 !important;
  padding: 16px 18px !important;
  background: #0d1117 !important;
  overflow-x: auto;
  line-height: 1.65;
  font-size: 13.5px !important;
  font-family: ui-monospace, SFMono-Regular, 'JetBrains Mono', Menlo, Consolas, monospace;
  color: #e6edf3 !important;
}
.cb-body code {
  background: transparent !important;
  padding: 0 !important;
  display: block;
  color: inherit !important;
  font-size: inherit !important;
  font-family: inherit !important;
  white-space: pre;
}
.cb-body::-webkit-scrollbar { height: 8px; }
.cb-body::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, .12);
  border-radius: 4px;
}
.cb-body::-webkit-scrollbar-thumb:hover {
  background: rgba(255, 255, 255, .22);
}
</style>
