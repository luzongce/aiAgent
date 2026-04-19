package lzc.agent.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lzc.agent.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 认证拦截器 - 验证用户 Token
 */
@Slf4j
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final UserService userService;

    public AuthInterceptor(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String token = request.getHeader("Authorization");
        
        // 如果没有 Token，尝试从参数中获取
        if (token == null || token.isBlank()) {
            token = request.getParameter("token");
        }

        if (token == null || token.isBlank()) {
            log.warn("缺少认证 Token: {}", request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"error\":\"未授权，请先登录\",\"code\":401}");
            return false;
        }

        // 验证 Token
        String userId = userService.validateToken(token);
        if (userId == null) {
            log.warn("Token 无效：{}", token);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"error\":\"Token 已过期或无效\",\"code\":401}");
            return false;
        }

        // 将用户 ID 存入请求属性，供后续使用
        request.setAttribute("userId", userId);
        
        // 可选：记录访问日志
        log.debug("用户认证成功 - userId: {}, path: {}", userId, request.getRequestURI());
        
        return true;
    }
}
