package com.itheima.controller;

import com.aliyun.oss.common.utils.DateUtil;
import com.aliyun.oss.model.PartETag;
import com.itheima.config.OssProperties;
import java.io.IOException;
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

@Slf4j
@RestController
@RequestMapping("/oss/upload")
@RequiredArgsConstructor
public class ChunkUploadController {

    private final OssUploadService ossUploadService;
    private final OssProperties ossProperties;
    private final com.itheima.service.DailyUploadService dailyUploadService;

    @GetMapping("/daily-info")
    public Result<Map<String, Object>> getDailyUploadInfo() {
        Integer userId = getUserId();
        int used = dailyUploadService.getTodayUploadCount(userId);
        Map<String, Object> data = new HashMap<>();
        data.put("todayUsed", used);
        return Result.success(data);
    }

    private Integer getUserId() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        return (Integer) claims.get("id");
    }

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
        } else {
            result.put("exists", false);
            Map<String, Object> resume = ossUploadService.resumeByMd5(md5);
            if (resume != null) {
                result.put("resume", true);
                result.put("uploadId", resume.get("uploadId"));
                result.put("objectName", resume.get("objectName"));
                result.put("chunkSize", resume.get("chunkSize"));
                result.put("uploadedParts", resume.get("uploadedParts"));
            }
        }
        return Result.success(result);
    }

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

    @PostMapping("/chunk")
    public Result<Map<String, Object>> uploadChunk(
            @RequestParam("uploadId") String uploadId,
            @RequestParam("partNumber") int partNumber,
            @RequestParam("chunk") MultipartFile chunk) throws IOException {
        byte[] data = chunk.getBytes();
        long partSize = chunk.getSize();
        PartETag etag = ossUploadService.uploadChunk(uploadId, partNumber, data, partSize);
        Map<String, Object> result = new HashMap<>();
        result.put("partNumber", partNumber);
        result.put("eTag", etag.getETag());
        result.put("uploaded", true);
        return Result.success(result);
    }

    @GetMapping("/chunk-url")
    public Result<Map<String, Object>> getChunkUrl(
            @RequestParam("uploadId") String uploadId,
            @RequestParam("partNumber") int partNumber,
            @RequestParam(value = "contentType", defaultValue = "application/octet-stream") String contentType) {
        String signedUrl = ossUploadService.getChunkPresignedUrl(uploadId, partNumber, contentType);
        Map<String, Object> result = new HashMap<>();
        result.put("signedUrl", signedUrl);
        result.put("partNumber", partNumber);
        return Result.success(result);
    }

    @PostMapping("/complete")
    public Result<Map<String, Object>> completeChunk(
            @RequestBody Map<String, Object> params) {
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
        String objectName = ossUploadService.extractObjectName(fileUrl);
        String signedUrl = ossUploadService.generateSignedUrl(objectName, 3600);
        Map<String, Object> result = new HashMap<>();
        result.put("fileUrl", fileUrl);
        result.put("signedUrl", signedUrl);
        result.put("objectName", objectName);
        return Result.success(result);
    }

    @PostMapping("/abort")
    public Result<Void> abortUpload(@RequestBody Map<String, String> params) {
        String uploadId = params.get("uploadId");
        ossUploadService.abortChunkUpload(uploadId);
        return Result.success();
    }

    @GetMapping("/progress/{uploadId}")
    public Result<Map<String, Object>> getProgress(@PathVariable String uploadId) {
        List<Map<String, Object>> parts = ossUploadService.getUploadedPartsWithETag(uploadId);
        Map<String, Object> data = new HashMap<>();
        data.put("uploadId", uploadId);
        data.put("parts", parts);
        return Result.success(data);
    }

    @PostMapping("/signature")
    public Result<Map<String, Object>> generateUploadSignature(
            @RequestBody Map<String, Object> params) {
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
    }

    @PostMapping("/direct")
    public Result<Map<String, Object>> directUpload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "media") String folder) throws IOException {
        Integer userId = getUserId();
        String fileUrl = ossUploadService.directUpload(file, userId, folder);
        String objectName = ossUploadService.extractObjectName(fileUrl);
        Map<String, Object> data = new HashMap<>();
        data.put("fileUrl", fileUrl);
        data.put("fileName", file.getOriginalFilename());
        data.put("fileSize", file.getSize());
        data.put("objectName", objectName);
        return Result.success(data);
    }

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
