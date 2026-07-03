package com.itheima.controller;

import com.itheima.annotation.RequireAdmin;
import com.itheima.dto.GroupInfoDTO;
import com.itheima.dto.UpdateGroupDTO;
import com.itheima.pojo.Result;
import com.itheima.service.GroupChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 管理员群组管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/admin/group")
@Validated
@RequiredArgsConstructor
public class AdminGroupController {

    private final GroupChatService groupChatService;

    /**
     * 获取群组列表（含已解散）
     */
    @RequireAdmin
    @GetMapping("/list")
    public Result<Map<String, Object>> getGroupList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String joinPermission) {
        return groupChatService.getAdminGroupList(page, size, keyword, status, joinPermission);
    }

    /**
     * 获取群组详情
     */
    @RequireAdmin
    @GetMapping("/detail/{groupId}")
    public Result<GroupInfoDTO> getGroupDetail(@PathVariable String groupId) {
        return groupChatService.getAdminGroupInfo(groupId);
    }

    /**
     * 编辑群组信息
     */
    @RequireAdmin
    @PutMapping("/{groupId}")
    public Result<GroupInfoDTO> updateGroup(@PathVariable String groupId, @RequestBody UpdateGroupDTO dto) {
        return groupChatService.adminUpdateGroup(groupId, dto);
    }

    /**
     * 解散群组
     */
    @RequireAdmin
    @DeleteMapping("/{groupId}")
    public Result<?> dissolveGroup(@PathVariable String groupId) {
        return groupChatService.adminDissolveGroup(groupId);
    }

    /**
     * 恢复已解散的群组
     */
    @RequireAdmin
    @PutMapping("/{groupId}/restore")
    public Result<?> restoreGroup(@PathVariable String groupId) {
        return groupChatService.adminRestoreGroup(groupId);
    }

    /**
     * 永久删除群组（同时删除所有成员记录）
     */
    @RequireAdmin
    @DeleteMapping("/{groupId}/permanent")
    public Result<?> deleteGroupPermanent(@PathVariable String groupId) {
        return groupChatService.adminDeleteGroupPermanent(groupId);
    }
}
