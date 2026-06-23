package com.itheima.pojo;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserSearchHistory {
    private Long id;
    private Integer userId;
    private String keyword;
    private LocalDateTime createTime;
}
