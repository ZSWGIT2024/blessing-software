package com.itheima.dto;

import lombok.Data;

@Data
public class ResetPasswordByCodeRequest {
    private String account;
    private String code;
    private String newPwd;
    private String rePwd;
}
