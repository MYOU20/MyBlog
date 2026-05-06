import request from '../utils/request'

export const adminGetComments = (params) => {
  return request({
    url: '/admin/comments',
    method: 'get',
    params
  })
}

export const adminDeleteComment = (id) => {
  return request({
    url: `/admin/comments/${id}`,
    method: 'delete'
  })
}

export const adminApproveComment = (id) => {
  return request({
    url: `/admin/comments/${id}/approve`,
    method: 'post'
  })
}

export const adminRejectComment = (id) => {
  return request({
    url: `/admin/comments/${id}/reject`,
    method: 'post'
  })
}
