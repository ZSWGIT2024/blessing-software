package com.itheima.service.impl;

import com.itheima.mapper.WelcomePageMapper;
import com.itheima.pojo.WelcomePage;
import com.itheima.service.WelcomePageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 欢迎页面 Service 实现
 */
@Service
@RequiredArgsConstructor
public class WelcomePageServiceImpl implements WelcomePageService {

    private final WelcomePageMapper welcomePageMapper;

    @Override
    public void add(WelcomePage wp) {
        welcomePageMapper.insert(wp);
    }

    @Override
    public void update(WelcomePage wp) {
        welcomePageMapper.update(wp);
    }

    @Override
    public WelcomePage findById(Long id) {
        return welcomePageMapper.findById(id);
    }

    @Override
    public WelcomePage findActive() {
        return welcomePageMapper.findActive();
    }

    @Override
    public List<WelcomePage> findAll() {
        return welcomePageMapper.findAll();
    }

    @Override
    public void activate(Long id) {
        welcomePageMapper.deactivateAll();
        welcomePageMapper.activateById(id);
    }
}
