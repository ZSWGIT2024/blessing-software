import request from '@/utils/requests'

// 获取当前用户的设置
export const getMySettings = () => request.get('/user/setting')

// 获取其他用户的隐私设置
export const getUserPrivacy = (userId) => request.get(`/user/setting/privacy/${userId}`)

// 保存隐私设置
export const savePrivacy = (data) => request.put('/user/setting/privacy', data)

// 管理员设置禁言
export const adminSetMute = (userId, data) => request.post(`/user/setting/admin/mute/${userId}`, data)

// 管理员设置封禁
export const adminSetBan = (userId, data) => request.post(`/user/setting/admin/ban/${userId}`, data)

// 管理员解除禁言
export const adminReleaseMute = (userId) => request.delete(`/user/setting/admin/mute/${userId}`)

// 管理员解除封禁
export const adminReleaseBan = (userId) => request.delete(`/user/setting/admin/ban/${userId}`)

// 保存社交链接
export const saveSocialLinks = (data) => request.put('/user/setting/social-links', data)

// 获取指定用户的社交链接
export const getUserSocialLinks = (userId) => request.get(`/user/setting/social-links/${userId}`)
