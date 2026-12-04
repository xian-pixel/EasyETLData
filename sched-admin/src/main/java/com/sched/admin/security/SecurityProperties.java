package com.sched.admin.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "sched.security.token")
public class SecurityProperties {

    /** 是否启用 Token 鉴权 */
    private boolean enabled = false;

    /** HMAC 密钥：生产环境必须通过环境变量注入 */
    private String secret = "dev-only-secret-change-me-please-32bytes";

    /** Token 有效期（秒） */
    private long ttlSeconds = 7200;

    /** 请求头名称 */
    private String header = "Authorization";

    /** 请求头前缀 */
    private String prefix = "Bearer ";

    /** 放行的路径 */
    private List<String> excludePaths = new ArrayList<>();
}
