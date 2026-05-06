
import request from '../utils/request'

export const getTags = () => {
    return request({
        url: '/tags',
        method: 'get',
        silent: true // 静默失败，不显示错误提示（用于首页侧边栏）
    })
}























