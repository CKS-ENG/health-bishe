package etu.gzccc.springboot.health.config;

import etu.gzccc.springboot.health.common.BaseContext;
import etu.gzccc.springboot.health.common.BusinessException;
import etu.gzccc.springboot.health.entity.User;
import etu.gzccc.springboot.health.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 管理员权限拦截器：仅 ADMIN 角色可访问被拦截的接口。
 *
 * <p>JwtInterceptor 已把 userId 放入 BaseContext；此处再从数据库读取最新的 role，
 * 避免"角色已被降级但旧 Token 仍带 ADMIN"的越权问题。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInterceptor implements HandlerInterceptor {

    private final UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        Long userId = BaseContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "未登录，请先登录");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        if (!User.ROLE_ADMIN.equals(user.getRole())) {
            throw new BusinessException(403, "无权限访问，仅管理员可操作");
        }
        return true;
    }
}