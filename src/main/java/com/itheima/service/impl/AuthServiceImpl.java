package com.itheima.service.impl;

import com.itheima.common.UserConstant;
import com.itheima.dto.*;
import com.itheima.exception.BusinessException;
import com.itheima.mapper.UserMapper;
import com.itheima.mapper.UserProfileRewardMapper;
import com.itheima.mapper.UserSettingMapper;
import com.itheima.pojo.LoginRecord;
import com.itheima.pojo.User;
import com.itheima.pojo.UserProfileReward;
import com.itheima.pojo.UserSetting;
import com.itheima.service.AuthService;
import com.itheima.service.AvatarFrameService;
import com.itheima.service.ExpService;
import com.itheima.service.LoginRecordService;
import com.itheima.service.UserService;
import com.itheima.utils.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserService userService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final JwtTokenService jwtTokenService;
    private final LoginSecurityService loginSecurityService;
    private final LoginRecordService loginRecordService;
    private final AsyncTaskService asyncTaskService;
    private final AvatarFrameService avatarFrameService;
    private final ExpService expService;
    private final UserMapper userMapper;
    private final UserSettingMapper userSettingMapper;
    private final UserProfileRewardMapper userProfileRewardMapper;
    private final IpLocationUtil ipLocationUtil;
    private final AdvancedIpLocationUtil advancedIpLocationUtil;
    private final CaptchaService captchaService;
    private final SmsService smsService;
    private final EmailService emailService;

    // ==================== 注册 ====================

    @Override
    @Transactional
    public RegisterResult register(RegisterRequest request) {
        String account = normalizeAccount(request.getAccount());
        String password = request.getPassword();
        String code = request.getCode();
        String registerSource = request.getRegisterSource() != null ? request.getRegisterSource() : "web";
        boolean isEmailReg = isEmail(account);

        // 1. 验证验证码
        verifyCode(account, "register", code);

        // 2. 查询用户是否已存在
        if (isEmailReg) {
            if (userService.findByEmail(account) != null) {
                throw new BusinessException("该邮箱已被注册");
            }
        } else {
            if (userService.findByPhone(account) != null) {
                throw new BusinessException("该手机号已被注册");
            }
        }

        // 3. 获取客户端IP及位置
        String clientIp = RequestUtils.getClientIp();
        Map<String, String> locationInfo = advancedIpLocationUtil.getDetailedLocation(clientIp);
        String registerLocation = locationInfo.getOrDefault("city", ipLocationUtil.getLocation(clientIp));
        if (registerLocation == null || registerLocation.isEmpty()) {
            registerLocation = "未知";
        }

        // 4. 生成用户名
        String maskedAccount = isEmailReg
                ? account.substring(0, Math.min(3, account.indexOf("@"))) + "***" + account.substring(account.indexOf("@"))
                : account.substring(0, 3) + "****" + account.substring(7, 11);
        String username = "用户" + maskedAccount;

        // 5. 注册：根据账号类型分别赋值手机号或邮箱
        String phone = isEmailReg ? null : account;
        User newUser = userService.saveUser(username, phone, password, clientIp, registerLocation, registerSource);
        if (isEmailReg) {
            userService.updateUserEmail(newUser.getId(), account);
        }

        log.info("用户注册成功: userId={}, account={}, registerIp={}", newUser.getId(), maskedAccount, clientIp);

        // 6. 异步非关键操作
        Map<String, Object> registerData = new HashMap<>();
        registerData.put("phone", maskedAccount);
        registerData.put("username", username);
        registerData.put("registerSource", registerSource);
        registerData.put("registerIp", clientIp);
        registerData.put("registerLocation", registerLocation);
        asyncTaskService.recordRegisterEvent(newUser.getId(), registerData);
        avatarFrameService.initDefaultFrameForNewUser(newUser.getId());

        return RegisterResult.builder()
                .id(newUser.getId())
                .username(newUser.getUsername())
                .phone(newUser.getPhone())
                .userType(newUser.getUserType())
                .registerIp(clientIp)
                .registerLocation(registerLocation)
                .registerTime(newUser.getCreateTime())
                .build();
    }

    // ==================== 密码登录 ====================

    @Override
    @Transactional
    public LoginResult login(LoginRequest request, String clientIp, String userAgent) {
        String account = normalizeAccount(request.getAccount());
        String identifier = account;
        String password = request.getPassword();
        String captchaUuid = request.getCaptchaUuid();
        String captchaCode = request.getCaptchaCode();

        String browser = RequestUtils.getBrowser(userAgent);
        String os = RequestUtils.getOS(userAgent);

        // 1. 如需图形验证码，先校验
        if (loginSecurityService.isCaptchaRequired(identifier)) {
            if (captchaUuid == null || captchaCode == null
                    || !captchaService.verify(captchaUuid, captchaCode)) {
                throw new BusinessException("图形验证码错误，请重新输入");
            }
        }

        // 2. 检查登录尝试限制
        LoginSecurityService.LoginCheckResult checkResult =
                loginSecurityService.checkLoginAttempt(identifier, clientIp);
        if (!checkResult.isAllowed()) {
            asyncTaskService.saveLoginRecord(buildLoginRecord(null, null, identifier, "password",
                    clientIp, null, userAgent, browser, os, "fail", checkResult.getMessage()));
            throw new BusinessException(checkResult.getMessage());
        }

        // 3. 查找用户
        User loginUser = isEmail(account) ? userService.findByEmail(account) : userService.findByPhone(account);
        if (loginUser == null) {
            loginSecurityService.recordLoginFailure(identifier, clientIp);
            loginSecurityService.requireCaptcha(identifier);
            asyncTaskService.saveLoginRecord(buildLoginRecord(null, null, identifier, "password",
                    clientIp, null, userAgent, browser, os, "fail", "用户不存在"));
            int nowFailed = loginSecurityService.getFailedAttempts(identifier);
            throw new BusinessException("用户不存在" + getRemainingHint(identifier, nowFailed));
        }

        // 4. 检查用户状态
        if (UserConstant.STATUS_DELETED.equals(loginUser.getStatus())) {
            asyncTaskService.saveLoginRecord(buildLoginRecord(loginUser.getId(), loginUser.getUsername(),
                    identifier, "password", clientIp, null, userAgent, browser, os, "fail", "账号已被注销"));
            throw new BusinessException("账号已被注销，如需恢复可联系管理员");
        }
        if (UserConstant.STATUS_BANNED.equals(loginUser.getStatus())) {
            String banMsg = buildBanMessage(loginUser.getId());
            asyncTaskService.saveLoginRecord(buildLoginRecord(loginUser.getId(), loginUser.getUsername(),
                    identifier, "password", clientIp, null, userAgent, browser, os, "fail", banMsg));
            throw new BusinessException(banMsg);
        }
        // 禁言用户可以登录，仅限制发言

        // 5. 密码验证
        if (!verifyPassword(password, loginUser)) {
            loginSecurityService.recordLoginFailure(identifier, clientIp);
            loginSecurityService.requireCaptcha(identifier);
            asyncTaskService.saveLoginRecord(buildLoginRecord(loginUser.getId(), loginUser.getUsername(),
                    identifier, "password", clientIp, null, userAgent, browser, os, "fail", "密码错误"));
            int nowFailed = loginSecurityService.getFailedAttempts(identifier);
            throw new BusinessException("密码错误" + getRemainingHint(identifier, nowFailed));
        }

        // 6. 登录成功
        loginSecurityService.recordLoginSuccess(identifier, clientIp);
        loginSecurityService.clearCaptchaRequired(identifier);

        String location = getFormattedLocation(clientIp);
        loginUser.setIsOnline(UserConstant.ONLINE);
        updateLoginInfo(loginUser, clientIp, location);

        // 7. 生成双Token
        String accessToken = generateAccessToken(loginUser);
        String refreshToken = jwtTokenService.generateRefreshToken(buildTokenClaims(loginUser));

        // 8. 异步记录
        LoginRecord successRecord = buildLoginRecord(loginUser.getId(), loginUser.getUsername(),
                identifier, "password", clientIp, location, userAgent, browser, os, "success", null);
        asyncTaskService.saveLoginRecord(successRecord);

        // 9. 记录登录事件到统计表
        Map<String, Object> loginData = new HashMap<>();
        loginData.put("loginIp", clientIp);
        loginData.put("loginLocation", location);
        loginData.put("loginType", "password");
        loginData.put("userAgent", userAgent);
        loginData.put("browser", browser);
        loginData.put("os", os);
        asyncTaskService.recordLoginEvent(loginUser.getId(), loginData);

        log.info("用户登录成功: userId={}, account={}, loginIp={}", loginUser.getId(), maskAccount(identifier), clientIp);

        return buildLoginResult(loginUser, accessToken, refreshToken, clientIp, location);
    }

    // ==================== 验证码登录 ====================

    @Override
    @Transactional
    public LoginResult loginByCode(CodeLoginRequest request, String clientIp, String userAgent) {
        String account = normalizeAccount(request.getAccount());
        String identifier = account;
        String code = request.getCode();
        String captchaUuid = request.getCaptchaUuid();
        String captchaCode = request.getCaptchaCode();

        String browser = RequestUtils.getBrowser(userAgent);
        String os = RequestUtils.getOS(userAgent);

        // 1. 如需图形验证码，先校验
        if (loginSecurityService.isCaptchaRequired(identifier)) {
            if (captchaUuid == null || captchaCode == null
                    || !captchaService.verify(captchaUuid, captchaCode)) {
                throw new BusinessException("图形验证码错误，请重新输入");
            }
        }

        // 2. 检查登录尝试限制
        LoginSecurityService.LoginCheckResult checkResult =
                loginSecurityService.checkLoginAttempt(identifier, clientIp);
        if (!checkResult.isAllowed()) {
            asyncTaskService.saveLoginRecord(buildLoginRecord(null, null, identifier, "code",
                    clientIp, null, userAgent, browser, os, "fail", checkResult.getMessage()));
            throw new BusinessException(checkResult.getMessage());
        }

        // 3. 验证验证码
        try {
            verifyCode(identifier, "login", code);
        } catch (BusinessException e) {
            loginSecurityService.recordLoginFailure(identifier, clientIp);
            loginSecurityService.requireCaptcha(identifier);
            int nowFailed = loginSecurityService.getFailedAttempts(identifier);
            String suffix = code == null ? "验证码已过期" : e.getMessage();
            throw new BusinessException(suffix + getRemainingHint(identifier, nowFailed));
        }

        // 4. 查找用户
        User loginUser = isEmail(account) ? userService.findByEmail(account) : userService.findByPhone(account);
        if (loginUser == null) {
            loginSecurityService.recordLoginFailure(identifier, clientIp);
            loginSecurityService.requireCaptcha(identifier);
            asyncTaskService.saveLoginRecord(buildLoginRecord(null, null, identifier, "code",
                    clientIp, null, userAgent, browser, os, "fail", "用户不存在"));
            int nowFailed = loginSecurityService.getFailedAttempts(identifier);
            throw new BusinessException("用户不存在" + getRemainingHint(identifier, nowFailed));
        }

        // 5. 检查用户状态
        if (UserConstant.STATUS_DELETED.equals(loginUser.getStatus())) {
            asyncTaskService.saveLoginRecord(buildLoginRecord(loginUser.getId(), loginUser.getUsername(),
                    identifier, "code", clientIp, null, userAgent, browser, os, "fail", "账号已被注销"));
            throw new BusinessException("账号已被注销，如需恢复可联系管理员");
        }
        if (UserConstant.STATUS_BANNED.equals(loginUser.getStatus())) {
            String banMsg = buildBanMessage(loginUser.getId());
            asyncTaskService.saveLoginRecord(buildLoginRecord(loginUser.getId(), loginUser.getUsername(),
                    identifier, "code", clientIp, null, userAgent, browser, os, "fail", banMsg));
            throw new BusinessException(banMsg);
        }
        // 禁言用户可以登录，仅限制发言

        // 6. 获取位置，更新登录信息
        String location = getFormattedLocation(clientIp);
        loginUser.setIsOnline(UserConstant.ONLINE);
        updateLoginInfo(loginUser, clientIp, location);

        // 7. 记录登录成功
        loginSecurityService.recordLoginSuccess(identifier, clientIp);
        loginSecurityService.clearCaptchaRequired(identifier);

        // 8. 生成双Token
        String accessToken = generateAccessToken(loginUser);
        String refreshToken = jwtTokenService.generateRefreshToken(buildTokenClaims(loginUser));

        // 9. 异步记录
        asyncTaskService.saveLoginRecord(buildLoginRecord(loginUser.getId(), loginUser.getUsername(),
                identifier, "code", clientIp, location, userAgent, browser, os, "success", null));

        Map<String, Object> loginData = new HashMap<>();
        loginData.put("phone", loginUser.getPhone() != null ? loginUser.getPhone() : loginUser.getEmail());
        loginData.put("loginIp", clientIp);
        loginData.put("loginLocation", location);
        loginData.put("loginType", "code");
        asyncTaskService.recordLoginEvent(loginUser.getId(), loginData);

        log.info("验证码登录成功: userId={}, account={}, loginIp={}", loginUser.getId(), maskAccount(identifier), clientIp);

        return buildLoginResult(loginUser, accessToken, refreshToken, clientIp, location);
    }

    // ==================== 发送验证码 ====================

    @Override
    public void sendVerificationCode(SendCodeRequest request) {
        String target = request.getTarget();
        String type = request.getType() != null ? request.getType() : "login";

        if (!Arrays.asList("login", "register", "reset", "change_account").contains(type)) {
            throw new BusinessException("验证码类型错误");
        }

        boolean isEmailTarget = isEmail(target);

        // 1. 频率限制
        String rateLimitKey = "code:rate:" + target + ":" + type;
        Long sendCount = redisTemplate.opsForValue().increment(rateLimitKey);
        if (sendCount == 1) {
            redisTemplate.expire(rateLimitKey, 1, TimeUnit.MINUTES);
        }
        if (sendCount > 3) {
            throw new BusinessException("发送过于频繁，请稍后再试");
        }

        // 2. 生成本地验证码并立即存入Redis（先于IO操作，确保快速响应用户）
        String code = String.format("%06d", new Random().nextInt(999999));
        String cacheKey = "code:" + type + ":" + target;
        int expireMinutes = "register".equals(type) || "reset".equals(type) ? 10 : 5;
        redisTemplate.opsForValue().set(cacheKey, code, expireMinutes, TimeUnit.MINUTES);

        // 3. 异步发送（不阻塞响应）
        if (isEmailTarget) {
            emailService.sendAsync(target, code, type);
        } else {
            smsService.sendAsync(target, code, type);
        }

        log.info("验证码已生成并提交异步发送: target={}, type={}", maskAccount(target), type);
        // ====== 临时调试：打印验证码到日志，测试完成后请删除此行 ======
//        log.info("【临时调试-验证码】code={}  target={}  type={}", code, maskAccount(target), type);
    }

    // ==================== 重置密码 ====================

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String newPwd = request.getNewPwd();
        String rePwd = request.getRePwd();
        String code = request.getCode();
        String token = request.getToken();

        // 1. 参数校验
        if (newPwd == null || newPwd.isEmpty() || rePwd == null || rePwd.isEmpty()) {
            throw new BusinessException("参数不能为空");
        }
        if (!newPwd.equals(rePwd)) {
            throw new BusinessException("两次密码不一致");
        }

        // 2. 获取当前用户
        Map<String, Object> claims = ThreadLocalUtil.get();
        String phone = (String) claims.get("phone");
        Integer userId = (Integer) claims.get("id");

        // 3. 验证验证码
        verifyCode(phone, "reset", code);

        // 4. 检查新旧密码是否相同
//        User user = userService.findByPhone(phone);
//        if (BCryptUtil.matches(newPwd, user.getPassword())) {
//            throw new BusinessException("新密码不能和旧密码相同");
//        }

        // 5. 更新密码
        userService.updatePwd(newPwd);

        // 6. Token失效处理
        jwtTokenService.addToBlacklist(token);
        jwtTokenService.incrementTokenVersion(userId);
        jwtTokenService.revokeRefreshToken(userId);
    }

    // ==================== 更换手机号/邮箱 ====================

    @Override
    @Transactional
    public ChangeAccountResult changeAccount(ChangeAccountRequest request) {
        String code = request.getCode();
        String newPhone = request.getNewPhone();
        String newEmail = request.getNewEmail();
        String verifyMethod = request.getVerifyMethod() != null ? request.getVerifyMethod() : "phone";

        // 1. 获取当前用户（身份来源：JWT，非前端传参）
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");
        User user = userService.findUserById(userId);

        // 2. 确定验证目标，核实验证码
        String verifyTarget;
        if ("email".equals(verifyMethod)) {
            verifyTarget = user.getEmail();
            if (verifyTarget == null || verifyTarget.isEmpty()) {
                throw new BusinessException("当前未绑定邮箱，无法通过邮箱验证");
            }
        } else {
            verifyTarget = user.getPhone();
            if (verifyTarget == null || verifyTarget.isEmpty()) {
                throw new BusinessException("当前未绑定手机号，无法通过手机验证");
            }
        }
        verifyCode(verifyTarget, "change_account", code);

        // 3. 更新手机号
        if (newPhone != null && !newPhone.isEmpty()) {
            if (!newPhone.matches("^1[3-9]\\d{9}$")) {
                throw new BusinessException("手机号格式不正确");
            }
            User existPhone = userService.findByPhone(newPhone);
            if (existPhone != null && !existPhone.getId().equals(userId)) {
                throw new BusinessException("该手机号已被其他用户绑定");
            }
            userService.updatePhone(userId, newPhone);
            user.setPhone(newPhone);
            log.info("用户更换手机号成功: userId={}, newPhone={}", userId, maskPhone(newPhone));
        }

        // 4. 更新邮箱
        if (newEmail != null && !newEmail.isEmpty()) {
            if (!isEmail(newEmail)) {
                throw new BusinessException("邮箱格式不正确");
            }
            User existEmail = userService.findByEmail(newEmail);
            if (existEmail != null && !existEmail.getId().equals(userId)) {
                throw new BusinessException("该邮箱已被其他用户绑定");
            }
            userService.updateUserEmail(userId, newEmail);
            user.setEmail(newEmail);
            log.info("用户更换邮箱成功: userId={}, newEmail={}", userId, maskEmail(newEmail));
        }

        // 5. 无变更
        if ((newPhone == null || newPhone.isEmpty()) && (newEmail == null || newEmail.isEmpty())) {
            throw new BusinessException("未提供新的手机号或邮箱");
        }

        // 6. 返回脱敏后的结果
        return ChangeAccountResult.builder()
                .phone(maskPhone(user.getPhone()))
                .email(maskEmail(user.getEmail()))
                .build();
    }

    // ==================== 忘记密码（无需登录态） ====================

    @Override
    @Transactional
    public void resetPasswordByCode(ResetPasswordByCodeRequest request) {
        String account = normalizeAccount(request.getAccount());
        String code = request.getCode();
        String newPwd = request.getNewPwd();
        String rePwd = request.getRePwd();

        if (newPwd == null || newPwd.isEmpty() || rePwd == null || rePwd.isEmpty()) {
            throw new BusinessException("参数不能为空");
        }
        if (!newPwd.equals(rePwd)) {
            throw new BusinessException("两次密码不一致");
        }
        if (!newPwd.matches("^[a-f0-9]{64}$")) {
            throw new BusinessException("密码格式不正确");
        }

        // 1. 验证验证码
        verifyCode(account, "reset", code);

        // 2. 查找用户
        User user = isEmail(account) ? userService.findByEmail(account) : userService.findByPhone(account);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }

        // 3. 检查新旧密码是否相同
        if (BCryptUtil.matches(newPwd, user.getPassword())) {
            throw new BusinessException("新密码不能和旧密码相同");
        }

        // 4. 更新密码
        userService.updatePasswordById(user.getId(), newPwd);

        log.info("忘记密码-密码重置成功: userId={}, account={}", user.getId(), maskAccount(account));
    }

    // ==================== 登出 ====================

    @Override
    public void logout(Integer userId, String token) {
        jwtTokenService.addToBlacklist(token);

        if (userId != null) {
            updateLoginRecord(userId);
            jwtTokenService.revokeRefreshToken(userId);
            // 登出时立即标记离线（WebSocket 随后也会触发，双重保障）
            userMapper.updateUserOnlineStatus(userId, "offline");
        }

        log.info("用户登出成功");
    }

    // ==================== 注销账号 ====================

    @Override
    @Transactional
    public void deleteAccount(Integer userId, String token) {
        if (userId == null) {
            throw new BusinessException("用户ID不能为空");
        }

        User user = userService.findUserById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        // 1. Token加入黑名单
        jwtTokenService.addToBlacklist(token);

        // 2. 撤销Refresh Token
        jwtTokenService.revokeRefreshToken(userId);

        // 3. 软删除用户（设置状态为deleted）
        userService.deleteAccount(userId);

        log.info("用户已注销账号: userId={}", userId);
    }

    // ==================== 资料完善奖励 ====================

    @Override
    @Transactional
    public Map<String, Object> claimProfileCompletionReward(Integer userId) {
        User user = userService.findUserById(userId);
        if (user == null) throw new BusinessException("用户不存在");

        Map<String, Object> completion = UserConstant.getProfileCompletion(user);
        if (!Boolean.TRUE.equals(completion.get("isComplete"))) {
            throw new BusinessException("资料尚未完善，还差 " + completion.get("remaining") + " 项");
        }

        // 检查是否已领取过（Redis防重复，DB兜底查询）
        String claimedKey = "profile:reward:claimed:" + userId;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(claimedKey))) {
            throw new BusinessException("奖励已领取过，每个账号仅限一次");
        }
        try {
            if (userProfileRewardMapper.countByUserId(userId) > 0) {
                redisTemplate.opsForValue().set(claimedKey, "1");
                throw new BusinessException("奖励已领取过，每个账号仅限一次");
            }
        } catch (BusinessException e) { throw e; }
        catch (Exception e) { log.warn("查询user_profile_reward失败(表可能未创建): {}", e.getMessage()); }

        int coinAwarded = UserConstant.CoinAction.getBaseCoin(UserConstant.ExpAction.COMPLETE_PROFILE);
        int expAwarded = UserConstant.ExpAction.getBaseExp(UserConstant.ExpAction.COMPLETE_PROFILE);

        // 发放经验（同步写入DB，写入user_exp_record表；expService内部已同步增加电力）
        Map<String, Object> expResult = expService.addExperience(userId, UserConstant.ExpAction.COMPLETE_PROFILE, "完善资料奖励");
        if (!Boolean.TRUE.equals(expResult.get("success"))) {
            log.error("完善资料奖励发放失败: userId={}, result={}", userId, expResult);
            throw new BusinessException("奖励发放失败，请稍后重试");
        }

        // 写入user_profile_reward表（持久化领取记录；表未创建则跳过）
        try {
            UserProfileReward rewardRecord = new UserProfileReward();
            rewardRecord.setUserId(userId);
            rewardRecord.setExpAwarded(expAwarded);
            rewardRecord.setCoinAwarded(coinAwarded);
            userProfileRewardMapper.insert(rewardRecord);
        } catch (Exception e) {
            log.warn("写入user_profile_reward失败(表可能未创建): {}", e.getMessage());
        }

        // Redis标记已领取
        redisTemplate.opsForValue().set(claimedKey, "1");

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("expAwarded", expAwarded);
        result.put("coinAwarded", coinAwarded);
        result.put("message", "恭喜获得完善资料奖励！经验+" + expAwarded + "，电力+" + coinAwarded);

        log.info("用户 {} 领取了资料完善奖励: exp={}, coin={}", userId, expAwarded, coinAwarded);
        return result;
    }

    @Override
    public boolean isProfileRewardClaimed(Integer userId) {
        String claimedKey = "profile:reward:claimed:" + userId;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(claimedKey))) return true;
        try {
            return userProfileRewardMapper.countByUserId(userId) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    // ==================== 刷新Token ====================

    @Override
    public Map<String, Object> refreshToken(String refreshToken) {
        // 刷新前检查用户是否被封禁或注销
        try {
            Map<String, Object> oldClaims = jwtTokenService.parseToken(refreshToken);
            Integer userId = (Integer) oldClaims.get("id");
            if (userId != null) {
                User user = userService.findUserById(userId);
                if (user == null) throw new BusinessException("用户不存在，请重新登录");
                if (UserConstant.STATUS_BANNED.equals(user.getStatus())) {
                    jwtTokenService.revokeRefreshToken(userId);
                    throw new BusinessException(buildBanMessage(userId));
                }
                if (UserConstant.STATUS_DELETED.equals(user.getStatus())) {
                    jwtTokenService.revokeRefreshToken(userId);
                    throw new BusinessException("账号已被注销，如需恢复可联系管理员");
                }
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("刷新Token时检查用户状态失败", e);
        }

        String newAccessToken = jwtTokenService.refreshAccessToken(refreshToken);
        if (newAccessToken == null) {
            throw new BusinessException("登录已过期，正在尝试重新登录，请稍等...");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("accessToken", newAccessToken);
        data.put("tokenType", "Bearer");

        log.info("Access Token刷新成功");
        return data;
    }

    // ==================== 私有辅助方法 ====================

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) return phone;
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }

    private String maskEmail(String email) {
        if (email == null) return null;
        int at = email.indexOf('@');
        if (at <= 2) return email;
        return email.substring(0, 2) + "***" + email.substring(at);
    }

    /**
     * 通用账号脱敏：自动识别邮箱或手机号
     */
    private String maskAccount(String account) {
        if (account == null || account.isEmpty()) return "unknown";
        if (isEmail(account)) return maskEmail(account);
        if (account.matches("1[3-9]\\d{9}")) return maskPhone(account);
        if (account.length() <= 4) return "******";
        return account.substring(0, Math.min(3, account.length())) + "***";
    }

    private String normalizeAccount(String account) {
        if (account == null) return "";
        return account.trim().toLowerCase();
    }

    private boolean isEmail(String input) {
        return input != null && input.contains("@") && input.matches("^[\\w.+-]+@[\\w-]+\\.[\\w.]+$");
    }

    /**
     * 验证验证码（支持 code 和 sms 两种前缀的key，验证成功后删除）
     */
    private void verifyCode(String target, String type, String code) {
        String cacheKey = "code:" + type + ":" + target;
        String cachedCode = (String) redisTemplate.opsForValue().get(cacheKey);
        if (cachedCode == null) {
            cacheKey = "sms:" + type + ":" + target;
            cachedCode = (String) redisTemplate.opsForValue().get(cacheKey);
        }

        if (cachedCode == null) {
            throw new BusinessException("验证码已过期");
        }

        if (!cachedCode.equals(code)) {
            throw new BusinessException("验证码错误");
        }

        redisTemplate.delete(cacheKey);
    }

    private String getRemainingHint(String identifier, int failedCount) {
        int remaining = LoginSecurityService.MAX_FAIL_COUNT - failedCount;
        if (remaining <= 0) return "，账号已被临时锁定";
        if (remaining <= 3) return "，还剩" + remaining + "次机会";
        return "";
    }

    /**
     * 验证密码（BCrypt）
     */
    private boolean verifyPassword(String rawPassword, User user) {
        return BCryptUtil.matches(rawPassword, user.getPassword());
    }

    /**
     * 获取格式化位置信息
     */
    private String getFormattedLocation(String clientIp) {
        try {
            Map<String, String> locationInfo = advancedIpLocationUtil.getDetailedLocation(clientIp);
            String country = locationInfo.getOrDefault("country", "未知");
            String region = locationInfo.getOrDefault("region", "未知");
            String city = locationInfo.getOrDefault("city", "未知");

            if ("中国".equals(country)) {
                if (region.equals(city) || (city != null && city.contains("市辖区"))) {
                    return region;
                }
                return region + "·" + city;
            } else if (!"未知".equals(country)) {
                return country;
            }
        } catch (Exception e) {
            log.debug("获取位置信息失败", e);
        }
        return ipLocationUtil.getLocation(clientIp);
    }

    /**
     * 更新用户登录信息（同步计算loginDays + totalLoginDays，异步持久化DB）
     * loginDays/totalLoginDays必须在同步阶段完成计算（返回值依赖这些字段），
     * DB写入通过AsyncTaskService异步执行以提升登录响应速度
     */
    private void updateLoginInfo(User user, String clientIp, String location) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now();

        user.setLastLoginIp(clientIp);
        user.setLastLoginLocation(location);
        user.setLastLoginTime(now);
        user.setLastActiveTime(now);

        LocalDate lastLoginDate = user.getLastLoginDate();

        if (lastLoginDate == null) {
            user.setLoginDays(1);
        } else {
            LocalDate yesterday = today.minusDays(1);
            if (lastLoginDate.equals(yesterday)) {
                user.setLoginDays(user.getLoginDays() + 1);
            } else if (!lastLoginDate.equals(today)) {
                user.setLoginDays(1);
            }
        }

        user.setLastLoginDate(today);

        if (lastLoginDate == null || !lastLoginDate.equals(today)) {
            user.setTotalLoginDays(user.getTotalLoginDays() + 1);
            asyncTaskService.addDailyLoginExp(user.getId(), user.getLoginDays());
            log.info("用户每日登录奖励已提交: userId={}, loginDays={}, totalLoginDays={}",
                    user.getId(), user.getLoginDays(), user.getTotalLoginDays());
        }

        // DB写入改异步，不阻塞登录响应
        asyncTaskService.persistLoginInfo(user);
    }

    /**
     * 生成Access Token并组装claims
     */
    private String generateAccessToken(User user) {
        return jwtTokenService.generateAccessToken(buildTokenClaims(user));
    }

    private Map<String, Object> buildTokenClaims(User user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("id", user.getId());
        claims.put("phone", user.getPhone());
        claims.put("username", user.getUsername());
        claims.put("nickname", user.getNickname());
        claims.put("userType", user.getUserType());
        claims.put("status", user.getStatus());
        claims.put("avatar", user.getAvatar());
        Long tokenVersion = jwtTokenService.getTokenVersion(user.getId());
        claims.put("version", tokenVersion.intValue());
        return claims;
    }

    /**
     * 构建封禁提示信息（含到期时间和原因）
     */
    private String buildBanMessage(Integer userId) {
        try {
            UserSetting setting = userSettingMapper.selectByUserId(userId);
            if (setting != null && "banned".equals(setting.getBanStatus())) {
                StringBuilder sb = new StringBuilder("账号已被封禁");
                if (setting.getBanReason() != null && !setting.getBanReason().isBlank()) {
                    sb.append("，原因：").append(setting.getBanReason());
                }
                if (setting.getBanEndTime() != null) {
                    sb.append("，解封时间：").append(setting.getBanEndTime()
                            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
                } else {
                    sb.append("（永久封禁）");
                }
                return sb.toString();
            }
        } catch (Exception ignored) {}
        return "账号已被封禁";
    }

    /**
     * 构建登录记录，自动识别 identifier 为邮箱或手机号
     */
    private LoginRecord buildLoginRecord(Integer userId, String username, String identifier, String loginType,
                                         String loginIp, String loginLocation,
                                         String userAgent, String browser, String os,
                                         String status, String failReason) {
        LoginRecord record = new LoginRecord();
        record.setUserId(userId);
        record.setUsername(username);
        if (identifier != null && isEmail(identifier)) {
            record.setEmail(identifier);
        } else {
            record.setPhone(identifier);
        }
        record.setLoginType(loginType);
        record.setLoginIp(loginIp);
        record.setLoginLocation(loginLocation);
        record.setDeviceInfo(userAgent);
        record.setBrowser(browser);
        record.setOs(os);
        record.setStatus(status);
        record.setFailReason(failReason);
        record.setLoginTime(LocalDateTime.now());
        return record;
    }

    /**
     * 登出时更新登录记录
     */
    private void updateLoginRecord(Integer userId) {
        LoginRecord loginRecord = loginRecordService.getLatestRecord(userId);
        log.info("用户登出，更新登录记录: {}", loginRecord);
        if (loginRecord != null) {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime loginTime = loginRecord.getLoginTime();
            Duration duration = Duration.between(loginTime, now);
            long minutes = duration.toMinutes();
            loginRecordService.updateLogoutTime(loginRecord.getId(), minutes);
        }
    }

    /**
     * 构建登录响应
     */
    private LoginResult buildLoginResult(User loginUser, String accessToken, String refreshToken,
                                         String clientIp, String location) {
        LoginResult.LoginResultBuilder builder = LoginResult.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .accessTokenExpireIn(1800)
                .userId(loginUser.getId())
                .phone(loginUser.getPhone() != null ? maskPhone(loginUser.getPhone()) : loginUser.getEmail())
                .username(loginUser.getUsername())
                .nickname(loginUser.getNickname())
                .avatar(loginUser.getAvatar())
                .userType(loginUser.getUserType())
                .status(loginUser.getStatus())
                .location(location)
                .lastLoginTime(loginUser.getLastLoginTime())
                .lastLoginIp(clientIp)
                .loginDays(loginUser.getLoginDays())
                .totalLoginDays(loginUser.getTotalLoginDays())
                .level(loginUser.getLevel())
                .exp(loginUser.getExp())
                .isOnline(loginUser.getIsOnline());

        if (loginUser.isVip()) {
            builder.vipType(loginUser.getVipType())
                    .vipExpireTime(loginUser.getVipExpireTime())
                    .vipRemainingDays(loginUser.getVipRemainingDays());
        }

        return builder.build();
    }

    /**
     * 业务异常（Service层内部使用，由Controller统一转换为Result.error）
     */
    public static class BusinessException extends RuntimeException {
        public BusinessException(String message) {
            super(message);
        }
    }
}
