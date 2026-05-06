
<template>
  <div class="markdown-viewer">
    <div class="viewer-container">
      <div class="markdown-content" ref="contentRef" v-html="renderedContent"></div>
    </div>

    <!-- 文章目录 -->
    <div v-if="toc.length > 0" class="toc-container" :class="{ 'toc-fixed': isTocFixed }">
      <div class="toc-header">目录</div>
      <ul class="toc-list">
        <li
            v-for="item in toc"
            :key="item.id"
            :class="['toc-item', `toc-level-${item.level}`, { 'toc-active': item.id === activeTocId }]"
        >
          <a
              :href="`#${item.id}`"
              @click.prevent="scrollToHeading(item.id)"
              :title="item.text"
          >
            {{ item.text }}
          </a>
        </li>
      </ul>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch } from 'vue'
import { marked } from 'marked'
import hljs from 'highlight.js'
import 'highlight.js/styles/github-dark.css'

// HTML 转义，避免代码块中的尖括号被当成标签
const escapeHtml = (s) => String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')

const props = defineProps({
  content: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['toc-updated'])

const contentRef = ref(null)
const toc = ref([])
const activeTocId = ref('')
const isTocFixed = ref(false)

// 生成唯一且合法的标题ID（同一篇内若重名自动加序号）
function generateHeadingId(text, seen) {
  let base = (text || '')
      .toLowerCase()
      .replace(/[^\w\u4e00-\u9fa5]+/g, '-')
      .replace(/^-+|-+$/g, '')
  if (!base) base = 'heading'
  if (!seen) return base
  let id = base
  let i = 1
  while (seen.has(id)) {
    id = `${base}-${i++}`
  }
  seen.add(id)
  return id
}

// 自定义 marked 渲染器
// 同一份 currentSeen 给 renderer 和 TOC 提取共用，保证两边 id 完全一致；
// 每次 render/extract 之前都要 reset
let currentSeen = new Set()
const renderer = new marked.Renderer()

renderer.heading = (text, level) => {
  // marked 给的 text 可能含 inline 标签，扒成纯文本再算 id
  const plain = String(text).replace(/<[^>]+>/g, '')
  const id = generateHeadingId(plain, currentSeen)
  return `<h${level} id="${id}">${text}</h${level}>`
}

// 代码块：带语言标签 + 复制按钮的卡片包装（Yuque 风格）
renderer.code = (code, infostring) => {
  const rawLang = (infostring || '').trim().split(/\s+/)[0]
  const lang = rawLang ? rawLang.toLowerCase() : ''
  let highlighted
  if (lang && hljs.getLanguage(lang)) {
    try {
      highlighted = hljs.highlight(code || '', { language: lang, ignoreIllegals: true }).value
    } catch (e) {
      highlighted = escapeHtml(code)
    }
  } else if (code) {
    try { highlighted = hljs.highlightAuto(code).value } catch (e) { highlighted = escapeHtml(code) }
  } else {
    highlighted = ''
  }
  const langLabel = lang || 'plaintext'
  // base64 编码原文，让按钮一键复制时无需再做 HTML 解码
  const encoded = (typeof window !== 'undefined' && window.btoa)
      ? window.btoa(unescape(encodeURIComponent(code || '')))
      : encodeURIComponent(code || '')
  return (
    `<div class="code-block" data-lang="${langLabel}">` +
      `<div class="code-header">` +
        `<span class="code-lang-tag">${langLabel}</span>` +
        `<button type="button" class="code-copy" data-code="${encoded}" title="复制代码">` +
          `<span class="copy-icon">⎘</span>` +
          `<span class="copy-text">复制</span>` +
        `</button>` +
      `</div>` +
      `<pre class="code-body"><code class="hljs language-${langLabel}">${highlighted || '&nbsp;'}</code></pre>` +
    `</div>`
  )
}

// 配置 marked（注意：renderer.code 已自定义，不再需要 highlight 选项）
marked.setOptions({
  breaks: true,
  gfm: true,
  renderer: renderer
})

// 渲染 + TOC 一次算，二者共享 currentSeen，id 100% 一致
const renderedContent = ref('')

function renderAndExtractToc(markdown) {
  // 每次都要重置 seen，否则跨文章会带前一篇的序号
  currentSeen = new Set()
  const html = markdown ? marked(markdown) : ''
  renderedContent.value = html

  // 用临时 div 解析 HTML，把每个 h1~h6 的 id 和纯文本对出来
  const tempDiv = document.createElement('div')
  tempDiv.innerHTML = html
  const headings = tempDiv.querySelectorAll('h1, h2, h3, h4, h5, h6')
  const newToc = Array.from(headings).map(h => ({
    level: parseInt(h.tagName.substring(1), 10),
    text: h.textContent || '',
    id: h.id
  }))
  toc.value = newToc
  emit('toc-updated', newToc)
  setTimeout(() => handleScroll(), 100)
}

watch(
    () => props.content,
    (newContent) => {
      renderAndExtractToc(newContent)
    },
    { immediate: true }
)

// 滚动到指定标题
function scrollToHeading(id) {
  const element = document.getElementById(id)
  if (element) {
    const offsetTop = element.offsetTop - 80
    window.scrollTo({
      top: offsetTop,
      behavior: 'smooth'
    })
    activeTocId.value = id
  }
}

// 监听滚动，更新激活的目录项
function handleScroll() {
  if (toc.value.length === 0) return

  const scrollTop = window.pageYOffset || document.documentElement.scrollTop
  const offset = 100

  // 更新 fixed 状态
  if (contentRef.value) {
    const contentTop = contentRef.value.offsetTop
    isTocFixed.value = scrollTop > contentTop - 100
  }

  // 找到当前激活的标题（从后往前找）
  for (let i = toc.value.length - 1; i >= 0; i--) {
    const item = toc.value[i]
    const heading = document.getElementById(item.id)
    if (heading && scrollTop + offset >= heading.offsetTop) {
      activeTocId.value = item.id
      break
    }
  }
}

// 代码块复制（事件委托，新内容渲染后也能用）
function handleCopyClick(e) {
  const btn = e.target.closest && e.target.closest('.code-copy')
  if (!btn) return
  let code = ''
  try {
    code = decodeURIComponent(escape(window.atob(btn.dataset.code || '')))
  } catch (err) {
    try { code = decodeURIComponent(btn.dataset.code || '') } catch (_) { code = '' }
  }
  const done = () => {
    btn.classList.add('copied')
    const txt = btn.querySelector('.copy-text')
    const old = txt ? txt.textContent : ''
    if (txt) txt.textContent = '已复制'
    setTimeout(() => {
      btn.classList.remove('copied')
      if (txt) txt.textContent = old || '复制'
    }, 1500)
  }
  if (navigator.clipboard && window.isSecureContext) {
    navigator.clipboard.writeText(code).then(done).catch(() => fallbackCopy(code, done))
  } else {
    fallbackCopy(code, done)
  }
}
function fallbackCopy(text, done) {
  const ta = document.createElement('textarea')
  ta.value = text
  ta.style.position = 'fixed'
  ta.style.opacity = '0'
  document.body.appendChild(ta)
  ta.select()
  try { document.execCommand('copy') } catch (e) {}
  document.body.removeChild(ta)
  done && done()
}

onMounted(() => {
  window.addEventListener('scroll', handleScroll)
  // 初始激活项
  setTimeout(handleScroll, 100)
  // 代码块复制按钮事件委托
  if (contentRef.value) {
    contentRef.value.addEventListener('click', handleCopyClick)
  }
})

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll)
  if (contentRef.value) {
    contentRef.value.removeEventListener('click', handleCopyClick)
  }
})
</script>

<style scoped>
/* 你的样式保持不变 */
.markdown-viewer {
  position: relative;
}

.viewer-container {
  max-width: 100%;
}

.markdown-content {
  line-height: 1.8;
  color: #24292e;
  font-size: 16px;
}

.markdown-content :deep(h1),
.markdown-content :deep(h2),
.markdown-content :deep(h3),
.markdown-content :deep(h4),
.markdown-content :deep(h5),
.markdown-content :deep(h6) {
  margin-top: 24px;
  margin-bottom: 16px;
  font-weight: 600;
  line-height: 1.25;
  scroll-margin-top: 80px;
}

.markdown-content :deep(h1) {
  font-size: 2em;
  border-bottom: 1px solid #eaecef;
  padding-bottom: 0.3em;
}

.markdown-content :deep(h2) {
  font-size: 1.5em;
  border-bottom: 1px solid #eaecef;
  padding-bottom: 0.3em;
}

.markdown-content :deep(h3) {
  font-size: 1.25em;
}

.markdown-content :deep(h4) {
  font-size: 1em;
}

.markdown-content :deep(h5) {
  font-size: 0.875em;
}

.markdown-content :deep(h6) {
  font-size: 0.85em;
  color: #6a737d;
}

.markdown-content :deep(p) {
  margin-bottom: 16px;
  line-height: 1.6;
}

.markdown-content :deep(ul),
.markdown-content :deep(ol) {
  margin-bottom: 16px;
  padding-left: 2em;
}

.markdown-content :deep(li) {
  margin-bottom: 4px;
}

.markdown-content :deep(blockquote) {
  padding: 0 1em;
  color: #6a737d;
  border-left: 0.25em solid #dfe2e5;
  margin-bottom: 16px;
}

/* 行内代码 */
.markdown-content :deep(code) {
  padding: 0.18em 0.42em;
  margin: 0;
  font-size: 88%;
  background-color: rgba(175, 184, 193, 0.18);
  border-radius: 4px;
  font-family: ui-monospace, SFMono-Regular, 'JetBrains Mono', Menlo, Consolas, monospace;
  color: #d6336c;
}

/* === Yuque 风格代码块卡片 === */
.markdown-content :deep(.code-block) {
  margin: 20px 0;
  border-radius: 10px;
  overflow: hidden;
  background: #0d1117;
  border: 1px solid rgba(0, 0, 0, .06);
  box-shadow: 0 2px 12px rgba(0, 0, 0, .06);
}

.markdown-content :deep(.code-header) {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 14px;
  background: linear-gradient(180deg, #1f242c 0%, #161b22 100%);
  color: #8b949e;
  font-size: 12px;
  border-bottom: 1px solid rgba(255, 255, 255, .04);
  user-select: none;
}

.markdown-content :deep(.code-lang-tag) {
  font-family: ui-monospace, SFMono-Regular, 'JetBrains Mono', Menlo, Consolas, monospace;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.6px;
  font-size: 11px;
  color: #8b949e;
}

.markdown-content :deep(.code-copy) {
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
  transition: all .15s ease;
  font-family: inherit;
}
.markdown-content :deep(.code-copy:hover) {
  background: #21262d;
  border-color: #6e7681;
  color: #f0f6fc;
}
.markdown-content :deep(.code-copy.copied) {
  color: #56d364;
  border-color: rgba(86, 211, 100, .55);
  background: rgba(86, 211, 100, .08);
}
.markdown-content :deep(.copy-icon) {
  font-size: 14px;
  line-height: 1;
}

.markdown-content :deep(.code-body) {
  margin: 0;
  padding: 16px 18px;
  background: #0d1117;
  overflow-x: auto;
  line-height: 1.65;
  font-size: 13.5px;
  font-family: ui-monospace, SFMono-Regular, 'JetBrains Mono', Menlo, Consolas, monospace;
  color: #e6edf3;
}

/* 让 hljs 主题的颜色生效，但去掉它默认带的内边距和背景，统一交给 .code-body 控制 */
.markdown-content :deep(.code-body code.hljs) {
  background: transparent !important;
  padding: 0 !important;
  display: block;
  color: inherit;
  font-size: inherit;
}

/* 代码块滚动条收窄 */
.markdown-content :deep(.code-body::-webkit-scrollbar) {
  height: 8px;
}
.markdown-content :deep(.code-body::-webkit-scrollbar-thumb) {
  background: rgba(255, 255, 255, .12);
  border-radius: 4px;
}
.markdown-content :deep(.code-body::-webkit-scrollbar-thumb:hover) {
  background: rgba(255, 255, 255, .22);
}

/* 兜底：万一遇到没被 .code-block 包住的 <pre>（极端情况），保持一个能读的样式 */
.markdown-content :deep(pre):not(.code-body) {
  padding: 14px 16px;
  overflow-x: auto;
  background: #f6f8fa;
  border-radius: 6px;
  margin: 16px 0;
  line-height: 1.55;
  border: 1px solid #eaecef;
}
.markdown-content :deep(pre):not(.code-body) code {
  background: transparent;
  padding: 0;
  color: #24292e;
  font-size: 13.5px;
}

.markdown-content :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 4px;
  margin: 16px 0;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.markdown-content :deep(table) {
  border-collapse: collapse;
  margin-bottom: 16px;
  width: 100%;
}

.markdown-content :deep(table th),
.markdown-content :deep(table td) {
  padding: 6px 13px;
  border: 1px solid #dfe2e5;
}

.markdown-content :deep(table th) {
  background-color: #f6f8fa;
  font-weight: 600;
}

.markdown-content :deep(a) {
  color: #0366d6;
  text-decoration: none;
}

.markdown-content :deep(a:hover) {
  text-decoration: underline;
}

/* 目录样式 */
.toc-container {
  position: absolute;
  right: -280px;
  top: 0;
  width: 260px;
  max-height: calc(100vh - 100px);
  overflow-y: auto;
  background: #fff;
  border: 1px solid #e1e4e8;
  border-radius: 6px;
  padding: 16px;
  font-size: 14px;
}

.toc-container.toc-fixed {
  position: fixed;
  top: 100px;
  max-height: calc(100vh - 120px);
}

.toc-header {
  font-weight: 600;
  margin-bottom: 12px;
  color: #24292e;
  font-size: 16px;
}

.toc-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.toc-item {
  margin-bottom: 8px;
  line-height: 1.5;
}

.toc-item a {
  color: #586069;
  text-decoration: none;
  display: block;
  padding: 4px 0;
  transition: color 0.2s;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.toc-item a:hover {
  color: #0366d6;
}

.toc-item.toc-active a {
  color: #0366d6;
  font-weight: 600;
}

.toc-level-1 {
  padding-left: 0;
}

.toc-level-2 {
  padding-left: 16px;
}

.toc-level-3 {
  padding-left: 32px;
}

.toc-level-4 {
  padding-left: 48px;
}

.toc-level-5 {
  padding-left: 64px;
}

.toc-level-6 {
  padding-left: 80px;
}

@media (max-width: 1200px) {
  .toc-container {
    display: none;
  }
}
</style>