package com.itheima.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 欢迎页面配置实体
 */
@Data
public class WelcomePage {
    private Long id;
    private String mediaType;
    private String mediaUrl;
    private String welcomeTitle;
    private String welcomeSubtitle;
    private String updateContent;
    private String templateType;
    private Integer eventEnabled;
    private String eventTitle;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime eventTargetTime;

    private String eventDescription;
    private Integer isActive;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
