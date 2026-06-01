package com.itheima.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Report {
    private Integer id;
    private Integer reporterId;          // 举报人ID
    private String targetType;           // 目标类型：comment/media/user
    private Integer targetId;            // 目标ID
    private String reason;               // 举报原因
    private String status = "pending";   // 状态：pending-待处理，resolved-已处理，dismissed-已驳回
    private Integer handlerId;           // 处理人ID
    private String handleResult;         // 处理结果

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime handleTime;    // 处理时间

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;    // 创建时间
}
