package com.example.demo.Controller;

import com.example.demo.Entity.*;
import com.example.demo.Repository.*;
import com.example.demo.Service.*;
import java.nio.file.*;
import java.util.List;
import org.springframework.core.io.*;
import org.springframework.data.domain.PageRequest;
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
    private final TaiKhoanService taiKhoan;
    private final TepService tep;
    private final SanBongRepository sanRepo;
    private final NguoiDungRepository nguoiRepo;
    private final DatSanRepository datRepo;
    private final NhatKyRepository nhatKyRepo;

    public QuanTriController(SanBongService san, TaiKhoanService taiKhoan, TepService tep, SanBongRepository sanRepo,
                             NguoiDungRepository nguoiRepo, DatSanRepository datRepo, NhatKyRepository nhatKyRepo) {
        this.san = san;
        this.taiKhoan = taiKhoan;
        this.tep = tep;
        this.sanRepo = sanRepo;
        this.nguoiRepo = nguoiRepo;
        this.datRepo = datRepo;
        this.nhatKyRepo = nhatKyRepo;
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

    // ----- Tài khoản -----

    @GetMapping("/tai-khoan")
    public String taiKhoan(@RequestParam(required = false) String tuKhoa, @RequestParam(required = false) VaiTro vaiTro,
                           @RequestParam(required = false) TrangThaiTaiKhoan trangThai, Model model) {
        model.addAttribute("ds", taiKhoan.timKiem(tuKhoa, vaiTro, trangThai));
        model.addAttribute("tuKhoa", tuKhoa);
        model.addAttribute("vaiTro", vaiTro);
        model.addAttribute("trangThai", trangThai);
        model.addAttribute("cacVaiTro", VaiTro.values());
        model.addAttribute("cacTrangThai", List.of(TrangThaiTaiKhoan.HOAT_DONG, TrangThaiTaiKhoan.DA_KHOA, TrangThaiTaiKhoan.CHO_XAC_THUC));
        return "quan-tri/tai-khoan";
    }

    @GetMapping("/tai-khoan/{id}")
    public String chiTiet(@PathVariable Long id, Model model) {
        NguoiDung n = nguoiRepo.findById(id).filter(x -> x.getTrangThai() != TrangThaiTaiKhoan.DA_XOA).orElseThrow(KhongTimThayException::new);
        model.addAttribute("n", n);
        model.addAttribute("nhatKy", nhatKyRepo.findTop30ByNguoiThucHienOrderByIdDesc(n.getEmail()));
        model.addAttribute("cacSan", sanRepo.cuaChuSan(id));
        return "quan-tri/tai-khoan-chi-tiet";
    }

    @PostMapping("/tai-khoan/{id}/khoa-mo")
    public String khoaMo(@PathVariable Long id, @RequestAttribute NguoiDung toi, RedirectAttributes ra) {
        taiKhoan.khoaMo(id, toi);
        ra.addFlashAttribute("thanhCong", "Đã cập nhật trạng thái tài khoản");
        return "redirect:/quan-tri/tai-khoan/" + id;
    }

    @PostMapping("/tai-khoan/{id}/xoa")
    public String xoa(@PathVariable Long id, @RequestAttribute NguoiDung toi, RedirectAttributes ra) {
        taiKhoan.xoa(id, toi);
        ra.addFlashAttribute("thanhCong", "Đã xóa tài khoản");
        return "redirect:/quan-tri/tai-khoan";
    }

    // ----- Giám sát -----

    @GetMapping("/giam-sat")
    public String giamSat(@RequestParam(required = false) LoaiNhatKy loai, @RequestParam(defaultValue = "false") boolean chiLoi, Model model) {
        model.addAttribute("ds", nhatKyRepo.loc(loai, chiLoi, PageRequest.of(0, 100)));
        model.addAttribute("loai", loai);
        model.addAttribute("chiLoi", chiLoi);
        model.addAttribute("cacLoai", LoaiNhatKy.values());
        return "quan-tri/giam-sat";
    }

    @GetMapping("/giao-dich/{id}")
    public String giaoDich(@PathVariable Long id, Model model) {
        model.addAttribute("d", datRepo.chiTiet(id).orElseThrow(KhongTimThayException::new));
        return "quan-tri/giao-dich";
    }
}
