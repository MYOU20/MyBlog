// 用户端站点地址（要换地方改这里）
export const USER_SITE_ORIGIN = 'http://localhost:8082'

export function userSiteUrl(path = '/') {
  const normalized = path.startsWith('/') ? path : `/${path}`
  return `${USER_SITE_ORIGIN}${normalized}`
}

export function openUserSite(path = '/') {
  window.open(userSiteUrl(path), '_blank')
}
