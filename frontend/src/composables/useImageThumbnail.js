import { loadImage } from '@/utils/cropImage'

/**
 * 生成图片缩略图 composable
 *
 * 将原图缩放到最大边 maxDimension px，输出 JPEG 格式，
 * 用于自动生成 ArtFrame 封面缩略图，减少首屏加载体积。
 *
 * 用法：
 *   const { generateThumbnail } = useImageThumbnail()
 *   const thumbFile = await generateThumbnail(fileObj)
 */
export function useImageThumbnail() {

  /**
   * 从 File 生成缩略图 File
   * @param {File} file - 原始图片文件
   * @param {Object} [options]
   * @param {number} [options.maxDimension=600] - 缩略图最大边长（px）
   * @param {number} [options.quality=0.85] - JPEG 压缩质量 0~1
   * @returns {Promise<File>} 缩略图 File（约 20~80KB）
   */
  async function generateThumbnail(file, { maxDimension = 600, quality = 0.85 } = {}) {
    // 1. 加载原始图片
    const img = await loadImage(file)

    // 2. 等比例缩放，保证不超过 maxDimension
    let { width, height } = img
    if (width > height && width > maxDimension) {
      height = Math.round(height * maxDimension / width)
      width = maxDimension
    } else if (height > maxDimension) {
      width = Math.round(width * maxDimension / height)
      height = maxDimension
    }

    // 3. Canvas 绘制并导出
    const canvas = document.createElement('canvas')
    canvas.width = width
    canvas.height = height
    const ctx = canvas.getContext('2d')
    ctx.drawImage(img, 0, 0, width, height)

    return new Promise((resolve, reject) => {
      canvas.toBlob((blob) => {
        if (blob) {
          const thumbName = file.name.replace(/\.[^/.]+$/, '_thumb.jpg')
          resolve(new File([blob], thumbName, { type: 'image/jpeg' }))
        } else {
          reject(new Error('缩略图生成失败'))
        }
      }, 'image/jpeg', quality)
    })
  }

  return { generateThumbnail }
}
