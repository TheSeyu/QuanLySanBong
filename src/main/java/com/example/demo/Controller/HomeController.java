package com.example.demo.Controller;

import com.example.demo.Entity.NguoiDung;
import com.example.demo.Repository.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class HomeController {
    private final NguoiDungRepository nguoiDungRepo;
    private final SanBongRepository sanRepo;
    private final PasswordEncoder encoder;

    public HomeController(NguoiDungRepository n, SanBongRepository s, PasswordEncoder e) {
        this.nguoiDungRepo = n;
        this.sanRepo = s;
        this.encoder = e;
    }

    @GetMapping("/")
    public String home(Authentication auth) {
        boolean laChuSan = auth.getAuthorities().stream()
            .anyMatch(a -> "ROLE_CHU_SAN".equals(a.getAuthority()));
        return laChuSan ? "redirect:/chu-san/san" : "redirect:/khach/san";
    }

    @GetMapping("/dang-nhap")
    public String dangNhap() { return "dang-nhap"; }

    @GetMapping("/dang-ky")
    public String formDangKy() { return "dang-ky"; }

    @PostMapping("/dang-ky")
    public String dangKy(@RequestParam String username, @RequestParam String password) {
        if (nguoiDungRepo.findByTenDangNhap(username).isPresent()) {
            return "redirect:/dang-ky?trung";
        }
        nguoiDungRepo.save(new NguoiDung(username, encoder.encode(password), "KHACH"));
        return "redirect:/dang-nhap?moi";
    }

    @GetMapping("/khach/san")
    public String xemSan(Model model) {
        model.addAttribute("dsSan", sanRepo.findAll());
        return "khach";
    }
}