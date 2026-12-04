package com.sched.admin.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sched.core.support.BizException;
import com.sched.entity.dto.vo.Result;
import com.sched.enmu.ResultValue;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    public static final String CURRENT_USER_ID = "sched.currentUserId";

    private final SecurityProperties properties;
    private final TokenService tokenService;
    private final ObjectMapper objectMapper;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
        if (!properties.isEnabled()) {
            return true;
        }
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String path = request.getRequestURI();
        boolean excluded = properties.getExcludePaths().stream()
                .anyMatch(pattern -> pathMatcher.match(pattern, path));
        if (excluded) {
            return true;
        }

        String raw = request.getHeader(properties.getHeader());
        String token = tokenService.extract(raw);
        if (token == null) {
            writeFail(response, ResultValue.NOT_LOGGED_IN);
            return false;
        }

        try {
            Long userId = tokenService.verify(token);
            request.setAttribute(CURRENT_USER_ID, userId);
            return true;
        } catch (BizException e) {
            if (e.getCode() != null && e.getCode().equals(ResultValue.TOKEN_EXPIRED.getCode())) {
                writeFail(response, ResultValue.TOKEN_EXPIRED);
            } else {
                writeFail(response, ResultValue.TOKEN_INVALID);
            }
            return false;
        } catch (Exception e) {
            writeFail(response, ResultValue.SYSTEM_ERROR);
            return false;
        }
    }

    private void writeFail(HttpServletResponse response, ResultValue resultValue) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(
                Result.fail(resultValue.getCode(), resultValue.getMsg())
        ));
    }
}
