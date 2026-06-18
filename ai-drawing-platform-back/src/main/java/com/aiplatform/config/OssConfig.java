package com.aiplatform.config;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 阿里云OSS客户端配置
 * 用于图片文件上传、下载、删除等操作
 *
 * 兼容S3协议，如需切换至AWS S3/MinIO等，仅需更换客户端实现
 */
@Configuration
public class OssConfig {

    @Value("${oss.endpoint}")
    private String endpoint;

    @Value("${oss.access-key-id}")
    private String accessKeyId;

    @Value("${oss.access-key-secret}")
    private String accessKeySecret;

    /** OSS Bucket名称 */
    @Value("${oss.bucket-name}")
    private String bucketName;

    /** 文件存储基础路径 */
    @Value("${oss.base-path:ai-images/}")
    private String basePath;

    /** 上传文件大小限制（字节） */
    @Value("${oss.max-file-size:10485760}")
    private long maxFileSize;

    /**
     * 创建OSS客户端Bean
     * 注意：OSSClient是线程安全的，可作为单例使用
     */
    @Bean
    public OSS ossClient() {
        return new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
    }

    // ===== Getters（供OssService使用） =====

    public String getBucketName() { return bucketName; }
    public String getBasePath() { return basePath; }
    public long getMaxFileSize() { return maxFileSize; }
    public String getEndpoint() { return endpoint; }
}
