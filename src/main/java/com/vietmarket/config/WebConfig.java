package com.vietmarket.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.SessionLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import java.util.Locale;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Cho phép trình duyệt truy cập ảnh đã upload.
 * File lưu ở thư mục ./uploads, truy cập qua URL /uploads/...
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${vietmarket.upload-dir:uploads}")
    private String uploadDir;

    @Bean
    public LocaleResolver localeResolver() {
        SessionLocaleResolver resolver = new SessionLocaleResolver();
        resolver.setDefaultLocale(Locale.forLanguageTag("vi"));
        return resolver;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new LogInterceptor()).addPathPatterns("/**")
                .excludePathPatterns("/css/**", "/js/**", "/images/**", "/uploads/**", "/data/**", "/favicon.ico");
        registry.addInterceptor(new AuthInterceptor()).addPathPatterns("/admin/**", "/cs/**", "/seller/**", "/cart/**", "/checkout/**", "/orders/**");
        LocaleChangeInterceptor locale = new LocaleChangeInterceptor();
        locale.setParamName("lang");
        locale.setHttpMethods("GET");
        locale.setIgnoreInvalidLocale(true);
        registry.addInterceptor(locale);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadPath + "/");
    }
}
