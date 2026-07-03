package com.itheima.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 打赏记录实体
 */
@Data
public class AboutMe {
    private Long id;
    private Long userId;
    private String username;
    private BigDecimal amount;
    private String payerAccount;
    private String paymentMethod;
    private String message;
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    // 联表查询字段
    private String avatar;       // user.avatar
    private String avatarFrame;  // avatar_frame.url (通过user_avatar_frame关联)
}
