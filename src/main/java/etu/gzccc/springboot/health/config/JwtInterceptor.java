package etu.gzccc.springboot.health.config;

import etu.gzccc.springboot.health.common.BaseContext;
import etu.gzccc.springboot.health.common.BusinessException;
import etu.gzccc.springboot.health.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 登录拦截器：校验请求头中的 Token，并把 userId 放入 BaseContext
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 放行 CORS 预检请求
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String token = jwtUtil.getToken(request);
        if (token == null) {
            throw new BusinessException(401, "未登录，请先登录");
        }
        BaseContext.setUserId(jwtUtil.getUserId(token));
        BaseContext.setRole(jwtUtil.getRole(token));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        BaseContext.clear();
    }
}