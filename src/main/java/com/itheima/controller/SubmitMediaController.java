package com.itheima.controller;


import com.itheima.annotation.Log;
import com.itheima.annotation.LogType;
import com.itheima.dto.MediaQueryDTO;
import com.itheima.dto.MediaUpdateDTO;
import com.itheima.dto.MediaUploadDTO;
import com.itheima.dto.SubmitBatchRequest;
import com.itheima.pojo.PageBean;
import com.itheima.pojo.Result;
import com.itheima.pojo.UserMedia;
import com.itheima.service.FavoriteService;
import com.itheima.service.SubmitMediaService;
import com.itheima.utils.IpUtil;
import com.itheima.vo.MediaVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/submit")
@Validated
@Slf4j
@RequiredArgsConstructor
public class SubmitMediaController {

    private final SubmitMediaService submitMediaService;
    private final FavoriteService favoriteService;

    @Log(module = "投稿管理", operation = "批量提交媒体文件", type = LogType.UPLOAD)
    @PostMapping("/batch")
    public Result<List<MediaVO>> batchSubmit(@RequestBody SubmitBatchRequest request,
                                              HttpServletRequest httpRequest) {
        String clientIp = IpUtil.getClientIp(httpRequest);
        request.setUploadIp(clientIp);
        Integer userId = Integer.valueOf(
                String.valueOf(com.itheima.utils.ThreadLocalUtil.get().get("id")));
        List<MediaVO> vos = submitMediaService.batchSubmit(userId, request);
        return Result.success(vos);
    }

    @Log(module = "投稿管理", operation = "批量上传媒体文件", type = LogType.UPLOAD)
    @PostMapping("/batch-upload")
    public Result<List<MediaVO>> batchUpload(@Valid @ModelAttribute MediaUploadDTO dto,
                                             HttpServletRequest request) {
        String clientIp = IpUtil.getClientIp(request);
        dto.setUploadIp(clientIp);
        List<MediaVO> vos = submitMediaService.batchUpload(dto);
        return Result.success(vos);
    }

    @GetMapping("/submitList")
    public Result<PageBean<MediaVO>> getSubmitList(@Valid MediaQueryDTO queryDTO) {
        PageBean<MediaVO> result = submitMediaService.querySubmitList(queryDTO);
        return Result.success(result);
    }

    @GetMapping("/user/{userId}/submitList")
    public Result<PageBean<MediaVO>> getSubmitByUserAndStatus(
            @PathVariable("userId") @NotNull(message = "用户ID不能为空") Integer userId,
            @RequestParam("status") @NotBlank(message = "状态不能为空") String status,
            @RequestParam(required = false, value = "mediaType") String mediaType,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize) {

        if (!"active".equals(status) && !"pending".equals(status) && !"hidden".equals(status)) {
            return Result.error("状态参数必须是 active,pending或hidden");
        }

        MediaQueryDTO queryDTO = new MediaQueryDTO();
        queryDTO.setUserId(userId);
        queryDTO.setStatus(status);
        queryDTO.setMediaType(mediaType);
        queryDTO.setPageNum(pageNum);
        queryDTO.setPageSize(pageSize);

        PageBean<MediaVO> result = submitMediaService.querySubmitByUserAndStatus(queryDTO);
        return Result.success(result);
    }

    @GetMapping("/user/{userId}/all-status")
    public Result<PageBean<MediaVO>> getAllStatusSubmitByUser(
            @PathVariable("userId") @NotNull(message = "用户ID不能为空") Integer userId,
            @RequestParam(required = false, value = "mediaType") String mediaType,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize) {

        MediaQueryDTO queryDTO = new MediaQueryDTO();
        queryDTO.setUserId(userId);
        queryDTO.setMediaType(mediaType);
        queryDTO.setStatus(null);
        queryDTO.setPageNum(pageNum);
        queryDTO.setPageSize(pageSize);

        PageBean<MediaVO> result = submitMediaService.queryAllStatusSubmitByUser(queryDTO);
        return Result.success(result);
    }

    @GetMapping("/user/{userId}/recent")
    public Result<List<UserMedia>> getRecentMedia(
            @PathVariable("userId") Integer userId,
            @RequestParam(required = false, defaultValue = "20", value = "limit") Integer limit) {
        limit = Math.min(limit, 100);
        return Result.success(submitMediaService.getRecentMedia(userId, limit));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteMedia(@PathVariable("id") Integer id,
                                    @RequestParam("userId") Integer userId) {
        boolean success = submitMediaService.deleteMedia(id, userId);
        return success ? Result.success() : Result.error("删除失败");
    }

    @PutMapping("/{id}")
    public Result<MediaVO> updateMedia(@PathVariable("id") Integer id,
                                       @RequestBody MediaUpdateDTO updateDTO) {
        MediaVO vo = submitMediaService.updateMedia(id, updateDTO);
        return Result.success(vo);
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable("id") Integer id, @RequestParam("status") String status) {
        boolean success = submitMediaService.updateStatus(id, status);
        return success ? Result.success() : Result.error("修改状态失败");
    }

    @PutMapping("/batch-status")
    public Result<Void> batchUpdateStatus(
            @RequestParam("status") String status,
            @RequestParam(name = "tags", required = false) String tags,
            @RequestBody List<Integer> ids) {
        boolean success = submitMediaService.batchUpdateStatus(ids, status, tags);
        return success ? Result.success() : Result.error("批量修改状态失败");
    }

    @PostMapping("/like/{id}")
    public Result<Void> toggleLike(@PathVariable("id") Integer id,
                                   @RequestParam("userId") Integer userId) {
        boolean success = submitMediaService.toggleLike(id, userId);
        return success ? Result.success() : Result.error("操作失败");
    }

    @PostMapping("/favorite/{id}")
    public Result<com.itheima.pojo.Favorite> toggleFavorite(@PathVariable("id") Integer mediaId,
                                                             @RequestBody Map<String, Object> body) {
        Integer folderId = body.get("folderId") != null
                ? ((Number) body.get("folderId")).intValue() : null;
        com.itheima.pojo.Favorite favorite = favoriteService.toggleFavorite(mediaId, folderId, "submit_media");
        return Result.success(favorite);
    }

    @PostMapping("/{id}/view")
    public Result<Void> incrementViewCount(@PathVariable("id") Integer id) {
        submitMediaService.incrementViewCount(id);
        return Result.success();
    }

    @GetMapping("/{id}/like-status")
    public Result<java.util.Map<String, Boolean>> checkLikeStatus(@PathVariable("id") Integer id,
                                                                   @RequestParam("userId") Integer userId) {
        boolean liked = submitMediaService.checkLikeStatus(id, userId);
        return Result.success(java.util.Map.of("liked", liked));
    }
}
