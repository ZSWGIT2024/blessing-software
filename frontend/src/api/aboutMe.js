// aboutMe.js - 关于我相关接口
import request from '@/utils/requests'

// ==================== 公开接口 ====================

// 获取已确认的打赏列表（分页）
export const getDonationsService = (pageNum = 1, pageSize = 20) => {
  return request.get('/aboutMe/donations', {
    params: { pageNum, pageSize }
  })
}

// 获取最新打赏
export const getLatestDonationsService = () => {
  return request.get('/aboutMe/donations/latest')
}

// ==================== 管理员接口 ====================

// 管理员分页查询所有打赏
export const adminGetDonationsService = (params) => {
  return request.get('/admin/aboutMe/list', {
    params: {
      pageNum: params.pageNum || 1,
      pageSize: params.pageSize || 20,
      keyword: params.keyword || '',
      status: params.status
    }
  })
}

// 根据ID查询
export const adminGetDonationService = (id) => {
  return request.get(`/admin/aboutMe/${id}`)
}

// 新增打赏记录
export const adminAddDonationService = (data) => {
  return request.post('/admin/aboutMe', data)
}

// 更新打赏记录
export const adminUpdateDonationService = (data) => {
  return request.put('/admin/aboutMe', data)
}

// 删除打赏记录
export const adminDeleteDonationService = (id) => {
  return request.delete(`/admin/aboutMe/${id}`)
}
