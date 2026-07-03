package com.itheima.service;

import com.itheima.dto.AvatarFrameWithStatusDTO;
import com.itheima.pojo.AvatarFrame;

import java.util.List;

public interface AvatarFrameService {

    AvatarFrame getDefaultFrame();
    AvatarFrame getCurrentFrame(Integer userId);
    List<AvatarFrame> getAvailableFrames(Integer userId);
    boolean changeUserFrame(Integer userId, Integer frameId);
    void unlockFrameForUser(Integer userId, Integer frameId);

    /** 为新注册用户同步分配默认头像框（解锁并设 frame 1 为当前使用） */
    void initDefaultFrameForNewUser(Integer userId);

    // 修改返回类型为DTO
    List<AvatarFrameWithStatusDTO> getAllFramesWithStatus(Integer userId);
}