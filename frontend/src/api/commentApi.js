// 评论系统 API（使用 fetch 绕过 axios 拦截器的 Result 格式检查，
// 因为 CommentController 返回 { success, ... } 而非 { code, ... } 格式）

const API_BASE = '/api/user/comments'

const fetchJSON = async (url, options = {}) => {
  const tk = localStorage.getItem('accessToken') || ''
  const headers = {
    'Content-Type': 'application/json',
    ...options.headers
  }
  if (tk) headers['Authorization'] = 'Bearer ' + tk
  const res = await fetch(url, { ...options, headers })
  return res.json()
}

// 获取作品评论列表（分页）
export const getMediaComments = (mediaId, mediaSource = 'user_media', page = 1, size = 20) => {
  return fetchJSON(`${API_BASE}/media/${mediaId}?page=${page}&size=${size}&mediaSource=${encodeURIComponent(mediaSource)}`)
}

// 发表评论
export const addComment = (data) => {
  return fetchJSON(API_BASE, { method: 'POST', body: JSON.stringify(data) })
}

// 回复评论
export const replyComment = (data) => {
  return fetchJSON(`${API_BASE}/reply`, { method: 'POST', body: JSON.stringify(data) })
}

// 删除自己的评论
export const deleteComment = (commentId) => {
  return fetchJSON(`${API_BASE}/${commentId}`, { method: 'DELETE' })
}

// 获取评论的回复列表
export const getCommentReplies = (commentId) => {
  return fetchJSON(`${API_BASE}/${commentId}/replies`)
}

// 点赞评论
export const likeComment = (commentId) => {
  return fetchJSON(`${API_BASE}/${commentId}/like`, { method: 'POST' })
}

// 取消点赞评论
export const unlikeComment = (commentId) => {
  return fetchJSON(`${API_BASE}/${commentId}/like`, { method: 'DELETE' })
}

// 检查评论点赞状态
export const checkCommentLikeStatus = (commentId) => {
  return fetchJSON(`${API_BASE}/${commentId}/like/status`)
}

// 举报评论
export const reportComment = (commentId, reason) => {
  return fetchJSON(`${API_BASE}/${commentId}/report?reason=${encodeURIComponent(reason || '')}`, { method: 'POST' })
}

// 获取评论详情
export const getCommentDetail = (commentId) => {
  return fetchJSON(`${API_BASE}/${commentId}`)
}
