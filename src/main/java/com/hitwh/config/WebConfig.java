package com.hitwh.config;

import com.hitwh.interceptor.LoginInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(org.springframework.web.servlet.config.annotation.InterceptorRegistry registry) {
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns("/users/register", "/users/login", "/admin/login","/tickets/page","/swagger-ui/**",
                        "/swagger-ui.html",
                        "/v2/api-docs",        // Knife4j核心路径
                        "/v3/api-docs/**",
                        "/doc.html",           // Knife4j默认访问地址
                        "/webjars/**",
                        "/knife4j/**","/swagger-resources/**",
                        "/swagger-resources",
                        "/favicon.ico", "/cxhl/v3/api-docs/**", // 加上上下文路径
                        "/v3/api-docs/**");
    }

}
