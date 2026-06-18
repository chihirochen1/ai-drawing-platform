package com.aiplatform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * JWT配置属性类
 * 从application.yml中读取jwt.*配置项
 */
@Configuration
@ConfigurationProperties(prefix = "jwt")
public class JwtConfig {

    /** JWT签名密钥 */
    private String secret;

    /** Access Token过期时间（毫秒），默认15分钟 */
    private long accessTokenTtl = 900_000;

    /** Refresh Token过期时间（毫秒），默认7天 */
    private long refreshTokenTtl = 604_800_000;

    /** Token签发者 */
    private String issuer = "ai-drawing-platform";

    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }

    public long getAccessTokenTtl() { return accessTokenTtl; }
    public void setAccessTokenTtl(long accessTokenTtl) { this.accessTokenTtl = accessTokenTtl; }

    public long getRefreshTokenTtl() { return refreshTokenTtl; }
    public void setRefreshTokenTtl(long refreshTokenTtl) { this.refreshTokenTtl = refreshTokenTtl; }

    public String getIssuer() { return issuer; }
    public void setIssuer(String issuer) { this.issuer = issuer; }
}
