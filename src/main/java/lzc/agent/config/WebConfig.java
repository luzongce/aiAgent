package lzc.agent.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置类 - 注册拦截器
 */
@Slf4j
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final RateLimitInterceptor rateLimitInterceptor;

    public WebConfig(AuthInterceptor authInterceptor, RateLimitInterceptor rateLimitInterceptor) {
        this.authInterceptor = authInterceptor;
        this.rateLimitInterceptor = rateLimitInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 认证拦截器 - 对所有 API 请求生效
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/login",      // 登录接口放行
                        "/api/auth/register",   // 注册接口放行
                        "/api/auth/logout",     // 登出接口放行
                        "/api/health",          // 健康检查放行
                        "/api/history/**",      // 历史记录接口放行（公开）
                        "/api/audit/**",        // 审计日志接口放行（公开）
                        "/api/model/**",        // 模型管理接口放行（公开）
                        "/api/cache/**",        // 缓存管理接口放行（公开）
                        "/api/metrics/**"       // 监控指标接口放行（公开）
                );

        // 限流拦截器 - 对提问接口限流
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/java-agent/**");
    }
}
