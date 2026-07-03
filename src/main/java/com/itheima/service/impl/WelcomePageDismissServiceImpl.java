package com.itheima.service.impl;

import com.itheima.mapper.WelcomePageDismissMapper;
import com.itheima.pojo.WelcomePageDismiss;
import com.itheima.service.WelcomePageDismissService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * 欢迎页"今日不再展示" 服务实现
 */
@Service
@RequiredArgsConstructor
public class WelcomePageDismissServiceImpl implements WelcomePageDismissService {

    private final WelcomePageDismissMapper welcomePageDismissMapper;

    @Override
    public boolean isDismissedToday(Integer userId) {
        WelcomePageDismiss record = welcomePageDismissMapper.findByUserAndDate(userId, LocalDate.now());
        return record != null;
    }

    @Override
    public void dismissToday(Integer userId) {
        // 先检查是否已有记录，防止唯一键冲突
        if (isDismissedToday(userId)) return;

        WelcomePageDismiss dismiss = new WelcomePageDismiss();
        dismiss.setUserId(userId);
        dismiss.setDismissDate(LocalDate.now());
        welcomePageDismissMapper.insert(dismiss);
    }
}
