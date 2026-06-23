import request from '@/utils/requests'

/** 获取当前用户最近搜索历史 */
export const getSearchHistory = () => {
  return request.get('/api/search-history/list')
}

/** 保存一条搜索关键词 */
export const saveSearchHistory = (keyword) => {
  return request.post('/api/search-history/save', { keyword })
}

/** 清空当前用户全部搜索历史 */
export const clearSearchHistory = () => {
  return request.delete('/api/search-history/clear')
}
