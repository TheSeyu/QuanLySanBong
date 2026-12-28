package com.example.demo.Controller;

import com.example.demo.Entity.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

/** Đưa người dùng về trang chính theo vai trò. */
@Controller
public class HomeController {

    @GetMapping("/trang-chinh")
    public String trangChinh(@RequestAttribute NguoiDung toi) {
        return switch (toi.getVaiTro()) {
            case QUAN_TRI -> "redirect:/quan-tri/tong-quan";
            case CHU_SAN -> "redirect:/chu-san/dat-san";
            case KHACH_THUE -> "redirect:/";
        };
    }
}
