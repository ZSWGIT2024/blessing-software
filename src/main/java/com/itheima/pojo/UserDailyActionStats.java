package com.itheima.pojo;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class UserDailyActionStats {
    private Integer id;
    private Integer userId;
    private LocalDate actionDate;
    private String actionType;
    private Integer expCount;
    private Integer coinCount;
    private Integer totalExp;
    private Integer totalCoin;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
