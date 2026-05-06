import request from '../utils/request'

export const getTags = (params) => {
  return request({
    url: '/tags',
    method: 'get',
    params
  })
}

export const createTag = (data) => {
  return request({
    url: '/tags',
    method: 'post',
    data
  })
}

export const deleteTag = (id) => {
  return request({
    url: `/tags/${id}`,
    method: 'delete'
  })
}

export const updateTag = (id, data) => {
  return request({
    url: `/tags/${id}`,
    method: 'put',
    data
  })
}
