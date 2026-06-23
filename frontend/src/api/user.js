
//导入request.js文件
import request from '@/utils/requests'
import { hashPassword } from '@/utils/crypto'

//提供调用注册接口的方法
export const userRegisterService = async (registerData) => {
  //借助于urlsearchparams对象，将params对象中的参数转换为url编码的字符串
  const params = new URLSearchParams()
  for (let key in registerData) {
    if (key === 'password') {
      params.append(key, await hashPassword(registerData[key]));
    } else {
      params.append(key, registerData[key]);
    }
  }
  return request.post('/user/register', params);
}

//提供调用根据用户手机号或邮箱和密码登录接口的方法（支持手机号或邮箱）
export const userLoginService = async (loginData) => {
  const params = new URLSearchParams()
  params.append('account', loginData.account);
  params.append('password', await hashPassword(loginData.password));
  if (loginData.captchaUuid) params.append('captchaUuid', loginData.captchaUuid);
  if (loginData.captchaCode) params.append('captchaCode', loginData.captchaCode);
  return request.post('/user/login', params);
}

//获取图形验证码
export const getCaptchaService = () => {
  return request.get('/user/captcha');
}

//用户退出登录的方法
export const userLogoutService = () => {
  return request.post('/user/logout');
}

//提供调用根据验证码登录接口的方法
export const userLoginByCodeService = (loginData) => {
   const params = new URLSearchParams()
  for (let key in loginData) {
    params.append(key, loginData[key]);
  }
  return request.post('/user/loginByCode', params)
}

//提供调用发送短信/邮箱验证码接口的方法（target为手机号或邮箱）
export const sendSMSCodeService = (target, type = 'login') => {
  return request.post('/user/sendSMSCode',
    new URLSearchParams({ target, type }),
    {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    });
}

//根据id获取用户信息
export const getUserInfoByIdService = (id) => {
  return request.get(`/user/${id}`);
}

//获取用户详细信息的方法
export const userInfoService = () => {
  return request.get('/user/userInfo'
  )
}

//获取更新修改用户详细信息的方法
export const updateUserInfoService = (userInfoData) => {
  return request.put('/user/update', userInfoData);
}

//获取更新修改用户名的方法
export const updateUserNameService = (username) => {
  const params = new URLSearchParams();
  params.append('username', username);
  return request.patch('/user/updateUsername', params);
}

//提供用户更新头像的方法
export const useUpdateAvatarService = (avatarUrl) => {
  const formData = new FormData();
  formData.append('avatarUrl', avatarUrl);
  return request.patch('/user/updateAvatar', formData);
}

//提供用户更新密码的方法，
export const useUpdatePasswordService = async (params) => {
  return request.patch('/user/updatePwd',
    { new_pwd: await hashPassword(params.newPassword), re_pwd: await hashPassword(params.confirmNewPassword), code: params.code },
     {
    headers: {
      'Content-Type': 'application/json'  // 明确指定 JSON 格式
    }
  });
}

//发送异步请求获取文章列表
export function getArticleList() {
  //同步等待服务器响应的结果，并返回。async函数会等待await后面的Promise对象执行完，并返回结果
  return request.get('/article/getAll');
}

// 检查用户名是否可用
export const checkUsernameService = (username, excludeUserId) => {
  const params = { username }
  if (excludeUserId != null) params.excludeUserId = excludeUserId
  return request.get('/user/checkUsername', { params })
}

// 更换手机号/邮箱
export const changeAccountService = (data) => {
  return request.post('/user/changeAccount', data, {
    headers: { 'Content-Type': 'application/json' }
  });
}

// 忘记密码（无需登录态）
export const useResetPwdByCodeService = async (data) => {
  const hashed = { ...data }
  if (data.newPwd) hashed.newPwd = await hashPassword(data.newPwd)
  if (data.rePwd) hashed.rePwd = await hashPassword(data.rePwd)
  return request.post('/user/resetPwdByCode', hashed, {
    headers: { 'Content-Type': 'application/json' }
  });
}

// 注销账号
export const deleteAccountService = () => {
  return request.post('/user/deleteAccount');
}

// 获取系统配置信息
export const getConfigInfoService = () => {
  return request.get('/user/configInfo');
}

// 获取当前用户资料完善度
export const getProfileCompletionService = () => {
  return request.get('/user/profileCompletion');
}

// 请求完善资料奖励（在后端验证完成度并发放）
export const claimProfileCompletionRewardService = () => {
  return request.post('/user/claimProfileReward');
}

// 消耗电力（下载视频/图片等）
export const spendPointsService = (amount, businessType, businessId, description, mediaInfo) => {
  const params = new URLSearchParams()
  params.append('amount', amount)
  if (businessType) params.append('businessType', businessType)
  if (businessId) params.append('businessId', businessId)
  if (description) params.append('description', description)
  if (mediaInfo) {
    if (mediaInfo.mediaId) params.append('mediaId', mediaInfo.mediaId)
    if (mediaInfo.mediaSource) params.append('mediaSource', mediaInfo.mediaSource)
    if (mediaInfo.mediaType) params.append('mediaType', mediaInfo.mediaType)
    if (mediaInfo.ownerId) params.append('ownerId', mediaInfo.ownerId)
    if (mediaInfo.mediaTitle) params.append('mediaTitle', mediaInfo.mediaTitle)
  }
  return request.post('/user/points/spend', params)
}

// 记录下载事件（免费/VIP下载，不扣电力仅追踪）
export const recordDownloadService = (downloadType, mediaId, mediaSource, mediaType, description) => {
  const params = new URLSearchParams()
  params.append('downloadType', downloadType)
  params.append('mediaId', mediaId)
  params.append('mediaSource', mediaSource)
  params.append('mediaType', mediaType)
  params.append('description', description)
  return request.post('/user/points/record-download', params)
}

// 记录经验/电力动作（视频观看、分享等通用动作）
export const recordExpAction = (actionType, description) => {
  const params = new URLSearchParams()
  params.append('actionType', actionType)
  if (description) params.append('description', description)
  return request.post('/exp/action', params)
}

// 获取今日各业务类型执行次数（进度）
export const getTodayActionCounts = () => request.get('/user/points/today-counts')

// 获取今日每日行为统计（经验+积分详情）
export const getTodayDailyStats = () => request.get('/exp/today-daily-stats')

//定义一个方法，用来发送异步请求，获取条件搜索的文章列表
export function searchArticleList(params) {
  return request.get('/article/search', {
    params: {
      categoryId: (Number)(params.categoryId),
      state: params.state
    }
  });
}
