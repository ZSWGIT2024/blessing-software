package com.itheima.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class GroupMessageAdminDTO {
    private Long id;
    private String messageId;
    private String groupId;
    private Integer senderId;
    private String senderName;
    private String senderAvatar;
    private String contentType;
    private String content;
    private String originalContent;
    private Long fileId;
    private String fileName;
    private String filePath;
    private String fileType;
    private Long fileSize;
    private String thumbnailPath;
    private String extraData;
    private String status;
    private Boolean isDeleted;
    private Boolean isFiltered;
    private String filteredWords;
    private Boolean mentionAll;
    private LocalDateTime withdrawTime;
    private LocalDateTime createTime;
}
