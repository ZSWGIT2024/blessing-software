package com.itheima.service.impl;

import com.itheima.mapper.AboutMeMapper;
import com.itheima.pojo.AboutMe;
import com.itheima.service.AboutMeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 打赏记录 Service 实现
 */
@Service
@RequiredArgsConstructor
public class AboutMeServiceImpl implements AboutMeService {

    private final AboutMeMapper aboutMeMapper;

    @Override
    public void add(AboutMe aboutMe) {
        aboutMeMapper.insert(aboutMe);
    }

    @Override
    public void update(AboutMe aboutMe) {
        aboutMeMapper.update(aboutMe);
    }

    @Override
    public void deleteById(Long id) {
        aboutMeMapper.deleteById(id);
    }

    @Override
    public AboutMe findById(Long id) {
        return aboutMeMapper.findById(id);
    }

    @Override
    public Map<String, Object> findConfirmedPage(Integer pageNum, Integer pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<AboutMe> list = aboutMeMapper.findConfirmedPage(offset, pageSize);
        long total = aboutMeMapper.countConfirmed();

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        result.put("page", pageNum);
        result.put("pageSize", pageSize);
        return result;
    }

    @Override
    public List<AboutMe> findLatest(Integer limit) {
        return aboutMeMapper.findLatest(limit);
    }

    @Override
    public Map<String, Object> findAdminPage(Integer pageNum, Integer pageSize, String keyword, Integer status) {
        int offset = (pageNum - 1) * pageSize;
        List<AboutMe> list = aboutMeMapper.findAdminPage(offset, pageSize, keyword, status);
        long total = aboutMeMapper.countAdmin(keyword, status);

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        result.put("page", pageNum);
        result.put("pageSize", pageSize);
        return result;
    }
}
