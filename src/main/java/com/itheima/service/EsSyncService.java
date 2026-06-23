package com.itheima.service;

import com.itheima.document.GroupDocument;
import com.itheima.document.MediaDocument;
import com.itheima.document.UserDocument;
import com.itheima.es.GroupDocumentRepository;
import com.itheima.es.MediaDocumentRepository;
import com.itheima.es.UserDocumentRepository;
import com.itheima.mapper.ChatGroupMapper;
import com.itheima.mapper.MediaMapper;
import com.itheima.mapper.SubmitMediaMapper;
import com.itheima.mapper.UserMapper;
import com.itheima.pojo.ChatGroup;
import com.itheima.pojo.User;
import com.itheima.pojo.UserMedia;
import com.itheima.utils.PinyinUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import org.springframework.data.elasticsearch.core.ElasticsearchOperations;

import java.util.*;
import java.util.stream.Collectors;

/**
 * ES 数据同步服务
 * <p>
 * 应用启动后自动将 MySQL 数据全量同步到 ES，
 * 并提供增量同步方法供业务层调用。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EsSyncService {

    private final MediaMapper mediaMapper;
    private final SubmitMediaMapper submitMediaMapper;
    private final UserMapper userMapper;
    private final ChatGroupMapper groupMapper;

    private final MediaDocumentRepository mediaDocRepo;
    private final UserDocumentRepository userDocRepo;
    private final GroupDocumentRepository groupDocRepo;

    private final ElasticsearchOperations esOps;

    /**
     * 应用启动完成后自动全量同步
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        new Thread(this::syncAll, "es-sync").start();
    }

    /**
     * 全量同步所有索引
     */
    public void syncAll() {
        log.info("===== ES 全量同步开始 =====");
        try {
            // 刷新索引 mapping（新增字段如 titleFirstLetter 需要同步到 ES）
            refreshMappings();
            syncAllMedia();
            syncAllUsers();
            syncAllGroups();
            log.info("===== ES 全量同步完成 =====");
        } catch (Exception e) {
            log.error("ES 全量同步失败", e);
        }
    }

    /** 删除旧索引并重建，确保新增字段 mapping 生效 */
    private void refreshMappings() {
        try {
            var idxOps = esOps.indexOps(MediaDocument.class);
            if (idxOps.exists()) {
                idxOps.delete();
                log.info("已删除旧的 media_index");
            }
            idxOps.create();
            idxOps.putMapping(idxOps.createMapping(MediaDocument.class));
            log.info("media_index 已重建（含 titleFirstLetter 等新字段）");
        } catch (Exception e) {
            log.warn("media_index 重建失败: {}", e.getMessage());
        }
        try {
            var idxOps = esOps.indexOps(UserDocument.class);
            if (!idxOps.exists()) idxOps.create();
        } catch (Exception ignored) {}
        try {
            var idxOps = esOps.indexOps(GroupDocument.class);
            if (!idxOps.exists()) idxOps.create();
        } catch (Exception ignored) {}
    }

    // ==================== 媒体同步 ====================

    private void syncAllMedia() {
        // 预加载所有用户 username 映射
        Map<Integer, String> userMap = buildUsernameMap();

        log.info("同步 user_media 到 ES...");
        try {
            List<UserMedia> aiMedia = fetchAllMedia(mediaMapper);
            List<MediaDocument> docs = new ArrayList<>();
            for (UserMedia m : aiMedia) {
                docs.add(toMediaDoc(m, "user_media", userMap.get(m.getUserId())));
            }
            mediaDocRepo.saveAll(docs);
            log.info("user_media 同步完成: {} 条", docs.size());
        } catch (Exception e) {
            log.error("user_media 同步失败", e);
        }

        log.info("同步 submit_media 到 ES...");
        try {
            List<UserMedia> submitMedia = fetchAllSubmitMedia(submitMediaMapper);
            List<MediaDocument> docs = new ArrayList<>();
            for (UserMedia m : submitMedia) {
                docs.add(toMediaDoc(m, "submit_media", userMap.get(m.getUserId())));
            }
            mediaDocRepo.saveAll(docs);
            log.info("submit_media 同步完成: {} 条", docs.size());
        } catch (Exception e) {
            log.error("submit_media 同步失败", e);
        }
    }

    private Map<Integer, String> buildUsernameMap() {
        return fetchAllUsers().stream()
                .collect(Collectors.toMap(User::getId, u -> u.getUsername() != null ? u.getUsername() : "未知用户",
                        (a, b) -> a));
    }

    private List<UserMedia> fetchAllMedia(MediaMapper mapper) {
        var dto = new com.itheima.dto.MediaQueryDTO();
        dto.setPageNum(1);
        dto.setPageSize(10000);
        dto.setStatus("active");
        return mapper.selectByCondition(dto);
    }

    private List<UserMedia> fetchAllSubmitMedia(SubmitMediaMapper mapper) {
        var dto = new com.itheima.dto.MediaQueryDTO();
        dto.setPageNum(1);
        dto.setPageSize(10000);
        dto.setStatus("active");
        return mapper.selectByCondition(dto);
    }

    /** 增量：保存/更新单个媒体文档到 ES */
    public void syncMedia(UserMedia media, String mediaSource) {
        try {
            String username = null;
            if (media.getUserId() != null) {
                User user = userMapper.findUserById(media.getUserId());
                if (user != null) username = user.getUsername();
            }
            mediaDocRepo.save(toMediaDoc(media, mediaSource, username));
        } catch (Exception e) {
            log.error("ES 同步媒体失败: id={}", media.getId(), e);
        }
    }

    /** 增量：从 ES 删除单个媒体文档 */
    public void deleteMedia(String docId) {
        try {
            mediaDocRepo.deleteById(docId);
        } catch (Exception e) {
            log.error("ES 删除媒体失败: id={}", docId, e);
        }
    }

    private MediaDocument toMediaDoc(UserMedia m, String mediaSource, String username) {
        return MediaDocument.builder()
                .id(mediaSource + "_" + m.getId())
                .userId(m.getUserId())
                .username(username != null ? username : "未知用户")
                .titleFirstLetter(PinyinUtil.getFirstLetter(m.getFilename()))
                .mediaType(m.getMediaType())
                .filename(m.getFilename())
                .description(m.getDescription())
                .category(m.getCategory())
                .mediaSource(mediaSource)
                .status(m.getStatus())
                .isPublic(m.getIsPublic())
                .viewCount(m.getViewCount())
                .likeCount(m.getLikeCount())
                .tags(m.getTags())
                .thumbnailPath(m.getThumbnailPath())
                .filePath(m.getFilePath())
                .uploadTime(m.getUploadTime())
                .width(m.getWidth())
                .height(m.getHeight())
                .build();
    }

    // ==================== 用户同步 ====================

    private void syncAllUsers() {
        log.info("同步 user 到 ES...");
        try {
            List<User> users = fetchAllUsers();
            List<UserDocument> docs = new ArrayList<>();
            for (User u : users) {
                docs.add(toUserDoc(u));
            }
            userDocRepo.saveAll(docs);
            log.info("user 同步完成: {} 条", docs.size());
        } catch (Exception e) {
            log.error("user 同步失败", e);
        }
    }

    private List<User> fetchAllUsers() {
        return userMapper.findAllForEsSync();
    }

    /** 增量：保存/更新单个用户文档到 ES */
    public void syncUser(User user) {
        try {
            userDocRepo.save(toUserDoc(user));
        } catch (Exception e) {
            log.error("ES 同步用户失败: id={}", user.getId(), e);
        }
    }

    /** 增量：从 ES 删除单个用户文档 */
    public void deleteUser(Integer userId) {
        try {
            userDocRepo.deleteById(userId);
        } catch (Exception e) {
            log.error("ES 删除用户失败: id={}", userId, e);
        }
    }

    private UserDocument toUserDoc(User u) {
        return UserDocument.builder()
                .id(u.getId())
                .username(u.getUsername())
                .nickname(u.getNickname())
                .phone(u.getPhone())
                .email(u.getEmail())
                .status(u.getStatus())
                .level(u.getLevel())
                .vipType(u.getVipType())
                .avatar(u.getAvatar())
                .createTime(u.getCreateTime())
                .build();
    }

    // ==================== 群聊同步 ====================

    private void syncAllGroups() {
        log.info("同步 chat_group 到 ES...");
        try {
            List<ChatGroup> groups = fetchAllGroups();
            List<GroupDocument> docs = new ArrayList<>();
            for (ChatGroup g : groups) {
                docs.add(toGroupDoc(g));
            }
            groupDocRepo.saveAll(docs);
            log.info("chat_group 同步完成: {} 条", docs.size());
        } catch (Exception e) {
            log.error("chat_group 同步失败", e);
        }
    }

    private List<ChatGroup> fetchAllGroups() {
        // 使用 searchGroups 获取所有群（空字符串匹配所有）
        return groupMapper.searchGroups("");
    }

    /** 增量：保存/更新单个群聊文档到 ES */
    public void syncGroup(ChatGroup group) {
        try {
            groupDocRepo.save(toGroupDoc(group));
        } catch (Exception e) {
            log.error("ES 同步群聊失败: id={}", group.getId(), e);
        }
    }

    /** 增量：从 ES 删除单个群聊文档 */
    public void deleteGroup(Long groupId) {
        try {
            groupDocRepo.deleteById(groupId);
        } catch (Exception e) {
            log.error("ES 删除群聊失败: id={}", groupId, e);
        }
    }

    private GroupDocument toGroupDoc(ChatGroup g) {
        return GroupDocument.builder()
                .id(g.getId())
                .groupId(g.getGroupId())
                .name(g.getName())
                .description(g.getDescription())
                .joinPermission(g.getJoinPermission())
                .ownerId(g.getOwnerId())
                .currentMembers(g.getCurrentMembers())
                .maxMembers(g.getMaxMembers())
                .isDissolved(g.getIsDissolved())
                .avatar(g.getAvatar())
                .createTime(g.getCreateTime())
                .build();
    }
}
