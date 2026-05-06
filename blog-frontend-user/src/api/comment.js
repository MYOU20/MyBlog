import request from '../utils/request'

export const getCommentTree = (articleId) => {
  return request({
    url: '/comments/tree',
    method: 'get',
    params: { articleId }
  })
}

export const createComment = (data) => {
  return request({
    url: '/comments',
    method: 'post',
    data
  })
}












































