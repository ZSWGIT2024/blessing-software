import request from '@/utils/requests'

/**
 * ES 媒体作品搜索（AI作品 + 用户上传）
 * @param {Object} params
 * @param {string} params.keyword - 搜索关键词
 * @param {string} [params.mediaSource] - "user_media"(AI) / "submit_media"(用户上传) / 不传=全部
 * @param {string} [params.mediaType] - "image" / "video"
 * @param {string} [params.category] - 分类筛选
 * @param {string} [params.status] - 状态筛选
 * @param {boolean} [params.isPublic] - 是否公开
 * @param {number} [params.pageNum=1] - 页码
 * @param {number} [params.pageSize=20] - 每页大小
 * @param {string} [params.orderBy='score'] - 排序: score/uploadTime/viewCount/likeCount
 */
export const searchMediaByEs = (params) => {
  return request.get('/api/es/media/search', { params })
}

/**
 * ES 搜索建议（自动补全）
 * @param {Object} params
 * @param {string} params.keyword - 当前输入关键词
 * @param {string} [params.mediaSource] - "user_media" / "submit_media"
 * @param {number} [params.limit=8] - 返回条数
 */
export const suggestMediaByEs = (params) => {
  return request.get('/api/es/media/suggest', { params })
}

/**
 * ES 用户搜索
 * @param {Object} params
 * @param {string} params.keyword - 搜索关键词
 * @param {string} [params.status] - 状态筛选（管理员用）
 * @param {number} [params.vipType] - VIP类型筛选（管理员用）
 * @param {number} [params.minLevel] - 最低等级（管理员用）
 * @param {number} [params.maxLevel] - 最高等级（管理员用）
 * @param {number} [params.pageNum=1] - 页码
 * @param {number} [params.pageSize=20] - 每页大小
 */
export const searchUserByEs = (params) => {
  return request.get('/api/es/user/search', { params })
}

/**
 * ES 群聊搜索
 * @param {Object} params
 * @param {string} params.keyword - 搜索关键词
 * @param {number} [params.pageNum=1] - 页码
 * @param {number} [params.pageSize=20] - 每页大小
 */
export const searchGroupByEs = (params) => {
  return request.get('/api/es/group/search', { params })
}
