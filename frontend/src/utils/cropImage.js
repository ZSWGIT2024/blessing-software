/**
 * 从 File/Blob 加载为 HTMLImageElement
 */
export const loadImage = (file) => {
  return new Promise((resolve, reject) => {
    const img = new Image()
    const reader = new FileReader()
    reader.onload = (e) => { img.src = e.target.result }
    reader.onerror = () => reject(new Error('文件读取失败'))
    img.onload = () => resolve(img)
    img.onerror = () => reject(new Error('图片加载失败'))
    reader.readAsDataURL(file)
  })
}

/**
 * 将圆形裁剪结果输出为 File
 * @param {HTMLImageElement} img 原始图片
 * @param {Object} crop  裁剪参数 { cx, cy, radius }（均为原始图片坐标）
 * @param {String} originalName 原文件名（用于生成输出文件名）
 * @param {Number} outputSize 输出正方形边长（px），默认 400
 */
export const exportCircleCrop = (img, crop, originalName, outputSize = 400) => {
  const r = crop.radius
  const size = Math.min(outputSize, r * 2) // 不超过原始分辨率
  const canvas = document.createElement('canvas')
  canvas.width = size
  canvas.height = size
  const ctx = canvas.getContext('2d')

  ctx.beginPath()
  ctx.arc(size / 2, size / 2, size / 2, 0, Math.PI * 2)
  ctx.clip()
  ctx.drawImage(img, crop.cx - r, crop.cy - r, r * 2, r * 2, 0, 0, size, size)

  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => {
      if (blob) {
        // WebP supports alpha transparency, much smaller than PNG
        resolve(new File([blob], originalName.replace(/\.[^/.]+$/, '.webp'), { type: 'image/webp' }))
      } else {
        reject(new Error('裁剪失败'))
      }
    }, 'image/webp', 0.85)
  })
}

/**
 * 将矩形裁剪结果输出为 File（自动限制最大尺寸 1200px，JPEG 压缩）
 * @param {HTMLImageElement} img 原始图片
 * @param {Object} rect 裁剪矩形 { x, y, w, h }（均为原始图片坐标）
 * @param {String} originalName 原文件名
 * @param {Number} maxDim 最大宽/高，默认 1200
 */
export const exportRectCrop = (img, rect, originalName, maxDim = 1200) => {
  let outW = rect.w
  let outH = rect.h
  if (Math.max(outW, outH) > maxDim) {
    const ratio = maxDim / Math.max(outW, outH)
    outW = Math.round(outW * ratio)
    outH = Math.round(outH * ratio)
  }

  const canvas = document.createElement('canvas')
  canvas.width = outW
  canvas.height = outH
  const ctx = canvas.getContext('2d')
  ctx.drawImage(img, rect.x, rect.y, rect.w, rect.h, 0, 0, outW, outH)

  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => {
      if (blob) {
        resolve(new File([blob], originalName.replace(/\.[^/.]+$/, '.jpg'), { type: 'image/jpeg' }))
      } else {
        reject(new Error('裁剪失败'))
      }
    }, 'image/jpeg', 0.85)
  })
}
