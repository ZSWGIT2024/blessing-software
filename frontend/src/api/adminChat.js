import request from '@/utils/requests'

// 世界聊天消息
export const getWorldMessagesService = (params) =>
  request.get('/admin/chat/world', { params })

export const deleteWorldMessageService = (messageId) =>
  request.delete(`/admin/chat/world/${encodeURIComponent(messageId)}`)

// 私聊消息
export const getPrivateMessagesService = (params) =>
  request.get('/admin/chat/private', { params })

export const deletePrivateMessageService = (messageId) =>
  request.delete(`/admin/chat/private/${encodeURIComponent(messageId)}`)

// 群聊消息
export const getGroupMessagesService = (params) =>
  request.get('/admin/chat/group', { params })

export const deleteGroupMessageService = (messageId) =>
  request.delete(`/admin/chat/group/${encodeURIComponent(messageId)}`)

// 统计
export const getChatStatisticsService = () =>
  request.get('/admin/chat/statistics')
