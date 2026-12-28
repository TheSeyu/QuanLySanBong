package com.example.demo.Controller;

import com.example.demo.Entity.*;
import com.example.demo.Repository.DanhGiaRepository;
import com.example.demo.Service.*;
import java.time.*;
import java.util.stream.IntStream;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/** Các trang công khai: tìm sân, xem chi tiết và lịch trống. */
@Controller
public class HomeController {
    private final SanBongService san;
    private final DanhGiaRepository danhGiaRepo;
    private final Clock dongHo;

    public HomeController(SanBongService san, DanhGiaRepository danhGiaRepo, Clock dongHo) {
        this.san = san;
        this.danhGiaRepo = danhGiaRepo;
        this.dongHo = dongHo;
    }

    @GetMapping("/trang-chinh")
    public String trangChinh(@RequestAttribute NguoiDung toi) {
        return switch (toi.getVaiTro()) {
            case QUAN_TRI -> "redirect:/quan-tri/tong-quan";
            case CHU_SAN -> "redirect:/chu-san/dat-san";
            case KHACH_THUE -> "redirect:/";
        };
    }

    @GetMapping("/")
    public String home(@RequestParam(required = false) String ten, @RequestParam(required = false) String diaDiem,
                       @RequestParam(required = false) Integer loai, @RequestParam(required = false) Integer giaTu,
                       @RequestParam(required = false) Integer giaDen,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay,
                       @RequestParam(required = false) String gio, Model model) {
        var tieuChi = new SanBongService.TieuChi(ten, diaDiem, loai, giaTu, giaDen, ngay, gio);
        model.addAttribute("t", tieuChi);
        model.addAttribute("dsSan", san.timKiem(tieuChi));
        model.addAttribute("homNay", LocalDate.now(dongHo));
        return "trang-chu";
    }

    @GetMapping("/san/{id}")
    public String chiTiet(@PathVariable Long id, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay,
                          Model model) {
        napLich(id, ngay, model);
        model.addAttribute("danhGia", danhGiaRepo.cuaSan(id, PageRequest.of(0, 20)));
        return "san-chi-tiet";
    }

    /** Riêng phần lịch, để trang tự cập nhật mỗi 2 giây. */
    @GetMapping("/san/{id}/lich")
    public String lich(@PathVariable Long id, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay,
                       Model model) {
        napLich(id, ngay, model);
        return "san-chi-tiet :: lich";
    }

    /** Trang này cần đăng nhập, nhờ vậy khách được đưa về đúng sân đang xem sau khi đăng nhập. */
    @GetMapping("/san/{id}/dat")
    public String canDangNhap(@PathVariable Long id, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay) {
        return "redirect:/san/" + id + "?ngay=" + ngay;
    }

    private void napLich(Long id, LocalDate ngay, Model model) {
        SanBong s = san.congKhai(id);
        LocalDate homNay = LocalDate.now(dongHo), cuoi = homNay.plusDays(SanBongService.DAT_TRUOC_TOI_DA);
        LocalDate chon = ngay == null || ngay.isBefore(homNay) || ngay.isAfter(cuoi) ? homNay : ngay;
        LocalDate dau = chon.isAfter(homNay.plusDays(6)) ? chon.minusDays(3) : homNay;
        var lich = san.lich(s, chon);
        model.addAttribute("san", s);
        model.addAttribute("ngay", chon);
        model.addAttribute("homNay", homNay);
        model.addAttribute("ngayCuoi", cuoi);
        model.addAttribute("cacNgay", IntStream.range(0, 7).mapToObj(dau::plusDays).filter(d -> !d.isAfter(cuoi)).toList());
        model.addAttribute("lich", lich);
        model.addAttribute("conTrong", lich.stream().anyMatch(SanBongService.Slot::isTrong));
    }
}
