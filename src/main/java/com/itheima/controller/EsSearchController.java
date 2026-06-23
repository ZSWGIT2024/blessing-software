package com.itheima.controller;

import com.itheima.document.GroupDocument;
import com.itheima.document.MediaDocument;
import com.itheima.document.UserDocument;
import com.itheima.dto.EsSearchResult;
import com.itheima.pojo.Result;
import com.itheima.service.GroupSearchService;
import com.itheima.service.MediaSearchService;
import com.itheima.service.UserSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * ES 搜索统一控制器
 * <p>
 * 所有 ES 搜索接口集中在此，与原有 MySQL 搜索接口并存。
 * 前端可渐进迁移，原有接口不受影响。
 * </p>
 */
@Slf4j
@RestController
@RequestMapping("/api/es")
@Validated
@RequiredArgsConstructor
public class EsSearchController {

    private final MediaSearchService mediaSearchService;
    private final UserSearchService userSearchService;
    private final GroupSearchService groupSearchService;

    // ==================== 媒体作品搜索 ====================

    /**
     * 搜索媒体作品（AI作品 + 用户上传，通过 mediaSource 区分）
     *
     * @param keyword     搜索关键词
     * @param mediaSource "user_media"(AI) / "submit_media"(用户上传) / 不传=全部
     * @param mediaType   "image" / "video"
     * @param category    分类筛选
     * @param pageNum     页码，默认 1
     * @param pageSize    每页大小，默认 20
     * @param orderBy     排序: score(相关性) / uploadTime / viewCount / likeCount
     */
    @GetMapping("/media/search")
    public Result<EsSearchResult<MediaDocument>> searchMedia(
            @RequestParam String keyword,
            @RequestParam(required = false) String mediaSource,
            @RequestParam(required = false) String mediaType,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean isPublic,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(defaultValue = "score") String orderBy,
            @RequestParam(required = false) String firstLetter) {

        // 首字母查询不需要 keyword
        boolean hasFirstLetter = firstLetter != null && !firstLetter.isEmpty();
        if ((keyword == null || keyword.trim().isEmpty()) && !hasFirstLetter) {
            return Result.error("搜索关键词不能为空");
        }

        EsSearchResult<MediaDocument> result = mediaSearchService.search(
                keyword != null ? keyword.trim() : "",
                mediaSource, mediaType, category,
                status, isPublic, orderBy, pageNum, pageSize,
                firstLetter);

        log.info("ES 媒体搜索: keyword={}, firstLetter={}, source={}, 命中={}",
                keyword, firstLetter, mediaSource, result.getTotalHits());
        return Result.success(result);
    }

    // ==================== 搜索建议 ====================

    /**
     * 搜索自动补全建议（prefix 匹配 filename + 模糊匹配 description/category）
     *
     * @param keyword     当前输入的关键词
     * @param mediaSource "user_media"(AI) / "submit_media"(用户上传) / 不传=全部
     * @param limit       返回建议条数，默认 8
     */
    @GetMapping("/media/suggest")
    public Result<List<String>> suggestMedia(
            @RequestParam String keyword,
            @RequestParam(required = false) String mediaSource,
            @RequestParam(defaultValue = "8") int limit) {

        if (keyword == null || keyword.trim().isEmpty()) {
            return Result.success(List.of());
        }
        // 至少 2 个字符才开始建议，避免单字符前缀匹配返回过多结果
        String kw = keyword.trim();
        if (kw.length() < 2) {
            return Result.success(List.of());
        }

        List<String> suggestions = mediaSearchService.suggest(kw, mediaSource, limit);
        return Result.success(suggestions);
    }

    // ==================== 用户搜索 ====================

    /**
     * 搜索用户（管理员 + 社交搜索共用）
     *
     * @param keyword  搜索关键词（匹配 username / nickname / phone / email）
     * @param status   状态筛选（管理员用）
     * @param vipType  VIP 类型筛选（管理员用）
     * @param minLevel 最低等级（管理员用）
     * @param maxLevel 最高等级（管理员用）
     */
    @GetMapping("/user/search")
    public Result<EsSearchResult<UserDocument>> searchUser(
            @RequestParam String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer vipType,
            @RequestParam(required = false) Integer minLevel,
            @RequestParam(required = false) Integer maxLevel,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {

        if (keyword == null || keyword.trim().isEmpty()) {
            return Result.error("搜索关键词不能为空");
        }

        EsSearchResult<UserDocument> result = userSearchService.search(
                keyword.trim(), status, vipType, minLevel, maxLevel, pageNum, pageSize);

        log.info("ES 用户搜索: keyword={}, 命中={}", keyword, result.getTotalHits());
        return Result.success(result);
    }

    // ==================== 群聊搜索 ====================

    /**
     * 搜索群聊
     */
    @GetMapping("/group/search")
    public Result<EsSearchResult<GroupDocument>> searchGroup(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {

        if (keyword == null || keyword.trim().isEmpty()) {
            return Result.error("搜索关键词不能为空");
        }

        EsSearchResult<GroupDocument> result = groupSearchService.search(
                keyword.trim(), pageNum, pageSize);

        log.info("ES 群聊搜索: keyword={}, 命中={}", keyword, result.getTotalHits());
        return Result.success(result);
    }
}
