package com.itheima.service.impl;

import com.aliyuncs.CommonRequest;
import com.aliyuncs.CommonResponse;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.http.MethodType;
import com.aliyuncs.profile.DefaultProfile;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 短信验证码发送服务（阿里云号码认证 dypns）
 */
@Slf4j
@Service
public class SmsService {

    @Value("${aliyun.dypns.access-key-id}")
    private String accessKeyId;

    @Value("${aliyun.dypns.access-key-secret}")
    private String accessKeySecret;

    @Value("${aliyun.dypns.sign-name}")
    private String signName;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private volatile IAcsClient client;

    /**
     * 发送短信验证码
     * @param phone 手机号
     * @param type  类型：login/register/reset/change_account
     * @return 阿里云生成的验证码，失败返回 null
     */
    public String send(String phone, String type) {
        String templateCode = getTemplateCode(type);
        long validTime = "register".equals(type) || "reset".equals(type) ? 600 : 300;
        String templateParam = "{\"code\":\"##code##\",\"min\":\"" + (validTime / 60) + "\"}";

        try {
            CommonRequest request = new CommonRequest();
            request.setSysMethod(MethodType.POST);
            request.setSysDomain("dypnsapi.aliyuncs.com");
            request.setSysVersion("2017-05-25");
            request.setSysAction("SendSmsVerifyCode");
            request.putQueryParameter("PhoneNumber", phone);
            request.putQueryParameter("SignName", signName);
            request.putQueryParameter("TemplateCode", templateCode);
            request.putQueryParameter("TemplateParam", templateParam);
            request.putQueryParameter("CodeType", "1");
            request.putQueryParameter("CodeLength", "6");
            request.putQueryParameter("ValidTime", String.valueOf(validTime));
            request.putQueryParameter("ReturnVerifyCode", "true");
            request.putQueryParameter("DuplicatePolicy", "1");
            request.putQueryParameter("Interval", "60");

            CommonResponse response = getClient().getCommonResponse(request);
            JsonNode body = objectMapper.readTree(response.getData());

            if (!"OK".equals(body.path("Code").asText())) {
                log.error("短信验证码发送失败: phone={}, code={}, msg={}",
                        phone, body.path("Code").asText(), body.path("Message").asText());
                return null;
            }

            JsonNode model = body.path("Model");
            String code = model.path("VerifyCode").asText();
            log.info("短信验证码发送成功: phone={}, bizId={}", phone, model.path("BizId").asText());
            return code;

        } catch (Exception e) {
            log.error("短信验证码发送异常: phone={}", phone, e);
            return null;
        }
    }

    private IAcsClient getClient() {
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    DefaultProfile profile = DefaultProfile.getProfile(
                            "cn-hangzhou", accessKeyId, accessKeySecret);
                    client = new DefaultAcsClient(profile);
                }
            }
        }
        return client;
    }

    private String getTemplateCode(String type) {
        switch (type) {
            case "reset":
                return "100003";
            case "change_account":
                return "100005";
            case "login":
            case "register":
            default:
                return "100001";
        }
    }
}

