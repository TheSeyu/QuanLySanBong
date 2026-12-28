package com.example.demo.Controller;

import com.example.demo.Entity.*;
import com.example.demo.Form.*;
import com.example.demo.Repository.*;
import com.example.demo.Service.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Đăng ký, đăng nhập, quên mật khẩu, hồ sơ và thông báo. */
@Controller
public class TaiKhoanController {
    private final TaiKhoanService taiKhoan;
    private final ThongBaoRepository thongBaoRepo;
    private final DatSanRepository datRepo;
    private final VietQr vietQr;

    public TaiKhoanController(TaiKhoanService taiKhoan, ThongBaoRepository thongBaoRepo, DatSanRepository datRepo, VietQr vietQr) {
        this.taiKhoan = taiKhoan;
        this.thongBaoRepo = thongBaoRepo;
        this.datRepo = datRepo;
        this.vietQr = vietQr;
    }

    @GetMapping("/dang-nhap")
    public String dangNhap(@RequestParam(required = false) String loi, Model model) {
        String thongBao = loi == null ? null : switch (loi) {
            case "chua-kich-hoat" -> "Tài khoản chưa kích hoạt. Hãy mở liên kết trong email, hoặc yêu cầu gửi lại bên dưới.";
            case "da-khoa" -> "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.";
            case "khoa-tam" -> "Tài khoản tạm khóa 15 phút do đăng nhập sai nhiều lần.";
            default -> "Email và/hoặc mật khẩu chưa đúng";
        };
        if (thongBao != null) model.addAttribute("loi", thongBao);
        model.addAttribute("chuaKichHoat", "chua-kich-hoat".equals(loi));
        return "dang-nhap";
    }

    @GetMapping("/dang-ky")
    public String formDangKy(Model model) {
        model.addAttribute("form", new DangKyForm());
        return "dang-ky";
    }

    @PostMapping("/dang-ky")
    public String dangKy(@Valid @ModelAttribute("form") DangKyForm form, BindingResult kq, RedirectAttributes ra) {
        if (form.getMatKhau() != null && !form.getMatKhau().equals(form.getNhapLai()))
            kq.rejectValue("nhapLai", "", "Mật khẩu nhập lại không khớp");
        if (!kq.hasFieldErrors("email") && taiKhoan.emailDaDung(form.getEmail()))
            kq.rejectValue("email", "", "Email đã được sử dụng");
        if (kq.hasErrors()) return "dang-ky";
        taiKhoan.dangKy(form);
        ra.addFlashAttribute("thanhCong", "Đăng ký thành công. Hãy mở liên kết kích hoạt đã gửi đến email của bạn.");
        return "redirect:/dang-nhap";
    }

    @GetMapping("/kich-hoat")
    public String kichHoat(@RequestParam String ma, RedirectAttributes ra) {
        try {
            taiKhoan.kichHoat(ma);
            ra.addFlashAttribute("thanhCong", "Kích hoạt thành công, mời bạn đăng nhập.");
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("loi", e.getMessage());
        }
        return "redirect:/dang-nhap";
    }

    @PostMapping("/gui-lai-kich-hoat")
    public String guiLai(@RequestParam String email, RedirectAttributes ra) {
        taiKhoan.guiLaiKichHoat(email);
        ra.addFlashAttribute("thanhCong", "Nếu email này đang chờ kích hoạt, liên kết mới đã được gửi.");
        return "redirect:/dang-nhap";
    }

    @GetMapping("/quen-mat-khau")
    public String quenMatKhau() { return "quen-mat-khau"; }

    @PostMapping("/quen-mat-khau")
    public String guiOtp(@RequestParam String email, RedirectAttributes ra) {
        taiKhoan.guiOtp(email);
        ra.addFlashAttribute("email", email);
        ra.addFlashAttribute("thanhCong", "Mã OTP đã được gửi đến email của bạn, có hiệu lực trong 5 phút.");
        return "redirect:/dat-lai-mat-khau";
    }

    @GetMapping("/dat-lai-mat-khau")
    public String formDatLai() { return "dat-lai-mat-khau"; }

    @PostMapping("/dat-lai-mat-khau")
    public String datLai(@RequestParam String email, @RequestParam String otp, @RequestParam String matKhau, RedirectAttributes ra) {
        try {
            taiKhoan.datLaiMatKhau(email, otp, matKhau);
        } catch (NghiepVuException e) {
            ra.addFlashAttribute("email", email);
            ra.addFlashAttribute("loi", e.getMessage());
            return "redirect:/dat-lai-mat-khau";
        }
        ra.addFlashAttribute("thanhCong", "Đặt lại mật khẩu thành công, mời bạn đăng nhập.");
        return "redirect:/dang-nhap";
    }

    @GetMapping("/ho-so")
    public String hoSo(@RequestAttribute NguoiDung toi, Model model) {
        model.addAttribute("form", HoSoForm.tu(toi));
        model.addAttribute("nganHang", vietQr.getNganHang());
        return "ho-so";
    }

    @PostMapping("/ho-so")
    public String luuHoSo(@RequestAttribute NguoiDung toi, @Valid @ModelAttribute("form") HoSoForm form, BindingResult kq,
                          @RequestParam(required = false) MultipartFile anh, Model model, RedirectAttributes ra) {
        if (kq.hasErrors()) {
            model.addAttribute("nganHang", vietQr.getNganHang());
            return "ho-so";
        }
        taiKhoan.capNhatHoSo(toi.getId(), form, anh);
        ra.addFlashAttribute("thanhCong", "Cập nhật thành công");
        return "redirect:/ho-so";
    }

    @PostMapping("/ho-so/mat-khau")
    public String doiMatKhau(@RequestAttribute NguoiDung toi, @RequestParam String cu, @RequestParam String moi,
                             @RequestParam String nhapLai, RedirectAttributes ra) {
        taiKhoan.doiMatKhau(toi.getId(), cu, moi, nhapLai);
        ra.addFlashAttribute("thanhCong", "Đổi mật khẩu thành công");
        return "redirect:/ho-so";
    }

    @GetMapping("/thong-bao")
    public String thongBao(@RequestAttribute NguoiDung toi, Model model) {
        model.addAttribute("ds", thongBaoRepo.findTop50ByNguoiNhanIdOrderByIdDesc(toi.getId()));
        return "thong-bao";
    }

    @PostMapping("/thong-bao/doc-het")
    @Transactional
    public String docHet(@RequestAttribute NguoiDung toi) {
        thongBaoRepo.docHet(toi.getId());
        return "redirect:/thong-bao";
    }

    /** Biên nhận: chỉ khách, chủ sân của lượt đặt và quản trị viên xem được. */
    @GetMapping("/bien-nhan/{id}")
    public String bienNhan(@PathVariable Long id, @RequestAttribute NguoiDung toi, Model model) {
        DatSan d = datRepo.chiTiet(id).filter(x -> x.getNhanCocLuc() != null)
            .filter(x -> toi.getVaiTro() == VaiTro.QUAN_TRI || x.getKhach().getId().equals(toi.getId())
                || x.getSan().getChuSan().getId().equals(toi.getId()))
            .orElseThrow(KhongTimThayException::new);
        model.addAttribute("d", d);
        return "bien-nhan";
    }
}
