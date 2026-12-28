package com.example.demo.Config;

import java.time.*;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.*;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
@EnableAsync
public class WebConfig implements WebMvcConfigurer {
    private final NguoiDungInterceptor nguoiDung;

    public WebConfig(NguoiDungInterceptor nguoiDung) {
        this.nguoiDung = nguoiDung;
    }

    @Override
    public void addInterceptors(InterceptorRegistry r) {
        r.addInterceptor(nguoiDung).excludePathPatterns("/css/**", "/js/**", "/anh/**", "/favicon.svg", "/error");
    }

    /** Đồng hồ dùng chung, theo giờ Việt Nam; bài kiểm thử thay bằng đồng hồ chỉnh được. */
    @Configuration
    static class DongHoConfig {
        @Bean
        Clock dongHo() { return Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")); }
    }
}
