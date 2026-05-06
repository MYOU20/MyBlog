import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const request = axios.create({
    baseURL: '/api',
    timeout: 10000
})

// 请求拦截器
request.interceptors.request.use(
    config => {
        const token = localStorage.getItem('token')
        if (token) {
            config.headers.Authorization = `Bearer ${token}`
        }
        return config
    },
    error => {
        return Promise.reject(error)
    }
)

// 响应拦截器
request.interceptors.response.use(
    response => {
        const res = response.data
        if (res.code === 200) {
            return res
        } else {
            // 检查是否需要静默失败
            const silent = response.config?.silent
            if (!silent) {
                handleError(res.code, res.message)
            }
            return Promise.reject(new Error(res.message || '请求失败'))
        }
    },
    error => {
        // 检查是否需要静默失败
        const silent = error.config?.silent

        if (error.response) {
            const { status, data } = error.response

            // 对于401错误，如果是静默模式且是未登录状态，不显示错误
            if (status === 401 && silent) {
                // 静默处理，不显示错误消息
                return Promise.reject(error)
            }

            if (!silent) {
                switch (status) {
                    case 401:
                        localStorage.removeItem('token')
                        router.push('/login')
                        ElMessage.error(data?.message || '登录已过期，请重新登录')
                        break
                    case 403:
                        ElMessage.error(data?.message || '无权限访问')
                        break
                    case 404:
                        ElMessage.error(data?.message || '请求的资源不存在')
                        break
                    case 500:
                        ElMessage.error(data?.message || '服务器内部错误，请稍后重试')
                        break
                    default:
                        if (data && data.code) {
                            handleError(data.code, data.message)
                        } else {
                            ElMessage.error(data?.message || `请求失败 (${status})`)
                        }
                }
            }
        } else if (error.request && !silent) {
            ElMessage.error('网络错误，请检查网络连接')
        } else if (!silent) {
            ElMessage.error('请求配置错误')
        }
        return Promise.reject(error)
    }
)

function handleError(code, message) {
    switch (code) {
        case 400:
            ElMessage.warning(message || '请求参数错误')
            break
        case 401:
            localStorage.removeItem('token')
            router.push('/login')
            ElMessage.error(message || '请先登录')
            break
        case 403:
            ElMessage.error(message || '无权限访问')
            break
        case 404:
            ElMessage.warning(message || '资源不存在')
            break
        default:
            ElMessage.error(message || '请求失败')
    }
}

export default request























