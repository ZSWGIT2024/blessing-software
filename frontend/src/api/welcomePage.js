// welcomePage.js - 欢迎页面相关接口
import request from '@/utils/requests'

// ==================== 公开接口 ====================

// 获取当前启用的欢迎页配置
export const getActiveWelcomePageService = () => {
  return request.get('/welcomePage/active')
}

// ==================== 用户 dismiss 接口 ====================

// 检查当前用户今天是否已点击"不再展示"
export const checkWelcomePageDismissTodayService = () => {
  return request.get('/welcomePage/dismiss/today')
}

// 点击"今天不再展示"
export const dismissWelcomePageTodayService = () => {
  return request.post('/welcomePage/dismiss')
}

// ==================== 管理员接口 ====================

// 查询全部记录
export const adminGetWelcomePagesService = () => {
  return request.get('/admin/welcomePage/list')
}

// 查单条
export const adminGetWelcomePageService = (id) => {
  return request.get(`/admin/welcomePage/${id}`)
}

// 新增
export const adminAddWelcomePageService = (data) => {
  return request.post('/admin/welcomePage', data)
}

// 更新
export const adminUpdateWelcomePageService = (data) => {
  return request.put('/admin/welcomePage', data)
}

// 启用（自动禁用其他）
export const activateWelcomePageService = (id) => {
  return request.post(`/admin/welcomePage/${id}/activate`)
}
