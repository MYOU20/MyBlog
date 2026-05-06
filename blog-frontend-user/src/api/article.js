
import request from '../utils/request'

// ????? API
export const getArticles = (params) => {
    return request({
        url: '/articles',
        method: 'get',
        params
    })
}

export const getArticle = (id) => {
    return request({
        url: `/articles/${id}`,
        method: 'get'
    })
}

// ?????? API
export const createArticle = (data) => {
    return request({
        url: '/articles',
        method: 'post',
        data
    })
}

export const updateArticle = (id, data) => {
    return request({
        url: `/articles/${id}`,
        method: 'put',
        data
    })
}

export const getMyArticles = (params) => {
    return request({
        url: '/articles/my',
        method: 'get',
        params
    })
}

export const offlineArticle = (id) => {
    return request({
        url: `/articles/${id}/offline`,
        method: 'post'
    })
}

export const deleteArticle = (id) => {
    return request({
        url: `/articles/${id}`,
        method: 'delete'
    })
}

// ???? API
export const toggleLike = (articleId) => {
    return request({
        url: `/articles/${articleId}/like`,
        method: 'post'
    })
}

export const getLikeStatus = (articleId) => {
    return request({
        url: `/articles/${articleId}/like/status`,
        method: 'get',
        silent: true // ????????????
    })
}

// ???? API
export const toggleFavorite = (articleId) => {
    return request({
        url: `/articles/${articleId}/favorite`,
        method: 'post'
    })
}

export const getFavoriteStatus = (articleId) => {
    return request({
        url: `/articles/${articleId}/favorite/status`,
        method: 'get',
        silent: true // ????????????
    })
}

export const getMyFavorites = (params) => {
    return request({
        url: '/articles/favorites',
        method: 'get',
        params
    })
}