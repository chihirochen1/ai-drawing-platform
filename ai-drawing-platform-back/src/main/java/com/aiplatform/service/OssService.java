package com.aiplatform.service;

import com.aiplatform.common.BusinessException;
import com.aiplatform.config.OssConfig;
import com.aliyun.oss.OSS;
import com.aliyun.oss.model.DeleteObjectsRequest;
import com.aliyun.oss.model.ObjectMetadata;
import com.aliyun.oss.model.PutObjectRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

/**
 * 阿里云OSS对象存储服务
 *
 * 核心功能：
 * 1. 从外部URL拉取图片并上传至自有OSS（解决外部链接失效问题）
 * 2. 上传Base64/二进制图片数据
 * 3. 删除图片
 * 4. 生成可公开访问的URL
 */
@Service
public class OssService {

    private static final Logger log = LoggerFactory.getLogger(OssService.class);

    @Autowired
    private OSS ossClient;

    @Autowired
    private OssConfig ossConfig;

    /** 本地存储目录（OSS不可用时的回退方案） */
    @Value("${local-storage.path:./uploads/ai-images/}")
    private String localStoragePath;

    /** 本地文件访问URL前缀 */
    @Value("${local-storage.url-prefix:/api/files/}")
    private String localStorageUrlPrefix;

    /**
     * 从外部URL下载图片并上传至OSS
     * AI绘图完成后调用此方法，将第三方图片转为自有存储
     *
     * 当OSS不可用时，自动回退到本地文件存储，避免AI临时链接过期导致图片丢失
     *
     * @param externalUrl 外部图片URL（如AI API返回的临时链接）
     * @return 图片访问URL（OSS URL 或本地URL）
     */
    public String uploadFromUrl(String externalUrl) {
        if (externalUrl == null || externalUrl.isEmpty()) {
            throw BusinessException.badRequest("图片URL不能为空");
        }

        // 如果已经是OSS地址或本地地址，直接返回
        if (externalUrl.contains(ossConfig.getEndpoint())
                || externalUrl.contains(localStorageUrlPrefix)) {
            return externalUrl;
        }

        byte[] imageBytes = null;
        String contentType = null;

        try {
            log.info("从外部URL拉取图片: {}", externalUrl);

            // 1. 从外部URL下载图片（SSRF 防护：只允许 http(s)，禁止私网/回环地址）
            URI uri = URI.create(externalUrl);
            String scheme = uri.getScheme();
            if (scheme == null || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                throw BusinessException.badRequest("不支持的图片URL协议");
            }
            String host = uri.getHost();
            if (host == null || host.isEmpty()) {
                throw BusinessException.badRequest("图片URL缺少主机名");
            }
            // 解析为 IP 后判断是否为内网地址（AI API 返回的是公网图片链接）
            java.net.InetAddress[] addresses = java.net.InetAddress.getAllByName(host);
            for (java.net.InetAddress addr : addresses) {
                if (addr.isSiteLocalAddress() || addr.isLoopbackAddress()
                        || addr.isLinkLocalAddress() || addr.isAnyLocalAddress()) {
                    throw BusinessException.badRequest("禁止访问内网图片地址");
                }
            }
            URL url = uri.toURL();
            URLConnection conn = url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(30000);
            conn.connect();

            // 2. 获取内容类型
            contentType = conn.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                throw BusinessException.badRequest("下载的不是有效图片: " + contentType);
            }

            // 3. 读取图片字节（限制最大 20MB，防止恶意大响应撑爆内存）
            try (InputStream inputStream = conn.getInputStream()) {
                imageBytes = readLimited(inputStream, 20 * 1024 * 1024);
            }

            // 4. 尝试上传到OSS
            String fileExtension = getExtensionFromContentType(contentType);
            String ossPath = ossConfig.getBasePath() + UUID.randomUUID() + fileExtension;

            try {
                ObjectMetadata metadata = new ObjectMetadata();
                metadata.setContentType(contentType);
                metadata.setContentLength(imageBytes.length);

                PutObjectRequest putRequest = new PutObjectRequest(
                        ossConfig.getBucketName(), ossPath,
                        new ByteArrayInputStream(imageBytes), metadata);

                ossClient.putObject(putRequest);

                String ossUrl = String.format("https://%s.%s/%s",
                        ossConfig.getBucketName(), ossConfig.getEndpoint(), ossPath);
                log.info("图片已上传至OSS: {}", ossUrl);
                return ossUrl;

            } catch (Exception ossEx) {
                // OSS不可用 → 回退到本地文件存储
                log.warn("OSS上传失败，回退到本地存储: {}", ossEx.getMessage());
                return saveToLocal(imageBytes, contentType);
            }

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            // 下载失败，但已有图片字节 → 仍然尝试本地保存
            if (imageBytes != null) {
                log.warn("下载过程异常，但已获取图片数据，保存到本地: {}", e.getMessage());
                return saveToLocal(imageBytes, contentType);
            }
            log.error("下载图片失败，无法保存: {}", externalUrl, e);
            // 最后手段：返回原始URL（可能过期，但有总比没有好）
            log.warn("回退使用原始URL（可能过期）: {}", externalUrl);
            return externalUrl;
        }
    }

    /**
     * 带上限地读取输入流，防止超大响应耗尽内存
     */
    private byte[] readLimited(InputStream in, int maxBytes) throws java.io.IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int total = 0;
        int n;
        while ((n = in.read(buf)) != -1) {
            total += n;
            if (total > maxBytes) {
                throw BusinessException.badRequest("图片文件过大");
            }
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    /**
     * 将图片保存到本地文件系统
     * OSS不可用时的回退方案，确保图片永久存储
     */
    private String saveToLocal(byte[] imageBytes, String contentType) {
        try {
            String fileExtension = getExtensionFromContentType(contentType);
            String fileName = UUID.randomUUID() + fileExtension;

            // 确保目录存在
            Path dir = Paths.get(localStoragePath);
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }

            // 写入文件
            Path filePath = dir.resolve(fileName);
            Files.write(filePath, imageBytes);

            String localUrl = localStorageUrlPrefix + fileName;
            log.info("图片已保存至本地: {} (访问URL: {})", filePath, localUrl);
            return localUrl;

        } catch (Exception e) {
            log.error("本地文件保存失败", e);
            throw BusinessException.badRequest("图片存储失败: " + e.getMessage());
        }
    }

    /**
     * 从二进制数据上传图片至OSS
     *
     * @param imageBytes  图片二进制数据
     * @param contentType MIME类型（如 image/png）
     * @param fileName    原始文件名（用于提取扩展名）
     * @return OSS图片访问URL
     */
    public String uploadFromBytes(byte[] imageBytes, String contentType, String fileName) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw BusinessException.badRequest("图片数据不能为空");
        }

        try {
            String fileExtension = fileName != null && fileName.contains(".")
                    ? fileName.substring(fileName.lastIndexOf("."))
                    : getExtensionFromContentType(contentType);

            String ossPath = ossConfig.getBasePath() + UUID.randomUUID() + fileExtension;

            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentType(contentType != null ? contentType : "image/png");
            metadata.setContentLength(imageBytes.length);

            PutObjectRequest putRequest = new PutObjectRequest(
                    ossConfig.getBucketName(), ossPath,
                    new ByteArrayInputStream(imageBytes), metadata);

            ossClient.putObject(putRequest);

            String ossUrl = String.format("https://%s.%s/%s",
                    ossConfig.getBucketName(), ossConfig.getEndpoint(), ossPath);

            log.info("图片已上传至OSS: {}", ossUrl);
            return ossUrl;

        } catch (Exception e) {
            log.error("上传图片至OSS失败", e);
            throw BusinessException.badRequest("图片上传失败");
        }
    }

    /**
     * 删除图片（支持OSS和本地文件）
     *
     * @param imageUrl 图片URL（OSS URL 或本地URL）
     */
    public void deleteImage(String imageUrl) {
        if (imageUrl == null) return;

        // OSS图片 → 从OSS删除
        if (imageUrl.contains(ossConfig.getEndpoint())) {
            try {
                String objectName = extractObjectName(imageUrl);
                ossClient.deleteObject(ossConfig.getBucketName(), objectName);
                log.info("已从OSS删除: {}", objectName);
            } catch (Exception e) {
                log.error("从OSS删除图片失败: {}", imageUrl, e);
            }
            return;
        }

        // 本地图片 → 从本地文件系统删除
        if (imageUrl.contains(localStorageUrlPrefix)) {
            try {
                String fileName = imageUrl.substring(imageUrl.lastIndexOf('/') + 1);
                // 安全检查
                if (fileName.contains("..") || fileName.contains("\\")) return;
                Path filePath = Paths.get(localStoragePath).resolve(fileName);
                Files.deleteIfExists(filePath);
                log.info("已从本地删除: {}", filePath);
            } catch (Exception e) {
                log.error("从本地删除图片失败: {}", imageUrl, e);
            }
        }
    }

    /**
     * 批量删除图片（支持OSS和本地文件）
     */
    public void deleteImages(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) return;

        // 分离OSS和本地URL
        List<String> ossUrls = imageUrls.stream()
                .filter(url -> url != null && url.contains(ossConfig.getEndpoint()))
                .toList();
        List<String> localUrls = imageUrls.stream()
                .filter(url -> url != null && url.contains(localStorageUrlPrefix))
                .toList();

        // 批量删除OSS
        if (!ossUrls.isEmpty()) {
            List<String> keys = ossUrls.stream()
                    .map(this::extractObjectName)
                    .toList();
            try {
                ossClient.deleteObjects(new DeleteObjectsRequest(ossConfig.getBucketName()).withKeys(keys));
                log.info("已从OSS批量删除 {} 张图片", keys.size());
            } catch (Exception e) {
                log.error("从OSS批量删除图片失败", e);
            }
        }

        // 逐个删除本地文件
        for (String url : localUrls) {
            deleteImage(url);
        }
    }

    /**
     * 从OSS URL中提取Object名称（路径部分）
     */
    private String extractObjectName(String ossUrl) {
        try {
            URI uri = URI.create(ossUrl);
            String path = uri.getPath();
            // 去掉开头的 /
            return path.startsWith("/") ? path.substring(1) : path;
        } catch (Exception e) {
            return ossUrl;
        }
    }

    /**
     * 根据MIME类型获取文件扩展名
     */
    private String getExtensionFromContentType(String contentType) {
        if (contentType == null) return ".png";
        return switch (contentType.toLowerCase()) {
            case "image/jpeg", "image/jpg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            case "image/bmp" -> ".bmp";
            default -> ".png";
        };
    }
}
