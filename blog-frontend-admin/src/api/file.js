import request from '../utils/request'

export const uploadFile = (file, isTemporary = true) => {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('isTemporary', isTemporary)
  return request({
    url: '/files/upload',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

export const cleanupTempFiles = (urls) => {
  return request({
    url: '/files/cleanup-temp',
    method: 'post',
    data: urls
  })
}

export const uploadMarkdown = (file) => {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/files/upload-markdown',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}










