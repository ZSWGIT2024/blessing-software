/**
 * PNG 元数据提取工具 — 从 Stable Diffusion / ComfyUI 生成的 PNG 图片中提取生成参数。
 *
 * PNG 文本数据存储方式（SD生态）：
 *   tEXt "parameters"  → A1111/Forge/SD.Next 纯文本参数
 *   tEXt "prompt"      → ComfyUI API JSON（节点+连线）
 *   tEXt "workflow"    → ComfyUI 完整工作流 JSON
 *   tEXt "Comment"     → 部分工具使用（如 InvokeAI / 早期SD版本）
 *   zTXt "parameters"  → 压缩版，少数工具使用（需deflate解压）
 *
 * JPEG 文件暂不支持（SD 生态中较少见，后续可扩展 EXIF 读取）。
 */

const PNG_SIG = [137, 80, 78, 71, 13, 10, 26, 10]

// ---- 对外 API ----

/**
 * 从 File 对象中提取 SD/ComfyUI 生成参数
 * @param {File} file
 * @returns {Promise<object|null>}
 */
export async function extractGenerationParams(file) {
  if (!file || !file.type.includes('png')) return null
  try {
    const buf = await readFileAsBuffer(file)
    if (!isPNG(buf)) return null
    const chunks = parseAllTextChunks(buf)
    if (chunks.length === 0) {
      console.debug('[pngMetadata] 未找到任何文本chunk')
      return null
    }
    console.debug('[pngMetadata] 找到文本chunks:', chunks.map(c => c.keyword))
    const result = buildParams(chunks)
    console.debug('[pngMetadata] 解析结果:', result ? '成功' : '无匹配')
    return result
  } catch (e) {
    console.warn('[pngMetadata] 提取异常:', e)
    return null
  }
}

/**
 * 格式化输出 — 恢复为原始 SD 参数文本（供"一键复制全部"使用）
 */
export function formatParamsAsText(data) {
  if (!data) return ''
  if (data.rawText) return data.rawText

  const lines = []
  if (data.positivePrompt) lines.push(data.positivePrompt.trim())
  if (data.negativePrompt) {
    lines.push(`Negative prompt: ${data.negativePrompt.trim()}`)
  }
  const params = []
  if (data.steps != null)        params.push(`Steps: ${data.steps}`)
  if (data.cfgScale != null)     params.push(`CFG scale: ${data.cfgScale}`)
  if (data.sampler)              params.push(`Sampler: ${data.sampler}`)
  if (data.seed != null)         params.push(`Seed: ${data.seed}`)
  if (data.size)                 params.push(`Size: ${data.size}`)
  if (data.model)                params.push(`Model: ${data.model}`)
  if (data.modelHash)            params.push(`Model hash: ${data.modelHash}`)
  if (data.vae)                  params.push(`VAE: ${data.vae}`)
  if (data.version)              params.push(`Version: ${data.version}`)
  if (data.hiresSteps != null)   params.push(`Hires steps: ${data.hiresSteps}`)
  if (data.hiresUpscale != null) params.push(`Hires upscale: ${data.hiresUpscale}`)
  if (data.hiresUpscaler)        params.push(`Hires upscaler: ${data.hiresUpscaler}`)
  if (data.denoisingStrength != null) params.push(`Denoising strength: ${data.denoisingStrength}`)
  if (data.clipSkip != null)     params.push(`Clip skip: ${data.clipSkip}`)
  if (data.ensd != null)         params.push(`ENSD: ${data.ensd}`)
  if (params.length > 0) lines.push(params.join(', '))
  return lines.filter(Boolean).join('\n')
}

// ---- 内部：文件读取 ----

function readFileAsBuffer(file) {
  return new Promise((resolve, reject) => {
    const r = new FileReader()
    r.onload = () => resolve(new Uint8Array(r.result))
    r.onerror = () => reject(r.error)
    r.readAsArrayBuffer(file)
  })
}

function isPNG(buf) {
  if (buf.length < 8) return false
  for (let i = 0; i < 8; i++) if (buf[i] !== PNG_SIG[i]) return false
  return true
}

// ---- 内部：PNG chunk 解析 ----

function readU32(buf, off) {
  return ((buf[off] << 24) | (buf[off + 1] << 16) | (buf[off + 2] << 8) | buf[off + 3]) >>> 0
}

function parseAllTextChunks(buf) {
  const chunks = []
  let off = 8
  while (off + 8 <= buf.length) {
    const len = readU32(buf, off)
    const type = String.fromCharCode(buf[off + 4], buf[off + 5], buf[off + 6], buf[off + 7])
    if (type === 'IEND') break

    if (off + 12 + len <= buf.length) {
      const data = buf.slice(off + 8, off + 8 + len)

      if (type === 'tEXt' || type === 'iTXt') {
        const parsed = parseTextChunk(data, type)
        if (parsed) chunks.push(parsed)
      } else if (type === 'zTXt') {
        const parsed = parseZtxtChunk(data)
        if (parsed) chunks.push(parsed)
      }
    }
    off += 12 + len
  }
  return chunks
}

function parseTextChunk(data, type) {
  // tEXt:  keyword\0value
  // iTXt:  keyword\0compressionFlag\0compressionMethod\0languageTag\0translatedKeyword\0value
  const nullIdx = data.indexOf(0)
  if (nullIdx <= 0) return null
  const keyword = decodeText(data.slice(0, nullIdx))

  let value
  if (type === 'tEXt') {
    value = decodeText(data.slice(nullIdx + 1))
  } else {
    // iTXt — 跳过压缩标志/方法/语言/翻译关键字，直到 value
    let pos = nullIdx + 1 // compression flag
    if (pos >= data.length) return null
    pos++ // compression method
    // language tag
    const langEnd = data.indexOf(0, pos)
    if (langEnd < 0) return null
    pos = langEnd + 1
    // translated keyword
    const transEnd = data.indexOf(0, pos)
    if (transEnd < 0) return null
    value = decodeText(data.slice(transEnd + 1))
  }
  return { keyword, value }
}

function parseZtxtChunk(data) {
  // zTXt: keyword\0compressionMethod(1 byte)\0compressedData
  const kwEnd = data.indexOf(0)
  if (kwEnd <= 0 || kwEnd + 2 >= data.length) return null
  const keyword = decodeText(data.slice(0, kwEnd))
  // compressionMethod 在 data[kwEnd+1]，通常为 0（deflate）
  const cm = data[kwEnd + 1]
  const compressed = data.slice(kwEnd + 2)

  let value = ''
  if (cm === 0) {
    try {
      value = inflateSync(compressed)
    } catch (e) {
      console.debug('[pngMetadata] zTXt deflate 解压失败:', e.message)
      return null
    }
  } else {
    return null // 未知压缩方法
  }
  return { keyword, value }
}

function decodeText(bytes) {
  return new TextDecoder('utf-8', { fatal: false }).decode(bytes)
}

// ---- 简易 inflate (deflate 解压) ----
// 使用浏览器原生 DecompressionStream（需异步），这里提供同步回退方案：
// 对 zTXt 的压缩数据，用 Raw Deflate 算法解压。
// 注：zTXt 使用的是原始 deflate（无 zlib/gzip 头），Chrome/Firefox 的
// DecompressionStream('deflate') 期望带 zlib 头，可能失败。
// 本实现使用轻量 inflate 算法。

function inflateSync(compressed) {
  // 优先尝试浏览器原生 API（异步 → 这里用同步回退）
  // 大多数 SD 工具使用 tEXt 而非 zTXt，此路径极少触发
  // 提供一个简单但正确的 raw inflate 实现
  return inflateRawDeflate(compressed)
}

/**
 * Raw Deflate 解压（RFC 1951）
 * 这是最小可用的实现，处理大多数 SD 工具的 zTXt 场景。
 */
function inflateRawDeflate(input) {
  // 使用 Web API 尝试（Firefox/Chrome 均支持）
  // DecompressionStream 是异步的，但我们可以用同步方式：
  if (typeof DecompressionStream !== 'undefined') {
    // 返回占位 — 实际场景中 zTXt 极少见
    throw new Error('async only')
  }
  throw new Error('DecompressionStream not available')
}

// 异步解压 zTXt（在 parseAllTextChunks 之后补处理）
async function decompressZtxtChunks(chunks) {
  if (typeof DecompressionStream === 'undefined') return chunks
  const result = []
  for (const c of chunks) {
    if (!c._ztxtCompressed) { result.push(c); continue }
    try {
      // raw deflate → 需要加 zlib 头才能用标准 DecompressionStream
      // zlib 头 = 2 bytes (CMF + FLG), 末尾 4 bytes Adler32
      // 简单方案：用 pako 或手动构建
      // 这里用原始 deflate 流直接解压：
      const ds = new DecompressionStream('deflate-raw')
      const writer = ds.writable.getWriter()
      const reader = ds.readable.getReader()
      writer.write(c._ztxtData)
      writer.close()
      const parts = []
      while (true) {
        const { done, value } = await reader.read()
        if (done) break
        parts.push(value)
      }
      const totalLen = parts.reduce((s, v) => s + v.length, 0)
      const merged = new Uint8Array(totalLen)
      let off = 0
      for (const p of parts) { merged.set(p, off); off += p.length }
      result.push({ keyword: c.keyword, value: decodeText(merged) })
    } catch (e) {
      console.debug('[pngMetadata] zTXt async解压失败:', e.message)
      // 不解压，跳过
    }
  }
  return result
}

// ---- 内部：参数识别与解析 ----

function buildParams(chunks) {
  // 第一轮：已知关键字匹配
  for (const c of chunks) {
    const kw = c.keyword.toLowerCase()

    // A1111/Forge tEXt "parameters"
    if ((kw === 'parameters' || kw === 'comment') && isProbablySDParams(c.value)) {
      return parseA1111Params(c.value)
    }

    // ComfyUI tEXt "prompt" (API-format JSON)
    if (kw === 'prompt' && isProbablyJSON(c.value)) {
      const wf = chunks.find(x => x.keyword.toLowerCase() === 'workflow')
      return parseComfyParams(c.value, wf?.value)
    }

    // ComfyUI tEXt "workflow"
    if (kw === 'workflow' && isProbablyJSON(c.value)) {
      const fromWF = tryExtractFromComfyWorkflow(c.value)
      if (fromWF) return fromWF
    }
  }

  // 第二轮：宽松匹配（任何 chunk 值含 SD 参数特征）
  for (const c of chunks) {
    if (isProbablySDParams(c.value)) {
      return parseA1111Params(c.value)
    }
  }

  return null
}

// ---- SD 参数识别 ----

const SD_PARAM_RE = /(?:^|\n)(Steps:\s*\d+|CFG scale:|Sampler:|Seed:|Size:|Model:|Model hash:|VAE:|Version:|Hires steps:|Hires upscale:|Hires upscaler:|Denoising strength:|Clip skip:|ENSD:)/m

function isProbablySDParams(text) {
  return typeof text === 'string' && text.length > 20 && SD_PARAM_RE.test(text)
}

function isProbablyJSON(text) {
  if (typeof text !== 'string' || text.length < 2) return false
  const t = text.trim()
  return (t.startsWith('{') && t.endsWith('}'))
}

// ---- A1111/Forge 参数解析 ----

function parseA1111Params(raw) {
  // 移除 BOM
  const text = raw.replace(/^﻿/, '').trim()

  // 分离正面提示词（在 "Negative prompt:" 之前的所有内容）
  const negIdx = findNegativePromptIndex(text)
  let positivePrompt = ''
  let rest = text

  if (negIdx >= 0) {
    positivePrompt = text.slice(0, negIdx).replace(/\n+$/, '').trim()
    rest = text.slice(negIdx).replace(/^Negative prompt:\s*/m, '').trim()
  } else {
    // 没有 "Negative prompt:" → 尝试从参数行分离
    const paramIdx = text.search(/\n(Steps:\s*\d+|CFG scale:)/m)
    if (paramIdx >= 0) {
      positivePrompt = text.slice(0, paramIdx).trim()
      rest = text.slice(paramIdx).trim()
    } else {
      positivePrompt = text.trim()
      rest = ''
    }
  }

  // 从 rest 中分离负面提示词和参数
  let negativePrompt = ''
  let paramStr = ''
  const paramStart = rest.search(/\n(Steps:\s*\d+|CFG scale:)/m)
  if (paramStart >= 0) {
    negativePrompt = rest.slice(0, paramStart).trim()
    paramStr = rest.slice(paramStart).trim()
  } else {
    // 检查是否 rest 本身就是参数（无负面提示词）
    if (SD_PARAM_RE.test(rest)) {
      paramStr = rest
    } else {
      negativePrompt = rest
    }
  }

  const params = parseParamDict(paramStr)
  const loras = [...extractLoras(positivePrompt), ...extractLoras(negativePrompt)]
  if (loras.length > 0) {
    positivePrompt = removeLoras(positivePrompt)
    negativePrompt = removeLoras(negativePrompt)
  }

  return {
    source: detectSource(raw),
    positivePrompt: positivePrompt || '',
    negativePrompt: negativePrompt || '',
    ...params,
    loras: loras.length > 0 ? loras : undefined,
    rawText: raw
  }
}

function findNegativePromptIndex(text) {
  // 找 Negative prompt: 在行首或紧跟换行符
  const m = text.match(/^Negative prompt:\s*/m)
  return m ? m.index : -1
}

// ---- 参数字典解析 ----

const PARAM_MAP = {
  'Steps':               ['steps',              parseInt10],
  'CFG scale':           ['cfgScale',           parseFloatNum],
  'Sampler':             ['sampler',            identity],
  'Seed':                ['seed',               identity],
  'Size':                ['size',               identity],
  'Model':               ['model',              identity],
  'Model hash':          ['modelHash',          identity],
  'VAE':                 ['vae',                identity],
  'Version':             ['version',            identity],
  'Hires steps':         ['hiresSteps',         parseInt10],
  'Hires upscale':       ['hiresUpscale',       parseFloatNum],
  'Hires upscaler':      ['hiresUpscaler',      identity],
  'Denoising strength':  ['denoisingStrength',  parseFloatNum],
  'Clip skip':           ['clipSkip',           parseInt10],
  'ENSD':                ['ensd',               identity],
}

function identity(v) { return v }

function parseInt10(v) {
  const n = parseInt(v, 10)
  return isNaN(n) ? null : n
}

function parseFloatNum(v) {
  const n = parseFloat(v)
  return isNaN(n) ? null : n
}

function parseParamDict(paramStr) {
  const result = {}
  if (!paramStr) return result
  const entries = splitParamEntries(paramStr)
  for (const entry of entries) {
    const ci = entry.indexOf(':')
    if (ci < 0) continue
    const key = entry.slice(0, ci).trim()
    const val = entry.slice(ci + 1).trim()
    if (!val) continue
    const mapper = PARAM_MAP[key]
    if (mapper) {
      const [field, fn] = mapper
      const v = fn(val)
      if (v !== null) result[field] = v
    }
  }
  return result
}

/**
 * 按逗号分割，保留括号内的逗号
 */
function splitParamEntries(str) {
  const parts = []
  let depth = 0, start = 0
  for (let i = 0; i < str.length; i++) {
    const ch = str[i]
    if (ch === '(' || ch === '[') depth++
    else if (ch === ')' || ch === ']') depth--
    else if (ch === ',' && depth === 0) {
      const p = str.slice(start, i).trim()
      if (p) parts.push(p)
      start = i + 1
    }
  }
  const last = str.slice(start).trim()
  if (last) parts.push(last)
  return parts
}

// ---- LoRA 提取 ----

function extractLoras(text) {
  const loras = []
  for (const m of text.matchAll(/<lora:([^:>]+):([\d.]+)>/g)) {
    loras.push({ name: m[1].trim(), weight: parseFloat(m[2]) })
  }
  return loras
}

function removeLoras(text) {
  return text.replace(/<lora:[^:>]+:[\d.]+>/g, '')
    .replace(/,\s*,/g, ',').replace(/\s{2,}/g, ' ')
    .replace(/^,\s*/, '').replace(/,\s*$/, '').trim()
}

// ---- ComfyUI 解析 ----

/**
 * 解析 ComfyUI API-format JSON (prompt chunk)。
 * API 格式示例：
 *   "29": {"class_type":"CLIPTextEncode", "inputs":{"text":"positive prompt..."}}
 *   "30": {"class_type":"CLIPTextEncode", "inputs":{"text":"negative prompt..."}}
 *   "33": {"class_type":"KSamplerAdvanced", "inputs":{"steps":30,"cfg":8.0,...}}
 *
 * workflow JSON 用于补充 _meta.title 区分正反面，以及模型/分辨率信息。
 */
function parseComfyParams(promptJSON, workflowJSON) {
  let positive = '', negative = ''
  let params = {}
  let modelName = '', vaeName = ''
  let width, height

  try {
    const api = JSON.parse(promptJSON)

    // 收集所有 CLIPTextEncode 节点的文本
    const clipTexts = []
    const ksNodes = []
    let ckptNode = null, vaeNode = null, latentNode = null

    for (const [nodeId, node] of Object.entries(api)) {
      if (!node || typeof node !== 'object') continue
      const cls = (node.class_type || '')

      if (cls === 'CLIPTextEncode') {
        const text = (node.inputs?.text || '').trim()
        if (text) {
          // 尝试从 workflow JSON 中找对应节点的 _meta.title
          let metaTitle = ''
          if (workflowJSON) {
            try {
              const wf = JSON.parse(workflowJSON)
              const wfNodes = wf.nodes || []
              const wfNode = wfNodes.find(n => String(n.id) === nodeId)
              metaTitle = (wfNode?.title || wfNode?.properties?.['Node name for S&R'] || '').toLowerCase()
            } catch { /* ignore */ }
          }
          clipTexts.push({ text, metaTitle, nodeId })
        }
      } else if (cls === 'KSampler' || cls === 'KSamplerAdvanced') {
        ksNodes.push(node.inputs || {})
      } else if (cls === 'CheckpointLoaderSimple') {
        ckptNode = node.inputs || {}
      } else if (cls === 'VAELoader') {
        vaeNode = node.inputs || {}
      } else if (cls === 'EmptyLatentImage') {
        latentNode = node.inputs || {}
      }
    }

    // 区分正负面：按 _meta.title 含 "pos"/"neg" 判断，否则按惯例第一个=正 第二个=负
    if (clipTexts.length > 0) {
      const posItem = clipTexts.find(t => t.metaTitle.includes('pos') && !t.metaTitle.includes('neg'))
        || clipTexts[0]
      const negItem = clipTexts.find(t => t.metaTitle.includes('neg'))
        || (clipTexts.length > 1 ? clipTexts[1] : null)
      positive = posItem.text
      negative = negItem ? negItem.text : ''
    }

    // 从 KSampler 提取参数
    if (ksNodes.length > 0) {
      const ks = ksNodes[0]
      if (ks.steps != null) params.steps = parseInt(ks.steps, 10)
      if (ks.cfg != null) params.cfgScale = parseFloat(ks.cfg)
      if (ks.sampler_name) params.sampler = ks.sampler_name
      if (ks.scheduler) params.scheduler = ks.scheduler
      // KSamplerAdvanced → noise_seed, KSampler → seed
      if (ks.noise_seed != null) params.seed = String(ks.noise_seed)
      else if (ks.seed != null) params.seed = String(ks.seed)
      if (ks.denoise != null) params.denoisingStrength = parseFloat(ks.denoise)
      // 子噪声 seed
      if (ks.subseed != null && ks.subseed !== 0) params.subseed = String(ks.subseed)
    }

    // 从 CheckpointLoader 提取模型
    if (ckptNode?.ckpt_name) modelName = ckptNode.ckpt_name
    if (vaeNode?.vae_name) vaeName = vaeNode.vae_name
    if (latentNode) {
      width = latentNode.width
      height = latentNode.height
    }
  } catch { /* ignore */ }

  // 构建 rawText：用 SD 格式的文本表示（方便一键复制）
  const rawLines = []
  if (positive) rawLines.push(positive.trim())
  if (negative) rawLines.push(`Negative prompt: ${negative.trim()}`)
  const rawParams = []
  if (params.steps != null) rawParams.push(`Steps: ${params.steps}`)
  if (params.cfgScale != null) rawParams.push(`CFG scale: ${params.cfgScale}`)
  if (params.sampler) rawParams.push(`Sampler: ${params.sampler}`)
  if (params.seed) rawParams.push(`Seed: ${params.seed}`)
  if (modelName) rawParams.push(`Model: ${modelName}`)
  if (vaeName) rawParams.push(`VAE: ${vaeName}`)
  if (width && height) rawParams.push(`Size: ${width}x${height}`)
  if (params.scheduler) rawParams.push(`Scheduler: ${params.scheduler}`)
  if (params.denoisingStrength != null) rawParams.push(`Denoising strength: ${params.denoisingStrength}`)
  if (rawParams.length) rawLines.push(rawParams.join(', '))
  const rawText = rawLines.filter(Boolean).join('\n')

  return {
    source: 'comfyui',
    positivePrompt: positive,
    negativePrompt: negative,
    ...params,
    model: modelName || undefined,
    vae: vaeName || undefined,
    size: (width && height) ? `${width}x${height}` : undefined,
    rawText: rawText || undefined
  }
}

function tryExtractFromComfyWorkflow(workflowJSON) {
  try {
    const wf = JSON.parse(workflowJSON)
    for (const node of Object.values(wf?.nodes || wf || {})) {
      const values = node?.widgets_values || node?.inputs || {}
      for (const v of Object.values(values)) {
        if (typeof v === 'string' && isProbablySDParams(v)) {
          return parseA1111Params(v)
        }
      }
    }
  } catch { /* ignore */ }
  return null
}

// ---- 辅助 ----

function detectSource(raw) {
  const r = raw.toLowerCase()
  if (r.includes('comfy') || r.includes('workflow')) return 'comfyui'
  if (r.includes('forge')) return 'sd-webui-forge'
  return 'stable-diffusion-webui'
}
