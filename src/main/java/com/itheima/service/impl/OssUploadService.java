package com.itheima.service.impl;

import com.aliyun.oss.model.PartETag;
import com.aliyun.oss.model.PartListing;
import com.aliyun.oss.model.PartSummary;
import com.itheima.exception.BusinessException;
import com.itheima.utils.AliOssUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * OSS 上传服务（封装分片上传 / 断点续传 / 签名URL / 防盗链）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OssUploadService {

    private final AliOssUtil aliOssUtil;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String UPLOAD_KEY_PREFIX = "oss:upload:";
    private static final String MD5_KEY_PREFIX = "oss:md5:";
    private static final long UPLOAD_TTL_HOURS = 24;
    private static final long MD5_TTL_DAYS = 30;

    /** 存上传状态到 Redis */
    private void saveUploadState(String uploadId, Map<String, Object> state) {
        redisTemplate.opsForValue().set(
                UPLOAD_KEY_PREFIX + uploadId, state, UPLOAD_TTL_HOURS, TimeUnit.HOURS);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getUploadState(String uploadId) {
        Object val = redisTemplate.opsForValue().get(UPLOAD_KEY_PREFIX + uploadId);
        return val instanceof Map ? (Map<String, Object>) val : null;
    }

    private void deleteUploadState(String uploadId) {
        redisTemplate.delete(UPLOAD_KEY_PREFIX + uploadId);
    }

    /** 公开的状态查询（供Controller使用） */
    public Map<String, Object> getUploadStatePublic(String uploadId) {
        return getUploadState(uploadId);
    }

    /** 生成OSS存储路径 */
    public String generateObjectName(Integer userId, String originalFilename, String folder) {
        String datePath = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String ext = getFileExtension(originalFilename);
        if (ext.isEmpty()) ext = "bin";
        return String.format("%s/%d/%s/%s.%s", folder, userId, datePath, uuid, ext);
    }

    /**
     * 初始化分片上传（支持断点续传：返回已上传的分片编号列表）
     * @param md5 文件MD5（用于秒传检查，可选）
     * @return { uploadId, objectName, uploadedParts }
     */
    public Map<String, Object> initChunkUpload(Integer userId, String fileName,
                                               long fileSize, String folder, String md5) {
        String objectName = generateObjectName(userId, fileName, folder);
        String uploadId = aliOssUtil.initMultipartUpload(objectName);

        Map<String, Object> state = new HashMap<>();
        state.put("objectName", objectName);
        state.put("userId", userId);
        state.put("fileName", fileName);
        state.put("fileSize", fileSize);
        state.put("folder", folder);
        state.put("md5", md5);
        state.put("createTime", System.currentTimeMillis());
        // 记录总大小用于分片计算
        long chunkSize = calcChunkSize(fileSize);
        state.put("chunkSize", chunkSize);
        state.put("totalChunks", (int) ((fileSize + chunkSize - 1) / chunkSize));
        saveUploadState(uploadId, state);

        // 如果传了MD5，关联uploadId到MD5（用于中断后根据MD5找回上传会话）
        if (md5 != null && !md5.isEmpty()) {
            redisTemplate.opsForValue().set(
                    UPLOAD_KEY_PREFIX + "md5:" + md5, uploadId, UPLOAD_TTL_HOURS, TimeUnit.HOURS);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("uploadId", uploadId);
        result.put("objectName", objectName);
        result.put("chunkSize", chunkSize);
        result.put("uploadedParts", Collections.emptyList()); // 新上传，无已上传分片
        return result;
    }

    /** 分片大小（1MB~10MB），OSS要求≥1MB且≤10000片，分片越细进度反馈越密集 */
    private long calcChunkSize(long fileSize) {
        if (fileSize <= 10 * 1024 * 1024) return 1 * 1024 * 1024;      // ≤10MB → 1MB/chunk（细粒度进度）
        if (fileSize <= 50 * 1024 * 1024) return 2 * 1024 * 1024;      // ≤50MB → 2MB/chunk
        if (fileSize <= 200 * 1024 * 1024) return 5 * 1024 * 1024;     // ≤200MB → 5MB/chunk
        return 10 * 1024 * 1024;                                        // >200MB → 10MB/chunk
    }

    /**
     * 根据MD5查找已有的上传会话（断点续传）
     * @return { uploadId, objectName, chunkSize, parts: [{partNumber, eTag}] } 或 null
     */
    public Map<String, Object> resumeByMd5(String md5) {
        String uploadIdKey = UPLOAD_KEY_PREFIX + "md5:" + md5;
        Object idVal = redisTemplate.opsForValue().get(uploadIdKey);
        if (idVal == null) return null;
        String uploadId = idVal.toString();
        Map<String, Object> state = getUploadState(uploadId);
        if (state == null) return null;
        // 刷新TTL
        redisTemplate.expire(UPLOAD_KEY_PREFIX + uploadId, UPLOAD_TTL_HOURS, TimeUnit.HOURS);
        redisTemplate.expire(uploadIdKey, UPLOAD_TTL_HOURS, TimeUnit.HOURS);

        String objectName = (String) state.get("objectName");
        List<Map<String, Object>> parts = getUploadedPartsWithETag(uploadId);

        Map<String, Object> result = new HashMap<>();
        result.put("uploadId", uploadId);
        result.put("objectName", objectName);
        result.put("chunkSize", state.getOrDefault("chunkSize", 5 * 1024 * 1024));
        result.put("parts", parts);
        return result;
    }

    // ==================== MD5 秒传 ====================

    /**
     * 检查MD5对应的文件是否已存在（秒传）
     * @return { fileUrl, objectName } 或 null
     */
    @SuppressWarnings("unchecked")
    public Map<String, String> checkMd5Exists(String md5) {
        Object val = redisTemplate.opsForValue().get(MD5_KEY_PREFIX + md5);
        if (val instanceof Map) return (Map<String, String>) val;
        return null;
    }

    /** 注册MD5→文件URL映射（上传完成后调用） */
    public void registerMd5(String md5, String fileUrl, String objectName, String fileName) {
        Map<String, String> info = new HashMap<>();
        info.put("fileUrl", fileUrl);
        info.put("objectName", objectName);
        info.put("fileName", fileName);
        info.put("registeredAt", String.valueOf(System.currentTimeMillis()));
        redisTemplate.opsForValue().set(
                MD5_KEY_PREFIX + md5, info, MD5_TTL_DAYS, TimeUnit.DAYS);
        log.info("MD5已注册（秒传可用）: md5={}, url={}", md5, fileUrl);
    }

    /**
     * 上传单个分片
     * @param uploadId    上传ID
     * @param partNumber  分片编号（从1开始）
     * @param chunkData   分片数据
     * @param partSize    分片大小
     */
    public PartETag uploadChunk(String uploadId, int partNumber, byte[] chunkData, long partSize) {
        Map<String, Object> state = getUploadState(uploadId);
        if (state == null) throw new BusinessException("上传会话不存在或已过期");

        String objectName = (String) state.get("objectName");
        return aliOssUtil.uploadPart(objectName, uploadId, partNumber, chunkData, partSize);
    }

    /**
     * 完成分片上传
     * @return 文件URL
     */
    public String completeChunkUpload(String uploadId, List<PartETag> partETags) {
        Map<String, Object> state = getUploadState(uploadId);
        if (state == null) throw new BusinessException("上传会话不存在或已过期");

        String objectName = (String) state.get("objectName");
        String url = aliOssUtil.completeMultipartUpload(objectName, uploadId, partETags);

        // 注册MD5 → 秒传可用
        String md5 = (String) state.get("md5");
        String fileName = (String) state.get("fileName");
        if (md5 != null && !md5.isEmpty()) {
            registerMd5(md5, url, objectName, fileName);
        }

        // 清理所有相关Redis键
        cleanupUploadState(uploadId, md5);
        return url;
    }

    private void cleanupUploadState(String uploadId, String md5) {
        deleteUploadState(uploadId);
        if (md5 != null && !md5.isEmpty()) {
            redisTemplate.delete(UPLOAD_KEY_PREFIX + "md5:" + md5);
        }
    }

    /** 取消分片上传 */
    public void abortChunkUpload(String uploadId) {
        Map<String, Object> state = getUploadState(uploadId);
        if (state != null) {
            aliOssUtil.abortMultipartUpload((String) state.get("objectName"), uploadId);
            deleteUploadState(uploadId);
        }
    }

    /** 获取已上传的分片编号列表（断点续传） */
    public List<Integer> getUploadedParts(String uploadId) {
        Map<String, Object> state = getUploadState(uploadId);
        if (state == null) return Collections.emptyList();

        String objectName = (String) state.get("objectName");
        PartListing listing = aliOssUtil.listParts(objectName, uploadId);
        return listing.getParts().stream().map(PartSummary::getPartNumber).toList();
    }

    /** 获取已上传的分片（含eTag，供断点续传完成时使用） */
    public List<Map<String, Object>> getUploadedPartsWithETag(String uploadId) {
        Map<String, Object> state = getUploadState(uploadId);
        if (state == null) return Collections.emptyList();

        String objectName = (String) state.get("objectName");
        PartListing listing = aliOssUtil.listParts(objectName, uploadId);
        return listing.getParts().stream().map(p -> {
            Map<String, Object> m = new HashMap<>();
            m.put("partNumber", p.getPartNumber());
            m.put("eTag", p.getETag());
            return m;
        }).toList();
    }

    /**
     * 小文件直接上传（<5MB），返回URL
     */
    public String directUpload(MultipartFile file, Integer userId, String folder) throws IOException {
        String objectName = generateObjectName(userId, file.getOriginalFilename(), folder);
        // 直接传 InputStream，AliOssUtil 内部会处理临时文件
        return aliOssUtil.uploadFile(objectName, file.getInputStream());
    }

    /**
     * 大文件分片上传（带进度回调）
     */
    public String uploadLargeFile(MultipartFile mfile, Integer userId, String folder,
                                  Consumer<Integer> progressCallback) throws IOException {
        String objectName = generateObjectName(userId, mfile.getOriginalFilename(), folder);
        File tempFile = File.createTempFile("oss_large_", ".tmp");
        try {
            mfile.transferTo(tempFile);
            long fileSize = tempFile.length();
            // 动态分片大小：<50MB→5MB, 50-200MB→10MB, >200MB→20MB
            long partSize = fileSize < 50 * 1024 * 1024 ? 5 * 1024 * 1024 :
                    fileSize < 200 * 1024 * 1024 ? 10 * 1024 * 1024 : 20 * 1024 * 1024;
            return aliOssUtil.uploadWithCheckpoint(tempFile, objectName, partSize, progressCallback);
        } finally {
            Files.deleteIfExists(tempFile.toPath());
        }
    }

    /**
     * 生成签名URL（GET，防盗链）
     */
    public String generateSignedUrl(String objectName, long expireSeconds) {
        return aliOssUtil.generateSignedUrl(objectName, expireSeconds);
    }

    /** 生成 PUT 签名URL（前端直传到OSS） */
    public String generatePutSignedUrl(String objectName, long expireSeconds, String contentType) {
        return aliOssUtil.generatePutSignedUrl(objectName, expireSeconds, contentType);
    }

    /**
     * 生成分片直传OSS的签名URL（前端直接PUT到OSS，绕过backend代理，大幅提速）
     * @param uploadId    分片上传会话ID
     * @param partNumber  分片编号（1-based）
     * @param contentType 分片的Content-Type
     * @return 签名URL，前端直接PUT分片数据到该URL
     */
    public String getChunkPresignedUrl(String uploadId, int partNumber, String contentType) {
        Map<String, Object> state = getUploadState(uploadId);
        if (state == null) throw new BusinessException("上传会话不存在或已过期");
        String objectName = (String) state.get("objectName");
        return aliOssUtil.generatePartUploadSignedUrl(objectName, uploadId, partNumber, 300, contentType);
    }

    /**
     * 从完整URL中提取ObjectName
     */
    public String extractObjectName(String fullUrl) {
        if (fullUrl == null) return null;
        int idx = fullUrl.indexOf(".com/");
        return idx > 0 ? fullUrl.substring(idx + 5) : fullUrl;
    }

    private String getFileExtension(String fileName) {
        if (fileName == null) return "";
        int dot = fileName.lastIndexOf('.');
        return dot == -1 ? "" : fileName.substring(dot + 1).toLowerCase();
    }
}
