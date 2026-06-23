package com.itheima.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChatMessageAdminDTO {
    private Long id;
    private String messageId;
    private Integer senderId;
    private String senderName;
    private String senderAvatar;
    private Integer receiverId;
    private String receiverName;
    private String receiverAvatar;
    private String chatType;
    private String contentType;
    private String content;
    private String originalContent;
    private String status;
    private Boolean isDeleted;
    private Boolean isRead;
    private Boolean isFiltered;
    private Long fileId;
    private String fileName;
    private String filePath;
    private String fileType;
    private Long fileSize;
    private String thumbnailPath;
    private String extraData;
    private LocalDateTime readTime;
    private LocalDateTime withdrawTime;
    private LocalDateTime createTime;
}
