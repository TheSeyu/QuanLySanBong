package com.example.demo.Controller;

import com.example.demo.Entity.*;
import com.example.demo.Form.SanBongForm;
import com.example.demo.Repository.*;
import com.example.demo.Service.*;
import jakarta.validation.Valid;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Chức năng của chủ sân: sân, lịch, yêu cầu đặt, thanh toán và doanh thu. */
@Controller
@RequestMapping("/chu-san")
public class ChuSanController {
    private final SanBongService san;
    private final DatSanService datSan;
    private final BaoCaoService baoCao;
    private final DatSanRepository datRepo;
    private final KhungGiaRepository giaRepo;
    private final LichKhoaRepository khoaRepo;
    private final Clock dongHo;

    public ChuSanController(SanBongService san, DatSanService datSan, BaoCaoService baoCao, DatSanRepository datRepo,
                            KhungGiaRepository giaRepo, LichKhoaRepository khoaRepo, Clock dongHo) {
        this.san = san;
        this.datSan = datSan;
        this.baoCao = baoCao;
        this.datRepo = datRepo;
        this.giaRepo = giaRepo;
        this.khoaRepo = khoaRepo;
        this.dongHo = dongHo;
    }

    // ----- Thông tin sân -----

    @GetMapping("/san")
    public String danhSach(@RequestAttribute NguoiDung toi, Model model) {
        model.addAttribute("dsSan", san.cuaChuSan(toi.getId()));
        model.addAttribute("toiDa", SanBongService.SO_SAN_TOI_DA);
        return "chu-san/san";
    }

    @GetMapping("/san/them")
    public String formThem(Model model) {
        model.addAttribute("form", new SanBongForm());
        return "chu-san/san-form";
    }

    @PostMapping("/san/them")
    public String them(@RequestAttribute NguoiDung toi, @Valid @ModelAttribute("form") SanBongForm form, BindingResult kq,
                       @RequestParam(required = false) MultipartFile anh, @RequestParam(required = false) MultipartFile giayPhep,
                       Model model, RedirectAttributes ra) {
        if (kq.hasErrors()) return "chu-san/san-form";
        try {
            san.them(toi, form, anh, giayPhep);
        } catch (NghiepVuException e) {
            model.addAttribute("loi", e.getMessage());
            return "chu-san/san-form";
        }
        ra.addFlashAttribute("thanhCong", "Thêm sân thành công. Sân sẽ hiển thị sau khi quản trị viên duyệt.");
        return "redirect:/chu-san/san";
    }

    @GetMapping("/san/{id}/sua")
    public String formSua(@PathVariable Long id, @RequestAttribute NguoiDung toi, Model model) {
        SanBong s = san.sanCuaToi(id, toi);
        model.addAttribute("san", s);
        model.addAttribute("form", SanBongForm.tu(s));
        return "chu-san/san-form";
    }

    @PostMapping("/san/{id}/sua")
    public String sua(@PathVariable Long id, @RequestAttribute NguoiDung toi, @Valid @ModelAttribute("form") SanBongForm form,
                      BindingResult kq, @RequestParam(required = false) MultipartFile anh,
                      @RequestParam(required = false) MultipartFile giayPhep, Model model, RedirectAttributes ra) {
        if (kq.hasErrors()) {
            model.addAttribute("san", san.sanCuaToi(id, toi));
            return "chu-san/san-form";
        }
        san.sua(id, toi, form, anh, giayPhep);
        ra.addFlashAttribute("thanhCong", "Cập nhật sân thành công");
        return "redirect:/chu-san/san";
    }

    @PostMapping("/san/{id}/dong-mo")
    public String dongMo(@PathVariable Long id, @RequestAttribute NguoiDung toi) {
        san.dongMo(id, toi);
        return "redirect:/chu-san/san";
    }

    @PostMapping("/san/{id}/xoa")
    public String xoa(@PathVariable Long id, @RequestAttribute NguoiDung toi, RedirectAttributes ra) {
        san.xoa(id, toi);
        ra.addFlashAttribute("thanhCong", "Xóa sân thành công");
        return "redirect:/chu-san/san";
    }

    // ----- Lịch sân -----

    @GetMapping("/san/{id}/lich")
    public String lich(@PathVariable Long id, @RequestAttribute NguoiDung toi,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay, Model model) {
        SanBong s = san.sanCuaToi(id, toi);
        LocalDate homNay = LocalDate.now(dongHo), chon = ngay == null ? homNay : ngay;
        model.addAttribute("san", s);
        model.addAttribute("ngay", chon);
        model.addAttribute("homNay", homNay);
        model.addAttribute("lich", san.lich(s, chon));
        model.addAttribute("bangGia", giaRepo.findBySanIdOrderByPhutTu(id));
        List<LichKhoa> khoa = khoaRepo.findBySanIdAndNgayGreaterThanEqualOrderByNgayAscPhutBatDauAsc(id, homNay);
        model.addAttribute("ngayNghi", khoa.stream().filter(LichKhoa::isCaNgay).toList());
        model.addAttribute("nghiHomChon", khoa.stream().anyMatch(k -> k.isCaNgay() && k.getNgay().equals(chon)));
        return "chu-san/lich";
    }

    @PostMapping("/san/{id}/gio")
    public String gio(@PathVariable Long id, @RequestAttribute NguoiDung toi, @RequestParam String gioMo, @RequestParam String gioDong,
                      @RequestParam int thoiLuong, @RequestParam int phanTramCoc, RedirectAttributes ra) {
        san.cauHinhGio(id, toi, gioMo, gioDong, thoiLuong, phanTramCoc);
        return veLich(id, null, ra, "Đã lưu giờ hoạt động");
    }

    @PostMapping("/san/{id}/gia")
    public String themGia(@PathVariable Long id, @RequestAttribute NguoiDung toi, @RequestParam String tuGio,
                          @RequestParam String denGio, @RequestParam int gia, RedirectAttributes ra) {
        san.themGia(id, toi, tuGio, denGio, gia);
        return veLich(id, null, ra, "Đã thêm giá theo khung giờ");
    }

    @PostMapping("/san/{id}/gia/{giaId}/xoa")
    public String xoaGia(@PathVariable Long id, @PathVariable Long giaId, @RequestAttribute NguoiDung toi, RedirectAttributes ra) {
        san.xoaGia(id, toi, giaId);
        return veLich(id, null, ra, "Đã xóa giá riêng");
    }

    @PostMapping("/san/{id}/khoa")
    public String khoa(@PathVariable Long id, @RequestAttribute NguoiDung toi, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay,
                       @RequestParam(defaultValue = "0") int batDau, @RequestParam(defaultValue = "1440") int ketThuc, RedirectAttributes ra) {
        san.khoaKhung(id, toi, ngay, batDau, ketThuc);
        return veLich(id, ngay, ra, batDau == 0 && ketThuc == 1440 ? "Đã đánh dấu ngày nghỉ" : "Đã khóa khung giờ");
    }

    @PostMapping("/san/{id}/mo")
    public String mo(@PathVariable Long id, @RequestAttribute NguoiDung toi, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay,
                     @RequestParam(defaultValue = "0") int batDau, @RequestParam(defaultValue = "1440") int ketThuc, RedirectAttributes ra) {
        san.moKhung(id, toi, ngay, batDau, ketThuc);
        return veLich(id, ngay, ra, "Đã mở lại lịch");
    }

    private static String veLich(Long id, LocalDate ngay, RedirectAttributes ra, String thongBao) {
        ra.addFlashAttribute("thanhCong", thongBao);
        return "redirect:/chu-san/san/" + id + "/lich" + (ngay == null ? "" : "?ngay=" + ngay);
    }

    // ----- Yêu cầu đặt sân -----

    @GetMapping("/dat-san")
    public String datSan(@RequestAttribute NguoiDung toi, @RequestParam(required = false) TrangThaiDat trangThai, Model model) {
        List<DatSan> ds = datRepo.cuaChuSan(toi.getId());
        model.addAttribute("demTheoTrangThai", ds.stream().collect(Collectors.groupingBy(d -> d.getTrangThai().name(), Collectors.counting())));
        model.addAttribute("tongSo", ds.size());
        model.addAttribute("ds", ds.stream().filter(d -> trangThai == null || d.getTrangThai() == trangThai).toList());
        model.addAttribute("chon", trangThai);
        model.addAttribute("cacTrangThai", TrangThaiDat.values());
        return "chu-san/dat-san";
    }

    @PostMapping("/dat-san/{id}/xac-nhan")
    public String xacNhan(@PathVariable Long id, @RequestAttribute NguoiDung toi, RedirectAttributes ra) {
        datSan.xacNhan(id, toi);
        ra.addFlashAttribute("thanhCong", "Đã xác nhận. Khách có 30 phút để chuyển cọc.");
        return "redirect:/chu-san/dat-san";
    }

    @PostMapping("/dat-san/{id}/tu-choi")
    public String tuChoi(@PathVariable Long id, @RequestAttribute NguoiDung toi, @RequestParam(required = false) String lyDo, RedirectAttributes ra) {
        datSan.tuChoi(id, toi, lyDo);
        ra.addFlashAttribute("thanhCong", "Đã từ chối yêu cầu đặt sân.");
        return "redirect:/chu-san/dat-san";
    }

    // ----- Thanh toán -----

    @GetMapping("/thanh-toan")
    public String thanhToan(@RequestAttribute NguoiDung toi, Model model) {
        List<DatSan> ds = datRepo.cuaChuSan(toi.getId());
        LocalDateTime luc = LocalDateTime.now(dongHo);
        List<DatSan> choXacMinh = ds.stream().filter(d -> d.getNhanCocLuc() == null
            && (d.getBaoCocLuc() != null || d.getTrangThai() == TrangThaiDat.CHO_COC)).toList();
        List<DatSan> choHoan = ds.stream().filter(d -> d.getTrangThaiHoan() == TrangThaiHoan.CHO_HOAN && d.getNhanCocLuc() != null).toList();
        List<DatSan> congNo = ds.stream().filter(d -> d.getThuDuLuc() == null && d.getNhanCocLuc() != null
            && (d.getTrangThai() == TrangThaiDat.HOAN_THANH || d.getTrangThai() == TrangThaiDat.DA_DAT_COC)
            && !luc.isBefore(d.getBatDau())).toList();
        model.addAttribute("choXacMinh", choXacMinh);
        model.addAttribute("choHoan", choHoan);
        model.addAttribute("congNo", congNo);
        model.addAttribute("tongNo", congNo.stream().mapToLong(DatSan::getConLai).sum());
        model.addAttribute("daNhan", ds.stream().filter(d -> d.getNhanCocLuc() != null)
            .sorted(Comparator.comparing(DatSan::getNhanCocLuc).reversed()).limit(50).toList());
        return "chu-san/thanh-toan";
    }

    @PostMapping("/thanh-toan/{id}/{viec}")
    public String xuLyThanhToan(@PathVariable Long id, @PathVariable String viec, @RequestAttribute NguoiDung toi, RedirectAttributes ra) {
        String tb = switch (viec) {
            case "nhan-coc" -> { datSan.nhanCoc(id, toi); yield "Đã xác nhận nhận tiền cọc"; }
            case "chua-nhan" -> { datSan.chuaNhanCoc(id, toi); yield "Đã báo khách kiểm tra lại giao dịch"; }
            case "da-hoan" -> { datSan.daHoanCoc(id, toi); yield "Đã ghi nhận hoàn cọc"; }
            case "thu-du" -> { datSan.thuDu(id, toi); yield "Đã ghi nhận thu đủ tiền"; }
            default -> throw new KhongTimThayException();
        };
        ra.addFlashAttribute("thanhCong", tb);
        return "redirect:/chu-san/thanh-toan";
    }

    // ----- Báo cáo -----

    @GetMapping("/bao-cao")
    public String baoCao(@RequestAttribute NguoiDung toi, @RequestParam(defaultValue = "ngay") String ky, Model model) {
        Map<String, String> cacKy = new LinkedHashMap<>();
        cacKy.put("ngay", "Ngày");
        cacKy.put("tuan", "Tuần");
        cacKy.put("thang", "Tháng");
        cacKy.put("quy", "Quý");
        cacKy.put("nam", "Năm");
        String chon = cacKy.containsKey(ky) ? ky : "ngay";
        model.addAttribute("cacKy", cacKy);
        model.addAttribute("ky", chon);
        model.addAttribute("b", baoCao.theoKy(toi.getId(), chon));
        return "chu-san/bao-cao";
    }
}
