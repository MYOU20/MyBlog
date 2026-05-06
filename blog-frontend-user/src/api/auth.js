import request from '../utils/request'

export const login = (data) => {
  return request({
    url: '/auth/login',
    method: 'post',
    data
  })
}

export const getUserInfo = () => {
  return request({
    url: '/auth/info',
    method: 'get',
    silent: true // 静默失败：token 过期时不弹错也不强制跳转
  })
}












































