package com.example.demo.Config;

import com.example.demo.Entity.*;
import com.example.demo.Repository.NguoiDungRepository;
import com.example.demo.Service.TaiKhoanService;
import java.time.*;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.*;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, TaiKhoanService taiKhoan, UserDetailsService nguoiDung,
                                    @Value("${app.khoa-ghi-nho:}") String khoaGhiNho) throws Exception {
        http.authorizeHttpRequests(a -> a
                .requestMatchers("/", "/san/*", "/san/*/lich", "/dang-nhap", "/dang-ky", "/kich-hoat", "/gui-lai-kich-hoat",
                    "/quen-mat-khau", "/dat-lai-mat-khau", "/anh/**", "/css/**", "/js/**", "/favicon.svg", "/error").permitAll()
                .requestMatchers("/quan-tri/**").hasRole(VaiTro.QUAN_TRI.name())
                .requestMatchers("/chu-san/**").hasRole(VaiTro.CHU_SAN.name())
                .requestMatchers("/khach/**").hasRole(VaiTro.KHACH_THUE.name())
                .anyRequest().authenticated())
            .formLogin(f -> f
                .loginPage("/dang-nhap")
                .usernameParameter("email")
                .passwordParameter("matKhau")
                .successHandler(dangNhapDung(taiKhoan))
                .failureHandler(dangNhapSai(taiKhoan)))
            .rememberMe(r -> r
                .rememberMeParameter("ghiNho")
                .tokenValiditySeconds((int) Duration.ofDays(14).toSeconds())
                .key(khoaGhiNho.isBlank() ? UUID.randomUUID().toString() : khoaGhiNho)
                .userDetailsService(nguoiDung))
            .logout(l -> l.logoutUrl("/dang-xuat").logoutSuccessUrl("/"));
        return http.build();
    }

    private AuthenticationSuccessHandler dangNhapDung(TaiKhoanService taiKhoan) {
        // Quay lại trang đang xem dở (ví dụ trang sân), nếu không có thì về trang chính theo vai trò
        SavedRequestAwareAuthenticationSuccessHandler tiep = new SavedRequestAwareAuthenticationSuccessHandler();
        tiep.setDefaultTargetUrl("/trang-chinh");
        return (req, res, auth) -> {
            taiKhoan.dangNhapDung(auth.getName());
            tiep.onAuthenticationSuccess(req, res, auth);
        };
    }

    private AuthenticationFailureHandler dangNhapSai(TaiKhoanService taiKhoan) {
        return (req, res, loi) -> {
            String ma = "sai";
            if (loi instanceof BadCredentialsException) taiKhoan.dangNhapSai(req.getParameter("email"));
            else if (loi instanceof DisabledException) ma = "chua-kich-hoat";
            else if (loi instanceof AccountExpiredException) ma = "da-khoa";
            else if (loi instanceof LockedException) ma = "khoa-tam";
            res.sendRedirect(req.getContextPath() + "/dang-nhap?loi=" + ma);
        };
    }

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(10); }

    @Bean
    UserDetailsService userDetailsService(NguoiDungRepository repo, Clock dongHo) {
        return email -> repo.findByEmail(TaiKhoanService.chuanHoa(email))
            .filter(n -> n.getTrangThai() != TrangThaiTaiKhoan.DA_XOA)
            .map(n -> User.withUsername(n.getEmail())
                .password(n.getMatKhau())
                .roles(n.getVaiTro().name())
                .disabled(n.getTrangThai() == TrangThaiTaiKhoan.CHO_XAC_THUC)
                .accountExpired(n.getTrangThai() == TrangThaiTaiKhoan.DA_KHOA)
                .accountLocked(n.getKhoaDen() != null && n.getKhoaDen().isAfter(LocalDateTime.now(dongHo)))
                .build())
            .orElseThrow(() -> new UsernameNotFoundException(email));
    }
}
