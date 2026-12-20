package com.sandy.ruankao.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 跨域与登录拦截配置。
 *
 * @author zoujunke
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
  private static final String ANY_ORIGIN = "*";
  @Value("${app.web.origins:}")
  private String origins;

  private final AuthInterceptor authInterceptor;
  private final AdminInterceptor adminInterceptor;

  public WebConfig(AuthInterceptor authInterceptor, AdminInterceptor adminInterceptor) {
    this.authInterceptor = authInterceptor;
    this.adminInterceptor = adminInterceptor;
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    if (origins.trim().isEmpty()) {
      return;
    }
    if (origins.contains(ANY_ORIGIN)) {
      throw new IllegalArgumentException("跨域来源必须明确指定");
    }
    registry.addMapping("/**")
        .allowedOrigins(origins.split(","))
        .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        .allowedHeaders("Authorization", "Content-Type", "X-Trace-Id")
        .exposedHeaders("X-Trace-Id");
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    // 仅放行登录、注册、软件信息及错误处理入口。
    registry
        .addInterceptor(authInterceptor)
        .addPathPatterns("/**")
        .excludePathPatterns("/auth/login", "/auth/register", "/software/info", "/error");
    registry.addInterceptor(adminInterceptor).addPathPatterns("/admin/**");
  }
}
