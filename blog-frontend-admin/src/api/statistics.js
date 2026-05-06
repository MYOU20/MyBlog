import request from '../utils/request'

export const getStatistics = (params) => {
  return request({
    url: '/statistics',
    method: 'get',
    params
  })
}

export const getTodayStatistics = () => {
  return request({
    url: '/admin/statistics/today',
    method: 'get'
  })
}

export const getDateStatistics = (date) => {
  return request({
    url: `/admin/statistics/date/${date}`,
    method: 'get'
  })
}
