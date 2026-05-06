import request from '../utils/request'

// 管理端文章API
export const adminGetArticles = (params) => {
  return request({
    url: '/admin/articles',
    method: 'get',
    params
  })
}

export const adminGetArticle = (id) => {
  return request({
    url: `/admin/articles/${id}`,
    method: 'get'
  })
}

export const adminCreateArticle = (data) => {
  return request({
    url: '/admin/articles',
    method: 'post',
    data
  })
}

export const adminUpdateArticle = (id, data) => {
  return request({
    url: `/admin/articles/${id}`,
    method: 'put',
    data
  })
}

export const adminDeleteArticle = (id) => {
  return request({
    url: `/admin/articles/${id}`,
    method: 'delete'
  })
}

export const adminApproveArticle = (id, comment) => {
  return request({
    url: `/admin/articles/${id}/approve`,
    method: 'post',
    data: comment ? { reviewComment: comment } : null
  })
}

export const adminRejectArticle = (id, comment) => {
  return request({
    url: `/admin/articles/${id}/reject`,
    method: 'post',
    data: { reviewComment: comment }
  })
}

export const adminOfflineArticle = (id) => {
  return request({
    url: `/admin/articles/${id}/offline`,
    method: 'post'
  })
}

export const adminOnlineArticle = (id) => {
  return request({
    url: `/admin/articles/${id}/online`,
    method: 'post'
  })
}












































