package com.example.demo.Config;

import com.example.demo.Entity.*;
import com.example.demo.Repository.NguoiDungRepository;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Nạp người dùng hiện tại vào request "toi"; tài khoản vừa bị khóa hoặc xóa sẽ bị đăng xuất ngay. */
@Component
public class NguoiDungInterceptor implements HandlerInterceptor {
    private final NguoiDungRepository repo;

    public NguoiDungInterceptor(NguoiDungRepository repo) { this.repo = repo; }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) return true;
        NguoiDung n = repo.findByEmail(auth.getName()).orElse(null);
        if (n != null && n.getTrangThai() == TrangThaiTaiKhoan.HOAT_DONG) {
            req.setAttribute("toi", n);
            return true;
        }
        new SecurityContextLogoutHandler().logout(req, res, auth);
        Cookie ghiNho = new Cookie("remember-me", "");
        ghiNho.setPath("/");
        ghiNho.setMaxAge(0);
        res.addCookie(ghiNho);
        res.sendRedirect(req.getContextPath() + "/dang-nhap?loi=da-khoa");
        return false;
    }
}
