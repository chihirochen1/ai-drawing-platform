package com.aiplatform.controller;

import com.aiplatform.annotation.NoAuth;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 本地文件访问接口
 * 当OSS不可用时，图片存储在本地文件系统，通过此Controller提供HTTP访问
 *
 * 路由: GET /api/files/{filename}
 * 公开访问（无需认证），支持常见图片格式
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private static final Logger log = LoggerFactory.getLogger(FileController.class);

    @Value("${local-storage.path:./uploads/ai-images/}")
    private String localStoragePath;

    /**
     * 获取本地存储的图片文件
     * 路径: GET /api/files/{filename}
     */
    @NoAuth
    @GetMapping("/{filename}")
    public ResponseEntity<Resource> getFile(@PathVariable String filename) {
        try {
            // 安全检查：防止路径穿越攻击
            if (filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
                return ResponseEntity.badRequest().build();
            }

            Path filePath = Paths.get(localStoragePath).resolve(filename).normalize();

            // 二次验证：确保解析后的路径仍在存储目录内
            Path storageDir = Paths.get(localStoragePath).toAbsolutePath().normalize();
            if (!filePath.toAbsolutePath().normalize().startsWith(storageDir)) {
                log.warn("路径穿越尝试被阻止: {}", filename);
                return ResponseEntity.badRequest().build();
            }

            if (!Files.exists(filePath)) {
                return ResponseEntity.notFound().build();
            }

            Resource resource = new PathResource(filePath);

            // 根据扩展名确定 Content-Type
            String contentType = probeContentType(filename);
            if (contentType == null) {
                contentType = Files.probeContentType(filePath);
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(
                            contentType != null ? contentType : "image/png"))
                    .header(HttpHeaders.CACHE_CONTROL, "public, max-age=31536000, immutable")
                    .body(resource);

        } catch (Exception e) {
            log.error("读取文件失败: {}", filename, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据文件名扩展名推断Content-Type
     */
    private String probeContentType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".bmp")) return "image/bmp";
        return null;
    }
}
