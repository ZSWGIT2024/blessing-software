package com.itheima.service;

import com.itheima.pojo.PageBean;
import java.util.Map;

public interface AdminChatService {

    PageBean<?> getWorldMessages(int page, int size, Map<String, Object> filters);

    PageBean<?> getPrivateMessages(int page, int size, Map<String, Object> filters);

    PageBean<?> getGroupMessages(int page, int size, Map<String, Object> filters);

    boolean softDeleteWorldMessage(String messageId);

    boolean softDeletePrivateMessage(String messageId);

    boolean softDeleteGroupMessage(String messageId);

    Map<String, Object> getChatStatistics();
}
