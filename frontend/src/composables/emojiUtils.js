/**
 * Emoji 工具函数
 * 将 emoji 字符转换为 Twemoji CDN 图片 URL
 * 解决 Windows 国旗显示为字母的问题
 */

// Twemoji CDN 地址
const TWEMOJI_BASE = 'https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72'

/**
 * 将 emoji 字符转换为 Twemoji 图片 URL
 * 示例：'🇨🇳' → 'https://.../72x72/1f1e8-1f1f3.png'
 */
export function emojiToImageUrl(emoji) {
  if (!emoji) return ''
  try {
    const codePoints = [...emoji]
      .map(c => c.codePointAt(0).toString(16))
      .join('-')
    return `${TWEMOJI_BASE}/${codePoints}.png`
  } catch {
    return ''
  }
}

/**
 * 检查是否为纯文本（非 emoji）
 */
export function isPlainText(text) {
  if (!text) return true
  // emoji 通常不在 BMP 范围内或属于特定 Unicode 区块
  return !/\p{Extended_Pictographic}/u.test(text)
}

/**
 * 将字符串中的 emoji 替换为 Twemoji <img> 标签
 * 用于富文本渲染场景
 */
export function replaceEmojiWithImages(text, size = 20) {
  if (!text) return text

  // 匹配所有 emoji 序列（包括 ZWJ 序列和flag）
  const emojiRegex = /\p{Extended_Pictographic}(?:‍\p{Extended_Pictographic})*|[\u{1f1e6}-\u{1f1ff}]{2}/gu

  return text.replace(emojiRegex, (emoji) => {
    const url = emojiToImageUrl(emoji)
    if (!url) return emoji
    return `<img src="${url}" alt="${emoji}" style="width:${size}px;height:${size}px;vertical-align:middle;display:inline-block" onerror="this.style.display='none';this.parentNode.insertBefore(document.createTextNode('${emoji.replace(/'/g, "\\'")}'),this)">`
  })
}
