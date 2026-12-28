package com.example.demo.Controller;

import com.example.demo.Entity.*;
import com.example.demo.Repository.*;
import com.example.demo.Service.*;
import java.nio.file.*;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Chức năng của quản trị viên. */
@Controller
@RequestMapping("/quan-tri")
public class QuanTriController {
    private final SanBongService san;
    private final TepService tep;
    private final SanBongRepository sanRepo;

    public QuanTriController(SanBongService san, TepService tep, SanBongRepository sanRepo) {
        this.san = san;
        this.tep = tep;
        this.sanRepo = sanRepo;
    }

    // ----- Duyệt sân -----

    @GetMapping("/duyet-san")
    public String duyetSan(Model model) {
        model.addAttribute("ds", sanRepo.theoTrangThai(TrangThaiSan.CHO_DUYET));
        return "quan-tri/duyet-san";
    }

    @GetMapping("/san/{id}/giay-phep")
    public ResponseEntity<Resource> giayPhep(@PathVariable Long id) {
        String ten = sanRepo.findById(id).map(SanBong::getGiayPhep).orElseThrow(KhongTimThayException::new);
        Path p = tep.giayPhep(ten);
        if (!Files.exists(p)) throw new KhongTimThayException();
        return ResponseEntity.ok().contentType(MediaTypeFactory.getMediaType(ten).orElse(MediaType.APPLICATION_OCTET_STREAM))
            .body(new FileSystemResource(p));
    }

    @PostMapping("/san/{id}/duyet")
    public String duyet(@PathVariable Long id, @RequestAttribute NguoiDung toi, RedirectAttributes ra) {
        san.duyet(id, toi);
        ra.addFlashAttribute("thanhCong", "Đã duyệt sân");
        return "redirect:/quan-tri/duyet-san";
    }

    @PostMapping("/san/{id}/tu-choi")
    public String tuChoi(@PathVariable Long id, @RequestAttribute NguoiDung toi, @RequestParam(required = false) String lyDo, RedirectAttributes ra) {
        san.tuChoi(id, toi, lyDo);
        ra.addFlashAttribute("thanhCong", "Đã từ chối sân");
        return "redirect:/quan-tri/duyet-san";
    }
}
