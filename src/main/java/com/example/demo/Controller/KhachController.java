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

/** Chức năng của khách thuê: đặt sân, trả cọc, hủy và đánh giá. */
@Controller
@RequestMapping("/khach")
public class KhachController {
    private final DatSanService datSan;
    private final DatSanRepository repo;
    private final Clock dongHo;

    public KhachController(DatSanService datSan, DatSanRepository repo, Clock dongHo) {
        this.datSan = datSan;
        this.repo = repo;
        this.dongHo = dongHo;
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
        model.addAttribute("coTheHuy", datSan.coTheHuy(d));
        model.addAttribute("phanTramHoan", datSan.phanTramHoan(d));
        model.addAttribute("phuongThuc", DatSanService.phuongThucNhan(d.getSan().getChuSan()));
        model.addAttribute("conGiay", d.getHanCoc() == null ? 0 : Math.max(0, Duration.between(LocalDateTime.now(dongHo), d.getHanCoc()).toSeconds()));
        return "khach/chi-tiet";
    }

    @PostMapping("/dat-san/{id}/coc")
    public String coc(@PathVariable Long id, @RequestAttribute NguoiDung toi, @RequestParam(required = false) PhuongThuc phuongThuc,
                      @RequestParam(required = false) String ghiChu, @RequestParam(defaultValue = "false") boolean daChuyen,
                      RedirectAttributes ra) {
        if (phuongThuc == null) throw new NghiepVuException("Vui lòng chọn phương thức thanh toán");
        if (!daChuyen) throw new NghiepVuException("Vui lòng đánh dấu xác nhận đã chuyển tiền");
        datSan.baoDaChuyenCoc(id, toi, phuongThuc, ghiChu);
        ra.addFlashAttribute("thanhCong", "Đã ghi nhận. Chủ sân sẽ kiểm tra và xác nhận tiền cọc.");
        return "redirect:/khach/dat-san/" + id;
    }

    @PostMapping("/dat-san/{id}/huy")
    public String huy(@PathVariable Long id, @RequestAttribute NguoiDung toi, RedirectAttributes ra) {
        datSan.huy(id, toi);
        ra.addFlashAttribute("thanhCong", "Đã hủy lịch đặt sân.");
        return "redirect:/khach/dat-san/" + id;
    }

    @PostMapping("/dat-san/{id}/danh-gia")
    public String danhGia(@PathVariable Long id, @RequestAttribute NguoiDung toi, @RequestParam(required = false) Integer soSao,
                          @RequestParam(required = false) String nhanXet, RedirectAttributes ra) {
        datSan.danhGia(id, toi, soSao, nhanXet);
        ra.addFlashAttribute("thanhCong", "Cảm ơn bạn đã đánh giá sân.");
        return "redirect:/khach/dat-san/" + id;
    }
}
