/**
 * 密码哈希工具 — 使用 Web Crypto API 对密码做 SHA-256 客户端哈希
 * 避免明文密码在网络传输中泄露
 */

/**
 * SHA-256 哈希（返回 64 位小写 hex 字符串）
 * @param {string} data - 原始数据
 * @returns {Promise<string>} 64位十六进制哈希值
 */
export async function sha256(data) {
  const encoder = new TextEncoder()
  const buffer = encoder.encode(data)
  const hashBuffer = await crypto.subtle.digest('SHA-256', buffer)
  return Array.from(new Uint8Array(hashBuffer))
    .map(b => b.toString(16).padStart(2, '0'))
    .join('')
}

/**
 * 对密码做客户端哈希（SHA-256）
 * @param {string} password - 原始明文密码
 * @returns {Promise<string>} 64位hex哈希值
 */
export function hashPassword(password) {
  return sha256(password)
}
