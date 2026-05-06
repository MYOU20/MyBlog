import request from '../utils/request'

// 管理端分类API
export const adminGetCategories = () => {
  return request({
    url: '/admin/categories',
    method: 'get'
  })
}

export const adminCreateCategory = (data) => {
  return request({
    url: '/admin/categories',
    method: 'post',
    data
  })
}

export const adminUpdateCategory = (id, data) => {
  return request({
    url: `/admin/categories/${id}`,
    method: 'put',
    data
  })
}

export const adminDeleteCategory = (id) => {
  return request({
    url: `/admin/categories/${id}`,
    method: 'delete'
  })
}












































