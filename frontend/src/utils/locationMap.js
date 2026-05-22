/**
 * 将拼音/罗马字地名转换为中文汉字
 * 用于高德 IP 定位 API 返回的海外城市罗马字名称
 * 不影响欧美等本身使用拉丁字母的地区
 */

const CITY_MAP = {
  // ── 日本城市（都道府县厅所在地 + 主要城市） ──
  tokyo: '东京',
  osaka: '大阪',
  kyoto: '京都',
  nagoya: '名古屋',
  sapporo: '札幌',
  fukuoka: '福冈',
  yokohama: '横滨',
  nagano: '长野',
  naha: '那霸',
  okinawa: '冲绳',
  hiroshima: '广岛',
  sendai: '仙台',
  kobe: '神户',
  kawasaki: '川崎',
  saitama: '埼玉',
  chiba: '千叶',
  kitakyushu: '北九州',
  hamamatsu: '滨松',
  niigata: '新潟',
  kumamoto: '熊本',
  okayama: '冈山',
  gifu: '岐阜',
  kanazawa: '金泽',
  oita: '大分',
  nagasaki: '长崎',
  takamatsu: '高松',
  matsuyama: '松山',
  kagoshima: '鹿儿岛',
  nara: '奈良',
  toyama: '富山',
  maebashi: '前桥',
  utsunomiya: '宇都宫',
  kofu: '甲府',
  fukui: '福井',
  tsu: '津',
  wakayama: '和歌山',
  tottori: '鸟取',
  matsudo: '松户',
  sakai: '堺',
  shizuoka: '静冈',
  himeji: '姬路',
  akita: '秋田',
  morioka: '盛冈',
  aomori: '青森',
  fukushima: '福岛',
  kōchi: '高知',
  tokuyama: '德山',
  yamagata: '山形',
  asahikawa: '旭川',
  hakodate: '函馆',

  // ── 日本县名 ──
  hokkaido: '北海道',
  aomori_ken: '青森县',
  iwate_ken: '岩手县',
  miyagi_ken: '宫城县',
  akita_ken: '秋田县',
  yamagata_ken: '山形县',
  fukushima_ken: '福岛县',
  ibaraki_ken: '茨城县',
  tochigi_ken: '栃木县',
  gunma_ken: '群马县',
  saitama_ken: '埼玉县',
  chiba_ken: '千叶县',
  kanagawa_ken: '神奈川县',
  niigata_ken: '新潟县',
  toyama_ken: '富山县',
  ishikawa_ken: '石川县',
  fukui_ken: '福井县',
  yamanashi_ken: '山梨县',
  nagano_ken: '长野县',
  gifu_ken: '岐阜县',
  shizuoka_ken: '静冈县',
  aichi_ken: '爱知县',
  mie_ken: '三重县',
  shiga_ken: '滋贺县',
  kyoto_fu: '京都府',
  osaka_fu: '大阪府',
  hyogo_ken: '兵库县',
  nara_ken: '奈良县',
  wakayama_ken: '和歌山县',
  tottori_ken: '鸟取县',
  shimane_ken: '岛根县',
  okayama_ken: '冈山县',
  hiroshima_ken: '广岛县',
  yamaguchi_ken: '山口县',
  tokushima_ken: '德岛县',
  kagawa_ken: '香川县',
  ehime_ken: '爱媛县',
  kochi_ken: '高知县',
  fukuoka_ken: '福冈县',
  saga_ken: '佐贺县',
  nagasaki_ken: '长崎县',
  kumamoto_ken: '熊本县',
  oita_ken: '大分县',
  miyazaki_ken: '宫崎县',
  kagoshima_ken: '鹿儿岛县',

  // ── 韩国城市 ──
  seoul: '首尔',
  busan: '釜山',
  incheon: '仁川',
  daegu: '大邱',
  daejeon: '大田',
  gwangju: '光州',
  suwon: '水原',
  ulsan: '蔚山',
  jeju: '济州',
  seongnam: '城南',
  changwon: '昌原',
  goyang: '高阳',
  yongin: '龙仁',
  cheongju: '清州',
  bucheon: '富川',
  ansan: '安山',
  cheonan: '天安',
  anyang: '安养',
  namyangju: '南扬州',
  jeonju: '全州',

  // ── 韩国道/市 ──
  gangwon: '江原道',
  gyeonggi: '京畿道',
  chungcheong: '忠清道',
  gyeongsang: '庆尚道',
  jeolla: '全罗道',
  chungcheongbuk_do: '忠清北道',
  chungcheongnam_do: '忠清南道',
  gyeongsangbuk_do: '庆尚北道',
  gyeongsangnam_do: '庆尚南道',
  jeollabuk_do: '全罗北道',
  jeollanam_do: '全罗南道',

  // ── 东南亚城市 ──
  singapore: '新加坡',
  bangkok: '曼谷',
  kualaLumpur: '吉隆坡',
  hanoi: '河内',
  hoChiMinh: '胡志明',
  manila: '马尼拉',
  jakarta: '雅加达',
  phnomPenh: '金边',
  yangon: '仰光',
  vientiane: '万象',
  bandung: '万隆',
  bali: '巴厘岛',
  denpasar: '登巴萨',
  cebu: '宿务',
  daNang: '岘港',
  nhaTrang: '芽庄',
  penang: '槟城',

  // ── 南亚 / 中亚 / 西亚 ──
  dubai: '迪拜',
  abuDhabi: '阿布扎比',
  doha: '多哈',
  riyadh: '利雅得',
  jeddah: '吉达',
  mecca: '麦加',
  istanbul: '伊斯坦布尔',
  ankara: '安卡拉',
  tehran: '德黑兰',
  mumbai: '孟买',
  newDelhi: '新德里',
  kolkata: '加尔各答',
  bangalore: '班加罗尔',
  kathmandu: '加德满都',
  islamabad: '伊斯兰堡',
  kabul: '喀布尔',

  // ── 俄罗斯 / 蒙古 ──
  moscow: '莫斯科',
  vladivostok: '符拉迪沃斯托克',
  ulanude: '乌兰乌德',
  ulaanbaatar: '乌兰巴托',

  // ── 常见城市的中文名（补充） ──
  // 有些高德API返回的是英文，也映射一下
  beijing: '北京',
  shanghai: '上海',
  guangzhou: '广州',
  shenzhen: '深圳',
  hongKong: '香港',
  macau: '澳门',
  taipei: '台北',
  taichung: '台中',
  kaohsiung: '高雄',
  tainan: '台南',
}

const COUNTRY_MAP = {
  japan: '日本',
  korea: '韩国',
  'south korea': '韩国',
  singapore: '新加坡',
  malaysia: '马来西亚',
  thailand: '泰国',
  vietnam: '越南',
  philippines: '菲律宾',
  indonesia: '印度尼西亚',
  myanmar: '缅甸',
  cambodia: '柬埔寨',
  laos: '老挝',
  brunei: '文莱',
  nepal: '尼泊尔',
  bhutan: '不丹',
  bangladesh: '孟加拉国',
  sriLanka: '斯里兰卡',
  india: '印度',
  pakistan: '巴基斯坦',
  afghanistan: '阿富汗',
  iran: '伊朗',
  iraq: '伊拉克',
  saudiArabia: '沙特阿拉伯',
  uae: '阿联酋',
  qatar: '卡塔尔',
  kuwait: '科威特',
  turkey: '土耳其',
  russia: '俄罗斯',
  mongolia: '蒙古',
  'united states': '美国',
  usa: '美国',
  'united kingdom': '英国',
  uk: '英国',
  france: '法国',
  germany: '德国',
  italy: '意大利',
  spain: '西班牙',
  netherlands: '荷兰',
  australia: '澳大利亚',
  canada: '加拿大',
  brazil: '巴西',
  'new zealand': '新西兰',
  taiwan: '台湾',
}

/**
 * 将可能为罗马字/拼音的地名转换为中文
 * @param {string} location - 原始地名文本
 * @returns {string} - 尽可能包含中文字符的地名
 */
export function toChineseLocation(location) {
  if (!location) return location

  // 1. 如果已经是纯中文，直接返回
  if (/^[一-鿿·]+$/.test(location)) return location

  // 2. 尝试逐个单词映射
  const parts = location.split(/[·\s,，\-_]+/).filter(Boolean)
  const mapped = parts.map(p => {
    const lower = p.toLowerCase().trim()
    // 先查完整 city/country map
    return CITY_MAP[lower] || COUNTRY_MAP[lower] || p
  })

  // 3. 如果映射后和原来一样（没有变化），返回原始值
  const result = mapped.join('·')
  return result === location ? location : result
}

export default toChineseLocation
