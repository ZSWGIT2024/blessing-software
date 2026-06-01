import request from '@/utils/requests'

// ==================== 分片上传 API ====================

/** MD5秒传检查 + 断点续传恢复 */
export const checkMd5Service = (md5, fileName, fileSize) => {
  return request.post('/oss/upload/check', { md5, fileName, fileSize })
}

/** 初始化分片上传 */
export const initChunkUploadService = (data) => {
  return request.post('/oss/upload/init', data)
}

/** 上传单个分片（通过backend代理，FormData） */
export const uploadChunkService = (formData) => {
  return request.post('/oss/upload/chunk', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/** 获取分片直传OSS的签名URL（推荐：前端直接PUT到OSS，绕过backend，速度最快） */
export const getChunkUploadUrlService = (uploadId, partNumber, contentType) => {
  return request.get('/oss/upload/chunk-url', {
    params: { uploadId, partNumber, contentType }
  })
}

/** 完成分片上传 */
export const completeChunkUploadService = (uploadId, partETags) => {
  return request.post('/oss/upload/complete', { uploadId, partETags })
}

/** 取消分片上传 */
export const abortChunkUploadService = (uploadId) => {
  return request.post('/oss/upload/abort', { uploadId })
}

/** 查询已上传分片（断点续传） */
export const getChunkProgressService = (uploadId) => {
  return request.get(`/oss/upload/progress/${uploadId}`)
}

/** 小文件直接上传（<5MB） */
export const directUploadService = (formData) => {
  return request.post('/oss/upload/direct', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/** 获取上传签名（直传OSS用） */
export const getUploadSignatureService = (data) => {
  return request.post('/oss/upload/signature', data)
}

/** 注册MD5（直传OSS成功后调用，使秒传生效） */
export const registerMd5Service = (data) => {
  return request.post('/oss/upload/register-md5', data)
}
