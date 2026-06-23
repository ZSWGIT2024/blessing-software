package com.itheima.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class WorldMessageAdminDTO {
    private Long id;
    private String messageId;
    private Integer senderId;
    private String senderName;
    private String senderAvatar;
    private String contentType;
    private String content;
    private String originalContent;
    private String fileUrl;
    private String extraData;
    private String status;
    private Boolean isDeleted;
    private Boolean isFiltered;
    private String filteredWords;
    private LocalDateTime withdrawTime;
    private LocalDateTime createTime;
}
