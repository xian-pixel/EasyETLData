package com.sched.admin.security;

import com.sched.core.support.BizException;
import com.sched.core.support.CurrentUserProvider;
import com.sched.enmu.ResultValue;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
@Primary
@ConditionalOnProperty(name = "sched.security.token.enabled", havingValue = "true")
public class TokenCurrentUserProvider implements CurrentUserProvider {

    @Override
    public Long currentUserId() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            throw new BizException(ResultValue.NOT_LOGGED_IN);
        }

        HttpServletRequest request = attributes.getRequest();
        Object userId = request.getAttribute(AuthInterceptor.CURRENT_USER_ID);
        if (userId == null) {
            throw new BizException(ResultValue.NOT_LOGGED_IN);
        }
        return (Long) userId;
    }
}
