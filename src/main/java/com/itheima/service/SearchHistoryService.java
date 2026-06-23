package com.itheima.service;

import com.itheima.mapper.UserSearchHistoryMapper;
import com.itheima.pojo.UserSearchHistory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchHistoryService {

    private final UserSearchHistoryMapper searchHistoryMapper;

    /** 获取用户最近搜索历史 */
    public List<UserSearchHistory> getUserHistory(Integer userId, int limit) {
        return searchHistoryMapper.findByUserId(userId, Math.min(limit, 20));
    }

    /** 保存搜索关键词（去重：同用户同关键词只保留最新时间） */
    @Transactional
    public void saveKeyword(Integer userId, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return;
        keyword = keyword.trim();
        if (keyword.length() > 200) keyword = keyword.substring(0, 200);

        // 去重：先删除同关键词旧记录，再插入
        searchHistoryMapper.deleteByUserIdAndKeyword(userId, keyword);

        UserSearchHistory record = new UserSearchHistory();
        record.setUserId(userId);
        record.setKeyword(keyword);
        searchHistoryMapper.insert(record);

        // 清理超过20条的最旧记录
        searchHistoryMapper.deleteExcess(userId);
    }

    /** 清空用户的搜索历史 */
    @Transactional
    public void clearHistory(Integer userId) {
        searchHistoryMapper.deleteByUserId(userId);
    }
}
