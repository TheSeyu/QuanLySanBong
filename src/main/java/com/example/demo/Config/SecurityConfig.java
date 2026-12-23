package com.example.demo.Config;

import com.example.demo.Entity.NguoiDung;
import com.example.demo.Repository.NguoiDungRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(a -> a
                .requestMatchers("/dang-nhap", "/dang-ky", "/error").permitAll()
                .requestMatchers("/chu-san/**").hasRole("CHU_SAN")
                .requestMatchers("/khach/**").hasRole("KHACH")
                .anyRequest().authenticated())
            .formLogin(f -> f
                .loginPage("/dang-nhap")
                .defaultSuccessUrl("/", true)
                .permitAll())
            .logout(l -> l.logoutSuccessUrl("/dang-nhap"));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService userDetailsService(NguoiDungRepository repo) {
        return ten -> repo.findByTenDangNhap(ten)
            .map(n -> User.withUsername(n.getTenDangNhap())
                .password(n.getMatKhau())
                .roles(n.getVaiTro())
                .build())
            .orElseThrow(() -> new UsernameNotFoundException(ten));
    }

    // Tạo sẵn tài khoản chủ sân: chusan / 123456
    @Bean
    CommandLineRunner taoChuSan(NguoiDungRepository repo, PasswordEncoder encoder) {
        return args -> {
            if (repo.findByTenDangNhap("chusan").isEmpty()) {
                repo.save(new NguoiDung("chusan", encoder.encode("123456"), "CHU_SAN"));
            }
        };
    }
}