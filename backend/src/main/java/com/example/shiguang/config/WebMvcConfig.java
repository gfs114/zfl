package com.example.shiguang.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * Web MVC 配置：仅把「公开目录」storage/uploads 映射为 /uploads/** 静态资源。
 * 高清无水印原图所在的 storage/protected 目录不做静态暴露，只能经鉴权接口流式下载，防止被白嫖。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${app.storage.uploads-path}")
    private String uploadsPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 解析为绝对路径并转为 file: URI，确保本地磁盘目录可被静态访问
        String location = Paths.get(uploadsPath).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }
}