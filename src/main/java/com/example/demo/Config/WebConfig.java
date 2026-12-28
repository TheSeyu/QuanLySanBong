package com.example.demo.Config;

import com.example.demo.Service.TepService;
import java.time.*;
import org.springframework.context.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.scheduling.annotation.*;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
@EnableAsync
@EnableScheduling
public class WebConfig implements WebMvcConfigurer {
    private final TepService tep;
    private final NguoiDungInterceptor nguoiDung;

    public WebConfig(TepService tep, NguoiDungInterceptor nguoiDung) {
        this.tep = tep;
        this.nguoiDung = nguoiDung;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry r) {
        r.addResourceHandler("/anh/**").addResourceLocations(tep.getThuMucCongKhai().toUri().toString().replaceAll("/*$", "/"))
            .setCacheControl(CacheControl.maxAge(Duration.ofDays(30)));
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
