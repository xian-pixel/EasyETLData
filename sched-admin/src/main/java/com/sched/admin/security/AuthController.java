package com.sched.admin.security;

import com.sched.entity.dto.vo.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 开发用 Token 发放接口。
 * 生产环境请删除或替换成真正的登录校验（用户名密码 / JWT 等）。
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "sched.security.dev-user-id")
public class AuthController {

    private final TokenService tokenService;

    @Value("${sched.security.dev-user-id}")
    private Long devUserId;

    /** 开发调试：直接为用户签发 Token */
    @PostMapping("/token")
    public Result<Map<String, Object>> token(
            @RequestParam(required = false) Long userId) {
        Long target = userId == null ? devUserId : userId;
        String token = tokenService.issue(target);
        return Result.success(Map.of(
                "token", token,
                "expiresIn", tokenService.getClass() == null ? 0 : 0
        ));
    }

    /** 登出：使当前 Token 在 Redis 中立即失效 */
    @PostMapping("/logout")
    public Result<Void> logout(
            @RequestParam(name = "token", required = false) String token) {
        tokenService.revoke(token);
        return Result.success(null);
    }
}
