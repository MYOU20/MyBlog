
import request from '../utils/request'

// 用户端分类API
export const getCategories = () => {
    return request({
        url: '/categories',
        method: 'get',
        silent: true // 静默失败，不显示错误提示（用于首页侧边栏）
    })
}

export const createCategory = (data) => {
    return request({
        url: '/categories',
        method: 'post',
        data
    })
}

export const updateCategory = (id, data) => {
    return request({
        url: `/categories/${id}`,
        method: 'put',
        data
    })
}

export const deleteCategory = (id) => {
    return request({
        url: `/categories/${id}`,
        method: 'delete'
    })
}

export const getCategoryTree = () => {
    return request({
        url: '/categories/tree',
        method: 'get'
    })
}

