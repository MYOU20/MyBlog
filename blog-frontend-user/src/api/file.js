import request from '../utils/request'

/**
 * 上传文件（图片等）
 * @param {File} file 文件
 * @param {boolean} isTemporary 是否为临时文件（编辑文章时上传的，如果取消需要清理）
 * @param {number} articleId 文章ID（可选）
 * @param {string} articleName 文章名称，用于组织文件夹
 */
export const uploadFile = (file, isTemporary = true, articleId = null, articleName = null) => {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('isTemporary', isTemporary)
  if (articleId) {
    formData.append('articleId', articleId)
  }
  if (articleName) {
    formData.append('articleName', articleName)
  }
  return request({
    url: '/files/upload',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

/**
 * 清理临时文件
 * @param {string[]} urls 要清理的文件URL列表
 */
export const cleanupTempFiles = (urls) => {
  return request({
    url: '/files/cleanup-temp',
    method: 'post',
    data: urls
  })
}

/**
 * 上传Markdown文件并解析为文章
 * @param {File} file 文件
 * @param {number} articleId 文章ID（可选）
 * @param {string} articleName 文章名称，用于组织文件夹
 */
export const uploadMarkdown = (file, articleId = null, articleName = null) => {
  const formData = new FormData()
  formData.append('file', file)
  if (articleId) {
    formData.append('articleId', articleId)
  }
  if (articleName) {
    formData.append('articleName', articleName)
  }
  return request({
    url: '/files/upload-markdown',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}










