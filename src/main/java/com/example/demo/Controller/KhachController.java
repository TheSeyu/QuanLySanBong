package com.example.demo.Controller;

import com.example.demo.Entity.*;
import com.example.demo.Repository.DatSanRepository;
import com.example.demo.Service.*;
import java.time.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Chức năng của khách thuê. */
@Controller
@RequestMapping("/khach")
public class KhachController {
    private final DatSanService datSan;
    private final DatSanRepository repo;

    public KhachController(DatSanService datSan, DatSanRepository repo) {
        this.datSan = datSan;
        this.repo = repo;
    }

    @PostMapping("/dat-san")
    public String dat(@RequestAttribute NguoiDung toi, @RequestParam Long sanId,
                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay,
                      @RequestParam(required = false) Integer batDau, @RequestParam(required = false) String ghiChu,
                      @RequestParam(required = false) Integer soNguoi, RedirectAttributes ra) {
        if (batDau == null) throw new NghiepVuException("Vui lòng chọn một khung giờ");
        DatSan d = datSan.dat(toi, sanId, ngay, batDau, ghiChu, soNguoi);
        ra.addFlashAttribute("thanhCong", "Đặt sân thành công, chờ chủ sân xác nhận.");
        return "redirect:/khach/dat-san/" + d.getId();
    }

    @GetMapping("/lich-su")
    public String lichSu(@RequestAttribute NguoiDung toi, Model model) {
        model.addAttribute("ds", repo.cuaKhach(toi.getId()));
        return "khach/lich-su";
    }

    @GetMapping("/dat-san/{id}")
    public String chiTiet(@PathVariable Long id, @RequestAttribute NguoiDung toi, Model model) {
        DatSan d = repo.chiTiet(id).filter(x -> x.getKhach().getId().equals(toi.getId())).orElseThrow(KhongTimThayException::new);
        model.addAttribute("d", d);
        return "khach/chi-tiet";
    }
}
