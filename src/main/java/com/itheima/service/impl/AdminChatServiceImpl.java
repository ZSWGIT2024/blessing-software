package com.itheima.service.impl;

import com.itheima.dto.ChatMessageAdminDTO;
import com.itheima.dto.GroupMessageAdminDTO;
import com.itheima.dto.WorldMessageAdminDTO;
import com.itheima.mapper.ChatGroupMessageMapper;
import com.itheima.mapper.ChatWorldMessageMapper;
import com.itheima.mapper.SocialMapper;
import com.itheima.pojo.PageBean;
import com.itheima.service.AdminChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminChatServiceImpl implements AdminChatService {

    private final ChatWorldMessageMapper worldMessageMapper;
    private final SocialMapper socialMapper;
    private final ChatGroupMessageMapper groupMessageMapper;

    private String normalizeEndDate(String endDate) {
        if (endDate != null && !endDate.isEmpty() && endDate.length() == 10) {
            return endDate + " 23:59:59";
        }
        return endDate;
    }

    @Override
    public PageBean<WorldMessageAdminDTO> getWorldMessages(int page, int size, Map<String, Object> filters) {
        int offset = (page - 1) * size;
        String contentType = (String) filters.get("contentType");
        String keyword = (String) filters.get("keyword");
        Boolean isDeleted = filters.containsKey("isDeleted") ? (Boolean) filters.get("isDeleted") : null;
        String startDate = (String) filters.get("startDate");
        String endDate = normalizeEndDate((String) filters.get("endDate"));

        List<WorldMessageAdminDTO> list = worldMessageMapper.selectPageForAdmin(
                offset, size, contentType, keyword, isDeleted, startDate, endDate);
        long total = worldMessageMapper.countForAdmin(contentType, keyword, isDeleted, startDate, endDate);

        return new PageBean<>(total, list);
    }

    @Override
    public PageBean<ChatMessageAdminDTO> getPrivateMessages(int page, int size, Map<String, Object> filters) {
        int offset = (page - 1) * size;
        String contentType = (String) filters.get("contentType");
        String keyword = (String) filters.get("keyword");
        String chatType = (String) filters.get("chatType");
        Boolean isDeleted = filters.containsKey("isDeleted") ? (Boolean) filters.get("isDeleted") : null;
        String startDate = (String) filters.get("startDate");
        String endDate = normalizeEndDate((String) filters.get("endDate"));

        List<ChatMessageAdminDTO> list = socialMapper.selectChatMessagePageForAdmin(
                offset, size, contentType, keyword, chatType, isDeleted, startDate, endDate);
        long total = socialMapper.countChatMessageForAdmin(contentType, keyword, chatType, isDeleted, startDate, endDate);

        return new PageBean<>(total, list);
    }

    @Override
    public PageBean<GroupMessageAdminDTO> getGroupMessages(int page, int size, Map<String, Object> filters) {
        int offset = (page - 1) * size;
        String contentType = (String) filters.get("contentType");
        String keyword = (String) filters.get("keyword");
        String groupId = (String) filters.get("groupId");
        Boolean isDeleted = filters.containsKey("isDeleted") ? (Boolean) filters.get("isDeleted") : null;
        String startDate = (String) filters.get("startDate");
        String endDate = normalizeEndDate((String) filters.get("endDate"));

        List<GroupMessageAdminDTO> list = groupMessageMapper.selectPageForAdmin(
                offset, size, contentType, keyword, groupId, isDeleted, startDate, endDate);
        long total = groupMessageMapper.countForAdmin(contentType, keyword, groupId, isDeleted, startDate, endDate);

        return new PageBean<>(total, list);
    }

    @Override
    public boolean softDeleteWorldMessage(String messageId) {
        return worldMessageMapper.softDelete(messageId) > 0;
    }

    @Override
    public boolean softDeletePrivateMessage(String messageId) {
        return socialMapper.updateMessageToDeleted(messageId) > 0;
    }

    @Override
    public boolean softDeleteGroupMessage(String messageId) {
        return groupMessageMapper.markAsDeleted(messageId) > 0;
    }

    @Override
    public Map<String, Object> getChatStatistics() {
        Map<String, Object> stats = new HashMap<>();

        // 世界聊天统计
        long worldTotal = worldMessageMapper.count();
        long worldDeleted = worldMessageMapper.countForAdmin(null, null, true, null, null);
        long worldActive = worldTotal - worldDeleted;
        Map<String, Object> worldStats = new HashMap<>();
        worldStats.put("total", worldTotal);
        worldStats.put("active", worldActive);
        worldStats.put("deleted", worldDeleted);
        stats.put("world", worldStats);

        // 私聊统计
        long privateTotal = socialMapper.countChatMessageForAdmin(null, null, null, null, null, null);
        long privateDeleted = socialMapper.countChatMessageForAdmin(null, null, null, true, null, null);
        long privateActive = privateTotal - privateDeleted;
        Map<String, Object> privateStats = new HashMap<>();
        privateStats.put("total", privateTotal);
        privateStats.put("active", privateActive);
        privateStats.put("deleted", privateDeleted);
        stats.put("private", privateStats);

        // 群聊统计
        long groupTotal = groupMessageMapper.countForAdmin(null, null, null, null, null, null);
        long groupDeleted = groupMessageMapper.countForAdmin(null, null, null, true, null, null);
        long groupActive = groupTotal - groupDeleted;
        Map<String, Object> groupStats = new HashMap<>();
        groupStats.put("total", groupTotal);
        groupStats.put("active", groupActive);
        groupStats.put("deleted", groupDeleted);
        stats.put("group", groupStats);

        return stats;
    }
}
