import { ref } from 'vue'
import SparkMD5 from 'spark-md5'
import {
  checkMd5Service,
  initChunkUploadService,
  uploadChunkService,
  completeChunkUploadService,
  abortChunkUploadService,
  getUploadSignatureService,
  registerMd5Service
} from '@/api/upload'

/**
 * 分片上传 composable — 秒传、断点续传、实时进度、大文件分片
 *
 * 小于5MB文件直传OSS（单跳，真实进度），大文件按1~10MB分片顺序上传。
 *
 * @param {Object} options
 * @param {string} options.folder
 * @param {number} options.smallFileThreshold - 默认 5MB
 */
export function useChunkedUpload(options = {}) {
  const folder = options.folder || 'media'
  const smallFileThreshold = options.smallFileThreshold || 5 * 1024 * 1024

  const progress = ref(0)
  const status = ref('idle')
  const error = ref(null)
  const uploadIdRef = ref(null)

  let abortCtrl = null

  /** 计算文件MD5（增量读取，0~100% 回调） */
  function computeMd5(file, onProgress) {
    return new Promise((resolve, reject) => {
      const readSize = 2 * 1024 * 1024
      const totalChunks = Math.ceil(file.size / readSize)
      const spark = new SparkMD5.ArrayBuffer()
      const reader = new FileReader()
      let currentChunk = 0

      reader.onload = (e) => {
        spark.append(e.target.result)
        currentChunk++
        if (onProgress) onProgress(Math.round(currentChunk * 100 / totalChunks))
        if (currentChunk < totalChunks) {
          readNext()
        } else {
          resolve(spark.end())
        }
      }
      reader.onerror = () => reject(new Error('MD5计算失败'))

      function readNext() {
        const start = currentChunk * readSize
        const end = Math.min(start + readSize, file.size)
        reader.readAsArrayBuffer(file.slice(start, end))
      }
      readNext()
    })
  }

  /**
   * 小文件直传OSS（获取签名URL，XHR PUT 直传到OSS，真实进度）
   * @returns {{ fileUrl, objectName }}
   */
  function uploadSmallFileDirect(file, onProgress) {
    return new Promise(async (resolve, reject) => {
      try {
        // 1. 获取签名URL
        const sigRes = await getUploadSignatureService({
          fileName: file.name, fileSize: file.size, folder,
          contentType: file.type || 'application/octet-stream'
        })
        if (sigRes.code !== 0) throw new Error(sigRes.msg || '获取签名失败')
        const { host, objectName, signedUrl } = sigRes.data

        // 2. 直传OSS
        const xhr = new XMLHttpRequest()
        xhr.open('PUT', signedUrl)
        xhr.setRequestHeader('Content-Type', file.type || 'application/octet-stream')

        xhr.upload.onprogress = (e) => {
          if (e.lengthComputable && onProgress) {
            onProgress(Math.round(e.loaded * 100 / e.total))
          }
        }
        xhr.onload = () => {
          if (xhr.status === 200 || xhr.status === 204) {
            resolve({ fileUrl: host + '/' + objectName, objectName })
          } else {
            reject(new Error('OSS error ' + xhr.status))
          }
        }
        xhr.onerror = () => reject(new Error('网络错误'))
        xhr.onabort = () => reject(new DOMException('cancelled', 'CanceledError'))
        abortCtrl.signal.addEventListener('abort', () => xhr.abort())
        xhr.send(file)
      } catch (e) {
        reject(e)
      }
    })
  }

  /** 通过backend代理上传单个分片（FormData） */
  async function uploadPartViaBackend(uploadId, partNumber, file, start, end) {
    const blob = file.slice(start, end)
    const fd = new FormData()
    fd.append('uploadId', uploadId)
    fd.append('partNumber', partNumber)
    fd.append('chunk', blob, `chunk_${partNumber}`)

    const res = await uploadChunkService(fd)
    if (res.code !== 0) throw new Error(res.msg || `分片${partNumber}上传失败`)
    return { partNumber: res.data.partNumber, eTag: res.data.eTag }
  }

  /** 分片上传主流程 */
  async function upload(file, onProgress) {
    const ctrl = new AbortController()
    abortCtrl = ctrl
    progress.value = 0
    error.value = null
    uploadIdRef.value = null

    try {
      // ===== 1. 计算 MD5（0%~10%） =====
      status.value = 'hashing'
      const md5 = await computeMd5(file, (hashPct) => {
        progress.value = Math.round(hashPct * 0.1)
        onProgress?.(progress.value)
      })
      if (ctrl.signal.aborted) return null

      // ===== 2. 秒传检查 + 断点续传 =====
      status.value = 'checking'
      const checkRes = await checkMd5Service(md5, file.name, file.size)
      if (checkRes.code !== 0) throw new Error(checkRes.msg || '检查失败')

      const checkData = checkRes.data
      if (checkData.exists) {
        status.value = 'success'
        progress.value = 100
        onProgress?.(100)
        return { fileUrl: checkData.fileUrl, objectName: checkData.objectName, md5, instant: true }
      }
      if (ctrl.signal.aborted) return null

      // ===== 3. 小文件 → 直传OSS（真实进度） =====
      if (file.size <= smallFileThreshold) {
        status.value = 'uploading'
        const result = await uploadSmallFileDirect(file, (uploadPct) => {
          // 直传OSS真实进度: 10%~99%
          progress.value = 10 + Math.round(uploadPct * 0.89)
          onProgress?.(progress.value)
        })
        if (ctrl.signal.aborted) return null

        // 注册MD5使秒传生效
        registerMd5Service({
          md5, fileUrl: result.fileUrl, objectName: result.objectName, fileName: file.name
        }).catch(() => {})

        status.value = 'success'
        progress.value = 100
        onProgress?.(100)
        return { fileUrl: result.fileUrl, objectName: result.objectName, md5, instant: false }
      }

      // ===== 4. 大文件分片上传 =====
      let uploadId, objectName, chunkSize
      const existingPartETags = []

      if (checkData.resume) {
        uploadId = checkData.uploadId
        objectName = checkData.objectName
        chunkSize = checkData.chunkSize
        for (const p of (checkData.parts || [])) {
          existingPartETags.push({ partNumber: p.partNumber, eTag: p.eTag })
        }
      } else {
        const initRes = await initChunkUploadService({
          fileName: file.name, fileSize: file.size, folder, md5
        })
        if (initRes.code !== 0) throw new Error(initRes.msg || '初始化失败')
        uploadId = initRes.data.uploadId
        objectName = initRes.data.objectName
        chunkSize = initRes.data.chunkSize || 1 * 1024 * 1024
      }
      uploadIdRef.value = uploadId
      if (ctrl.signal.aborted) return null

      // ===== 5. 顺序上传分片（10%~99%） =====
      status.value = 'uploading'
      const totalChunks = Math.ceil(file.size / chunkSize)
      const uploadedSet = new Set(existingPartETags.map(p => p.partNumber))
      const partETags = [...existingPartETags]
      const pending = []
      for (let i = 1; i <= totalChunks; i++) {
        if (!uploadedSet.has(i)) pending.push(i)
      }

      const doneBase = uploadedSet.size
      for (let idx = 0; idx < pending.length; idx++) {
        if (ctrl.signal.aborted) return null
        const partNumber = pending[idx]
        const start = (partNumber - 1) * chunkSize
        const end = Math.min(start + chunkSize, file.size)

        const tag = await uploadPartViaBackend(uploadId, partNumber, file, start, end)
        partETags.push(tag)

        const doneCount = doneBase + idx + 1
        progress.value = Math.min(10 + Math.round(doneCount * 89 / totalChunks), 99)
        onProgress?.(progress.value)
      }
      if (ctrl.signal.aborted) return null

      // ===== 6. 合并 =====
      status.value = 'completing'
      progress.value = 99
      onProgress?.(99)

      const finishRes = await completeChunkUploadService(uploadId, partETags)
      if (finishRes.code !== 0) throw new Error(finishRes.msg || '合并失败')

      status.value = 'success'
      progress.value = 100
      onProgress?.(100)

      return {
        fileUrl: finishRes.data.fileUrl,
        objectName: finishRes.data.objectName,
        md5,
        instant: false
      }

    } catch (e) {
      if (e.name === 'CanceledError' || e.message === 'cancelled') {
        status.value = 'cancelled'
        return null
      }
      status.value = 'error'
      error.value = e.message || '上传失败'
      return null
    }
  }

  function cancel() {
    abortCtrl?.abort()
    status.value = 'cancelled'
  }

  async function abortOss(uploadId) {
    if (uploadId) {
      try { await abortChunkUploadService(uploadId) } catch (_) {}
    }
  }

  return { upload, cancel, abort: abortOss, progress, status, error, uploadId: uploadIdRef }
}
