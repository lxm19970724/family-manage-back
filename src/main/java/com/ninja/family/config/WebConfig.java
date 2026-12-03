package com.ninja.family.config;

import com.ninja.family.security.AuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final AuthInterceptor authInterceptor;

    @Value("${platform.cors-allowed-origins:http://localhost:5173,http://127.0.0.1:5173}")
    private String corsAllowedOrigins;

    @Value("${family.upload-dir:./uploads}")
    private String uploadDir;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                // 上传的图片通过 <img src> 访问，无法携带 Authorization 头，需排除鉴权
                .excludePathPatterns("/api/auth/login", "/api/auth/health", "/api/region/tree", "/api/files/**");
    }

    /** 本地上传文件（家族头像、申请附件）通过 /api/files/** 对外提供读取 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path avatarRoot = Paths.get(uploadDir, "avatars").toAbsolutePath().normalize();
        registry.addResourceHandler("/api/files/avatars/**")
                .addResourceLocations("file:" + avatarRoot.toString() + "/");
        Path applyRoot = Paths.get(uploadDir, "applications").toAbsolutePath().normalize();
        registry.addResourceHandler("/api/files/applications/**")
                .addResourceLocations("file:" + applyRoot.toString() + "/");
        Path momentRoot = Paths.get(uploadDir, "moments").toAbsolutePath().normalize();
        registry.addResourceHandler("/api/files/moments/**")
                .addResourceLocations("file:" + momentRoot.toString() + "/");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String[] origins = corsAllowedOrigins == null ? new String[0]
                : java.util.Arrays.stream(corsAllowedOrigins.split(","))
                    .map(String::trim).filter(s -> !s.isEmpty()).toArray(String[]::new);
        // 白名单为空则不注册任何跨域来源；生产须显式配置，不再使用 *
        if (origins.length == 0) return;
        registry.addMapping("/api/**")
                .allowedOrigins(origins)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("Authorization", "Content-Type")
                .exposedHeaders("Authorization")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
