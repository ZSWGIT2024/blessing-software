package com.itheima.dto;

import lombok.Data;

@Data
public class ChangeAccountRequest {
    private String verifyMethod;  // "phone" or "email" — which channel to verify current identity
    private String code;
    private String newPhone;
    private String newEmail;
}
