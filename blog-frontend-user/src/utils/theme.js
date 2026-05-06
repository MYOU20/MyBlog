/**
 * 主题管理工具
 */

const THEME_KEY = 'blog-theme'

/**
 * 获取当前主题
 */
export const getTheme = () => {
  return localStorage.getItem(THEME_KEY) || 'light'
}

/**
 * 设置主题
 */
export const setTheme = (theme) => {
  localStorage.setItem(THEME_KEY, theme)
  applyTheme(theme)
}

/**
 * 切换主题
 */
export const toggleTheme = () => {
  const current = getTheme()
  const next = current === 'dark' ? 'light' : 'dark'
  setTheme(next)
  return next
}

/**
 * 应用主题到 DOM
 */
export const applyTheme = (theme) => {
  const html = document.documentElement
  if (theme === 'dark') {
    html.setAttribute('data-theme', 'dark')
    html.classList.add('dark')
  } else {
    html.setAttribute('data-theme', 'light')
    html.classList.remove('dark')
  }
}

/**
 * 初始化主题（应用启动时调用）
 */
export const initTheme = () => {
  const theme = getTheme()
  applyTheme(theme)
}
