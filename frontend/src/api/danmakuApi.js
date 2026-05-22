import request from '@/utils/requests'

export const sendDanmaku = (data) => request.post('/danmaku/send', data)

export const getDanmakuList = (videoId, mediaSource) =>
  request.get('/danmaku/list', { params: { videoId, mediaSource } })

export const deleteDanmaku = (id, userId) =>
  request.delete(`/danmaku/${id}`, { params: { userId } })
