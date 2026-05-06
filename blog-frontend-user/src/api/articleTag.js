import request from '../utils/request'

/**
 * 获取文章的标签列表
 */
export const getArticleTags = (articleId) => {
  return request({
    url: `/articles/${articleId}/tags`,
    method: 'get'
  })
}

/**
 * 设置文章标签
 */
export const setArticleTags = (articleId, tagIds) => {
  return request({
    url: `/articles/${articleId}/tags`,
    method: 'post',
    data: { tagIds }
  })
}
