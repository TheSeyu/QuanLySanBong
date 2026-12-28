package com.example.demo.Controller;

import com.example.demo.Entity.NguoiDung;
import com.example.demo.Repository.ThongBaoRepository;
import com.example.demo.Service.NghiepVuException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Dữ liệu có mặt ở mọi trang và cách trả lỗi nghiệp vụ về trang đang đứng. */
@ControllerAdvice
public class XuLyChung {
    private final ThongBaoRepository thongBaoRepo;

    public XuLyChung(ThongBaoRepository thongBaoRepo) { this.thongBaoRepo = thongBaoRepo; }

    @ModelAttribute
    public void chung(HttpServletRequest req, Model model) {
        NguoiDung toi = (NguoiDung) req.getAttribute("toi");
        model.addAttribute("toi", toi);
        model.addAttribute("soThongBao", toi == null ? 0 : thongBaoRepo.countByNguoiNhanIdAndDaDocFalse(toi.getId()));
        model.addAttribute("duongDan", req.getRequestURI());
    }

    @ExceptionHandler(NghiepVuException.class)
    public String nghiepVu(NghiepVuException e, HttpServletRequest req, RedirectAttributes ra) {
        ra.addFlashAttribute("loi", e.getMessage());
        return "redirect:" + trangTruoc(req);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String tepQuaLon(HttpServletRequest req, RedirectAttributes ra) {
        ra.addFlashAttribute("loi", "Tệp quá lớn, mỗi tệp tối đa 5MB");
        return "redirect:" + trangTruoc(req);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String trungDuLieu(HttpServletRequest req, RedirectAttributes ra) {
        ra.addFlashAttribute("loi", "Không thể lưu dữ liệu, vui lòng thử lại");
        return "redirect:" + trangTruoc(req);
    }

    /** Chỉ lấy phần đường dẫn của Referer nên không thể bị dẫn sang trang khác. */
    private static String trangTruoc(HttpServletRequest req) {
        try {
            URI u = URI.create(req.getHeader("Referer"));
            String p = u.getRawPath();
            if (p == null || !p.startsWith("/") || p.startsWith("//")) return "/";
            // Trang GET tự gây lỗi thì không quay lại chính nó để tránh lặp vô hạn
            if ("GET".equals(req.getMethod()) && p.equals(req.getRequestURI())) return "/";
            return p + (u.getRawQuery() == null ? "" : "?" + u.getRawQuery());
        } catch (IllegalArgumentException | NullPointerException e) {
            return "/";
        }
    }
}
