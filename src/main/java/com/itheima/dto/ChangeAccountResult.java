package com.itheima.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ChangeAccountResult {
    private String phone;
    private String email;
}
