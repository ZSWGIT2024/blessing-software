package com.itheima.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 欢迎页"今日不再展示"记录
 */
@Data
public class WelcomePageDismiss {
    private Long id;
    private Integer userId;
    private LocalDate dismissDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
