package com.itheima.controller;

import com.itheima.annotation.RateLimit;
import com.itheima.mapper.FavoriteMapper;
import com.itheima.pojo.Favorite;
import com.itheima.pojo.FavoriteFolder;
import com.itheima.pojo.PageBean;
import com.itheima.pojo.Result;
import com.itheima.service.FavoriteService;
import com.itheima.utils.ThreadLocalUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/favorite")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;
    private final FavoriteMapper favoriteMapper;

    // ==================== Folder Endpoints ====================

    @PostMapping("/folder")
    public Result<FavoriteFolder> createFolder(@RequestBody Map<String, Object> body) {
        try {
            String folderName = (String) body.get("folderName");
            if (folderName == null) {
                folderName = (String) body.get("name"); // 兼容前端旧参数名
            }
            String description = (String) body.get("description");
            Boolean isPrivate = body.get("isPrivate") instanceof Boolean b ? b : null;
            Integer sortOrder = body.get("sortOrder") != null ? ((Number) body.get("sortOrder")).intValue() : null;

            FavoriteFolder folder = favoriteService.createFolder(folderName, description, isPrivate, sortOrder);
            return Result.success(folder);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/folder/{id}")
    public Result<FavoriteFolder> updateFolder(@PathVariable("id") Integer id,
                                               @RequestBody Map<String, Object> body) {
        try {
            String folderName = (String) body.get("folderName");
            if (folderName == null) {
                folderName = (String) body.get("name");
            }
            String description = (String) body.get("description");
            Boolean isPrivate = body.get("isPrivate") instanceof Boolean b ? b : null;
            Integer sortOrder = body.get("sortOrder") != null ? ((Number) body.get("sortOrder")).intValue() : null;

            FavoriteFolder folder = favoriteService.updateFolder(id, folderName, description, isPrivate, sortOrder);
            return Result.success(folder);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/folder/{id}")
    public Result<Void> deleteFolder(@PathVariable("id") Integer id) {
        try {
            favoriteService.deleteFolder(id);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/folders")
    public Result<List<FavoriteFolder>> listFolders() {
        try {
            List<FavoriteFolder> folders = favoriteService.listFolders();
            return Result.success(folders);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    // ==================== Favorite Endpoints ====================

    @PostMapping("/toggle")
    @RateLimit(key = "favorite", limit = 30, windowSeconds = 60, message = "收藏操作过于频繁，请稍后再试")
    public Result<Favorite> toggleFavorite(@RequestBody Map<String, Object> body) {
        try {
            Integer mediaId = body.get("mediaId") != null ? ((Number) body.get("mediaId")).intValue() : null;
            Integer folderId = body.get("folderId") != null ? ((Number) body.get("folderId")).intValue() : null;
            String mediaSource = body.get("mediaSource") != null ? (String) body.get("mediaSource") : "user_media";

            if (mediaId == null) {
                return Result.error("mediaId不能为空");
            }

            Favorite favorite = favoriteService.toggleFavorite(mediaId, folderId, mediaSource);
            return Result.success(favorite);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check")
    public Result<java.util.Map<String, Object>> checkFavorite(@RequestParam("mediaId") Integer mediaId,
                                                                @RequestParam(value = "mediaSource", defaultValue = "user_media") String mediaSource) {
        try {
            Favorite favorite = favoriteService.checkFavorite(mediaId, mediaSource);
            java.util.Map<String, Object> result = new java.util.HashMap<>();
            if (favorite != null) {
                result.put("favorited", true);
                result.put("favoriteId", favorite.getId());
                result.put("folderId", favorite.getFolderId());
            } else {
                result.put("favorited", false);
                result.put("favoriteId", null);
                result.put("folderId", null);
            }
            return Result.success(result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<PageBean<Favorite>> listFavorites(
            @RequestParam(value = "folderId", required = false) Integer folderId,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize) {
        try {
            PageBean<Favorite> result = favoriteService.listFavorites(folderId, pageNum, pageSize);
            return Result.success(result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/media-ids")
    public Result<List<String>> getFavoriteMediaIds() {
        try {
            List<String> mediaIds = favoriteService.getFavoriteMediaIds();
            return Result.success(mediaIds);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/move")
    public Result<Void> moveToFolder(@PathVariable("id") Integer id,
                                     @RequestBody Map<String, Object> body) {
        try {
            Integer folderId = body.get("folderId") != null ? ((Number) body.get("folderId")).intValue() : null;
            favoriteService.moveToFolder(id, folderId);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/remove-folder")
    public Result<Void> removeFromFolder(@PathVariable("id") Integer id) {
        try {
            favoriteService.removeFromFolder(id);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteFavorite(@PathVariable("id") Integer id) {
        try {
            favoriteService.deleteFavorite(id);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/batch-move")
    public Result<Void> batchMoveToFolder(@RequestBody Map<String, Object> body) {
        try {
            @SuppressWarnings("unchecked")
            List<Integer> ids = (List<Integer>) body.get("ids");
            Integer folderId = body.get("folderId") != null ? ((Number) body.get("folderId")).intValue() : null;

            if (ids == null || ids.isEmpty()) {
                return Result.error("ids不能为空");
            }

            favoriteService.batchMoveToFolder(ids, folderId);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/batch-remove-folder")
    public Result<Void> batchRemoveFromFolder(@RequestBody Map<String, Object> body) {
        try {
            @SuppressWarnings("unchecked")
            List<Integer> ids = (List<Integer>) body.get("ids");

            if (ids == null || ids.isEmpty()) {
                return Result.error("ids不能为空");
            }

            favoriteService.batchRemoveFromFolder(ids);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /** 收藏聊天中的图片/视频资源 */
    @PostMapping("/chat-resource")
    public Result<Map<String, Object>> toggleChatResource(@RequestBody Map<String, Object> body) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");
        String imageUrl = (String) body.get("imageUrl");
        String mediaSource = body.get("mediaSource") != null ? (String) body.get("mediaSource") : "public_source";
        String tags = body.get("tags") != null ? (String) body.get("tags") : "chat_resource";
        String remark = body.get("remark") != null ? (String) body.get("remark") : "聊天资源收藏文件";

        if (imageUrl == null || imageUrl.isBlank()) return Result.error("资源URL不能为空");

        try {
            // 检查是否已收藏（通过URL去重）
            Favorite existing = favoriteMapper.selectChatFavoriteByUrl(userId, imageUrl);
            if (existing != null) {
                favoriteMapper.deleteChatFavorite(userId, imageUrl);
                Map<String, Object> result = Map.of("favorited", false, "msg", "已取消收藏");
                return Result.success(result);
            }

            Favorite f = new Favorite();
            f.setUserId(userId);
            f.setMediaId(Math.abs(UUID.randomUUID().hashCode()));
            f.setMediaSource("public_source");
            f.setTags("chat_resource");
            f.setImageUrl(imageUrl);
            f.setRemark(remark);
            f.setCreateTime(LocalDateTime.now());
            favoriteMapper.insertChatFavorite(f);

            Map<String, Object> result = Map.of("favorited", true, "msg", "收藏成功", "id", f.getId());
            return Result.success(result);
        } catch (Exception e) {
            log.error("聊天资源收藏失败", e);
            return Result.error("操作失败");
        }
    }

    @PostMapping("/batch-delete")
    public Result<Void> batchDeleteFavorites(@RequestBody Map<String, Object> body) {
        try {
            @SuppressWarnings("unchecked")
            List<Integer> ids = (List<Integer>) body.get("ids");

            if (ids == null || ids.isEmpty()) {
                return Result.error("ids不能为空");
            }

            favoriteService.batchDeleteFavorites(ids);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
