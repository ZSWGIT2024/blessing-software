package com.itheima.controller;

import com.aliyun.oss.common.utils.DateUtil;
import com.aliyun.oss.model.PartETag;
import com.itheima.config.OssProperties;
import com.itheima.pojo.Result;
import com.itheima.service.impl.OssUploadService;
import com.itheima.utils.ThreadLocalUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 分片上传控制器
 * <p>
 * 提供前端分片上传 REST API：
 * check → init → chunk (×N) → complete（大文件）
 * 或直接 POST /oss/upload/direct（小文件 <5MB）
 * </p>
 */
@Slf4j
@RestController
@RequestMapping("/oss/upload")
@RequiredArgsConstructor
public class ChunkUploadController {

    private final OssUploadService ossUploadService;
    private final OssProperties ossProperties;
    private final com.itheima.service.DailyUploadService dailyUploadService;

    /** 获取当天上传信息 */
    @GetMapping("/daily-info")
    public Result<Map<String, Object>> getDailyUploadInfo() {
        Integer userId = getUserId();
        int used = dailyUploadService.getTodayUploadCount(userId);
        Map<String, Object> data = new HashMap<>();
        data.put("todayUsed", used);
        return Result.success(data);
    }

    /** 获取当前用户ID */
    private Integer getUserId() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        return (Integer) claims.get("id");
    }

    /**
     * MD5秒传检查
     * POST /api/oss/upload/check
     * Body: { md5, fileName, fileSize }
     * @return { exists, fileUrl, objectName } — exists=true 表示秒传可用
     */
    @PostMapping("/check")
    public Result<Map<String, Object>> checkMd5(@RequestBody Map<String, Object> params) {
        String md5 = (String) params.get("md5");
        if (md5 == null || md5.isEmpty()) {
            return Result.error("MD5不能为空");
        }

        Map<String, String> existing = ossUploadService.checkMd5Exists(md5);
        Map<String, Object> result = new HashMap<>();
        if (existing != null) {
            result.put("exists", true);
            result.put("fileUrl", existing.get("fileUrl"));
            result.put("objectName", existing.get("objectName"));
            log.info("秒传命中: md5={}, url={}", md5, existing.get("fileUrl"));
        } else {
            result.put("exists", false);
            // 尝试恢复已有的上传会话（断点续传）
            Map<String, Object> resume = ossUploadService.resumeByMd5(md5);
            if (resume != null) {
                result.put("resume", true);
                result.put("uploadId", resume.get("uploadId"));
                result.put("objectName", resume.get("objectName"));
                result.put("chunkSize", resume.get("chunkSize"));
                result.put("uploadedParts", resume.get("uploadedParts"));
                log.info("断点续传恢复: md5={}, uploadedParts={}", md5, resume.get("uploadedParts"));
            }
        }
        return Result.success(result);
    }

    /**
     * 初始化分片上传
     * POST /api/oss/upload/init
     * Body: { fileName, fileSize, folder, md5 }
     * @return { uploadId, objectName, chunkSize }
     */
    @PostMapping("/init")
    public Result<Map<String, Object>> initChunk(
            @RequestBody Map<String, Object> params) {
        Integer userId = getUserId();
        String fileName = (String) params.get("fileName");
        long fileSize = ((Number) params.get("fileSize")).longValue();
        String folder = (String) params.getOrDefault("folder", "media");
        String md5 = (String) params.get("md5");

        Map<String, Object> data = ossUploadService.initChunkUpload(
                userId, fileName, fileSize, folder, md5);
        return Result.success(data);
    }

    /**
     * 上传单个分片（通过backend代理，适用于小分片或网络受限场景）
     * POST /api/oss/upload/chunk
     * FormData: uploadId, partNumber, chunk (file part)
     */
    @PostMapping("/chunk")
    public Result<Map<String, Object>> uploadChunk(
            @RequestParam("uploadId") String uploadId,
            @RequestParam("partNumber") int partNumber,
            @RequestParam("chunk") MultipartFile chunk) {
        try {
            byte[] data = chunk.getBytes();
            long partSize = chunk.getSize();
            PartETag etag = ossUploadService.uploadChunk(uploadId, partNumber, data, partSize);

            Map<String, Object> result = new HashMap<>();
            result.put("partNumber", partNumber);
            result.put("eTag", etag.getETag());
            result.put("uploaded", true);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分片上传失败: uploadId={}, part={}", uploadId, partNumber, e);
            return Result.error("分片上传失败: " + e.getMessage());
        }
    }

    /**
     * 获取分片直传OSS的签名URL（推荐：前端直接PUT到OSS，绕过backend，速度最快）
     * GET /api/oss/upload/chunk-url?uploadId=xxx&partNumber=1&contentType=application/octet-stream
     * @return { signedUrl, partNumber }
     */
    @GetMapping("/chunk-url")
    public Result<Map<String, Object>> getChunkUrl(
            @RequestParam("uploadId") String uploadId,
            @RequestParam("partNumber") int partNumber,
            @RequestParam(value = "contentType", defaultValue = "application/octet-stream") String contentType) {
        try {
            String signedUrl = ossUploadService.getChunkPresignedUrl(uploadId, partNumber, contentType);

            Map<String, Object> result = new HashMap<>();
            result.put("signedUrl", signedUrl);
            result.put("partNumber", partNumber);
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取分片上传URL失败: uploadId={}, part={}", uploadId, partNumber, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 完成分片上传
     * POST /api/oss/upload/complete
     * Body: { uploadId, partETags: [{partNumber, eTag}] }
     */
    @PostMapping("/complete")
    public Result<Map<String, Object>> completeChunk(
            @RequestBody Map<String, Object> params) {
        try {
            String uploadId = (String) params.get("uploadId");
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> tagsList = (List<Map<String, Object>>) params.get("partETags");

            List<PartETag> partETags = new ArrayList<>();
            for (Map<String, Object> tag : tagsList) {
                partETags.add(new PartETag(
                        ((Number) tag.get("partNumber")).intValue(),
                        (String) tag.get("eTag")));
            }

            String fileUrl = ossUploadService.completeChunkUpload(uploadId, partETags);

            // 生成签名URL
            String objectName = ossUploadService.extractObjectName(fileUrl);
            String signedUrl = ossUploadService.generateSignedUrl(objectName, 3600);

            Map<String, Object> result = new HashMap<>();
            result.put("fileUrl", fileUrl);
            result.put("signedUrl", signedUrl);
            result.put("objectName", objectName);
            return Result.success(result);
        } catch (Exception e) {
            log.error("完成分片上传失败", e);
            return Result.error("完成上传失败: " + e.getMessage());
        }
    }

    /**
     * 取消/中止分片上传
     * POST /api/oss/upload/abort
     * Body: { uploadId }
     */
    @PostMapping("/abort")
    public Result<Void> abortUpload(@RequestBody Map<String, String> params) {
        String uploadId = params.get("uploadId");
        ossUploadService.abortChunkUpload(uploadId);
        return Result.success();
    }

    /**
     * 查询已上传的分片（断点续传用）
     * GET /api/oss/upload/progress/{uploadId}
     * @return { uploadId, parts: [{partNumber, eTag}] }
     */
    @GetMapping("/progress/{uploadId}")
    public Result<Map<String, Object>> getProgress(@PathVariable String uploadId) {
        List<Map<String, Object>> parts = ossUploadService.getUploadedPartsWithETag(uploadId);
        Map<String, Object> data = new HashMap<>();
        data.put("uploadId", uploadId);
        data.put("parts", parts);
        return Result.success(data);
    }

    /**
     * 生成 OSS 直传签名策略（前端直接上传到OSS，绕过后端，速度最快）
     * POST /api/oss/upload/signature
     * Body: { fileName, fileSize, folder }
     */
    @PostMapping("/signature")
    public Result<Map<String, Object>> generateUploadSignature(
            @RequestBody Map<String, Object> params) {
        try {
            Integer userId = getUserId();
            String fileName = (String) params.get("fileName");
            String folder = (String) params.getOrDefault("folder", "media");
            long fileSize = params.get("fileSize") != null
                    ? ((Number) params.get("fileSize")).longValue() : 0;

            String objectName = ossUploadService.generateObjectName(userId, fileName, folder);
            long expireSeconds = 300;
            String contentType = (String) params.getOrDefault("contentType", "application/octet-stream");
            String signedUrl = ossUploadService.generatePutSignedUrl(objectName, expireSeconds, contentType);

            String datePath = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            Date expiration = new Date(System.currentTimeMillis() + expireSeconds * 1000);
            String isoExpiration = DateUtil.formatIso8601Date(expiration);

            Map<String, Object> data = new HashMap<>();
            data.put("host", "https://" + ossProperties.getBucketName() + "." + ossProperties.getEndpoint());
            data.put("objectName", objectName);
            data.put("signedUrl", signedUrl);
            data.put("expireTime", isoExpiration);
            data.put("expireSeconds", expireSeconds);
            return Result.success(data);
        } catch (Exception e) {
            log.error("生成上传签名失败", e);
            return Result.error("生成签名失败: " + e.getMessage());
        }
    }

    /**
     * 小文件直接上传（<5MB，无需分片）
     * POST /api/oss/upload/direct
     */
    @PostMapping("/direct")
    public Result<Map<String, Object>> directUpload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "media") String folder) {
        try {
            Integer userId = getUserId();
            String fileUrl = ossUploadService.directUpload(file, userId, folder);
            String objectName = ossUploadService.extractObjectName(fileUrl);

            Map<String, Object> data = new HashMap<>();
            data.put("fileUrl", fileUrl);
            data.put("fileName", file.getOriginalFilename());
            data.put("fileSize", file.getSize());
            data.put("objectName", objectName);
            return Result.success(data);
        } catch (Exception e) {
            log.error("直接上传失败", e);
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    /**
     * 注册MD5（直传OSS后调用，使秒传生效）
     * POST /api/oss/upload/register-md5
     * Body: { md5, fileUrl, objectName, fileName }
     */
    @PostMapping("/register-md5")
    public Result<Void> registerMd5(@RequestBody Map<String, String> params) {
        String md5 = params.get("md5");
        String fileUrl = params.get("fileUrl");
        String objectName = params.get("objectName");
        String fileName = params.get("fileName");
        if (md5 == null || fileUrl == null) return Result.error("参数不完整");

        ossUploadService.registerMd5(md5, fileUrl, objectName, fileName);
        return Result.success();
    }
}
