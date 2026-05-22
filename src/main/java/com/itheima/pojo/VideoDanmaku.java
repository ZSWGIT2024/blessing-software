package com.itheima.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class VideoDanmaku {

    private Long id;
    private Integer videoId;
    private String mediaSource;
    private Integer userId;
    private String username;
    private String content;
    private String color;
    private BigDecimal position;
    private Integer fontSize;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
