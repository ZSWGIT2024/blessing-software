package com.itheima.controller;

import com.itheima.annotation.Log;
import com.itheima.annotation.LogType;
import com.itheima.dto.MediaQueryDTO;
import com.itheima.dto.MediaUpdateDTO;
import com.itheima.dto.MediaUploadDTO;
import com.itheima.dto.SubmitBatchRequest;
import com.itheima.pojo.UserMedia;
import com.itheima.utils.IpUtil;
import com.itheima.utils.ThreadLocalUtil;
import com.itheima.vo.MediaVO;
import com.itheima.pojo.PageBean;
import com.itheima.service.MediaService;
import com.itheima.pojo.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/media")
@RequiredArgsConstructor
public class MediaController {

    private final MediaService mediaService;

    @Log(module = "AI作品管理", operation = "批量提交AI作品", type = LogType.UPLOAD)
    @PostMapping("/batch")
    public Result<List<MediaVO>> batchSubmit(@RequestBody SubmitBatchRequest request,
                                              HttpServletRequest httpRequest) {
        String clientIp = IpUtil.getClientIp(httpRequest);
        request.setUploadIp(clientIp);
        Integer userId = (Integer) ThreadLocalUtil.get().get("id");
        List<MediaVO> vos = mediaService.batchSubmit(userId, request);
        return Result.success(vos);
    }

    @Log(module = "AI作品管理", operation = "批量上传AI作品文件", type = LogType.UPLOAD)
    @PostMapping("/batch-upload")
    public Result<List<MediaVO>> batchUpload(@Valid @ModelAttribute MediaUploadDTO dto,
                                             HttpServletRequest request) {
        String clientIp = IpUtil.getClientIp(request);
        dto.setUploadIp(clientIp);
        List<MediaVO> vos = mediaService.batchUpload(dto);
        return Result.success(vos);
    }

    @GetMapping("/list")
    public Result<PageBean<MediaVO>> getMediaList(@Valid MediaQueryDTO queryDTO) {
        PageBean<MediaVO> result = mediaService.queryMediaList(queryDTO);
        return Result.success(result);
    }

    @GetMapping("/user/{userId}/mediaList")
    public Result<PageBean<MediaVO>> getMediaByUserAndStatus(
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

        PageBean<MediaVO> result = mediaService.queryMediaByUserAndStatus(queryDTO);
        return Result.success(result);
    }

    @GetMapping("/user/{userId}/all-status")
    public Result<PageBean<MediaVO>> getAllStatusMediaByUser(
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

        PageBean<MediaVO> result = mediaService.queryAllStatusMediaByUser(queryDTO);
        return Result.success(result);
    }

    @GetMapping("/detail/{id}")
    public Result<MediaVO> getDetail(@PathVariable("id") Integer id,
                                     @RequestParam("userId") Integer userId) {
        MediaVO vo = mediaService.getMediaDetail(id, userId);
        return Result.success(vo);
    }

    @GetMapping("/user/{userId}/recent")
    public Result<List<UserMedia>> getRecentMedia(
            @PathVariable("userId") Integer userId,
            @RequestParam(required = false, defaultValue = "20", value = "limit") Integer limit) {
        limit = Math.min(limit, 100);
        return Result.success(mediaService.getRecentMedia(userId, limit));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteMedia(@PathVariable("id") Integer id,
                                    @RequestParam("userId") Integer userId) {
        boolean success = mediaService.deleteMedia(id, userId);
        return success ? Result.success() : Result.error("删除失败");
    }

    @PutMapping("/{id}")
    public Result<MediaVO> updateMedia(@PathVariable("id") Integer id,
                                       @RequestBody MediaUpdateDTO updateDTO) {
        MediaVO vo = mediaService.updateMedia(id, updateDTO);
        return Result.success(vo);
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable("id") Integer id, @RequestParam("status") String status) {
        boolean success = mediaService.updateStatus(id, status);
        return success ? Result.success() : Result.error("修改状态失败");
    }

    @PutMapping("/batch-status")
    public Result<Void> batchUpdateStatus(
            @RequestParam("status") String status,
            @RequestParam(name = "tags", required = false) String tags,
            @RequestBody List<Integer> ids) {
        boolean success = mediaService.batchUpdateStatus(ids, status, tags);
        return success ? Result.success() : Result.error("批量修改状态失败");
    }

    @PostMapping("/like/{id}")
    public Result<Void> toggleLike(@PathVariable("id") Integer id,
                                   @RequestParam("userId") Integer userId) {
        boolean success = mediaService.toggleLike(id, userId);
        return success ? Result.success() : Result.error("操作失败");
    }

    @PostMapping("/{id}/view")
    public Result<Void> incrementViewCount(@PathVariable("id") Integer id) {
        mediaService.incrementViewCount(id);
        return Result.success();
    }

    @GetMapping("/{id}/like-status")
    public Result<java.util.Map<String, Boolean>> checkLikeStatus(@PathVariable("id") Integer id,
                                                                   @RequestParam("userId") Integer userId) {
        boolean liked = mediaService.checkLikeStatus(id, userId);
        return Result.success(java.util.Map.of("liked", liked));
    }

    @GetMapping("/stats")
    public Result<Object> getStats(@RequestParam("userId") Integer userId) {
        Long total = mediaService.getTotalCount(userId);
        Long images = mediaService.getImageCount(userId);
        Long videos = mediaService.getVideoCount(userId);

        return Result.success(new Object() {
            public final Long totalCount = total;
            public final Long imageCount = images;
            public final Long videoCount = videos;
            public final Long otherCount = total - images - videos;
        });
    }
}
