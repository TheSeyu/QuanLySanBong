package com.example.demo.Controller;

import com.example.demo.Entity.*;
import com.example.demo.Form.SanBongForm;
import com.example.demo.Service.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Chức năng của chủ sân. */
@Controller
@RequestMapping("/chu-san")
public class ChuSanController {
    private final SanBongService san;

    public ChuSanController(SanBongService san) {
        this.san = san;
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
}
