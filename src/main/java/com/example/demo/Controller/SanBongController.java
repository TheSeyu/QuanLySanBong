package com.example.demo.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.demo.Entity.SanBong;
import com.example.demo.Repository.SanBongRepository;

@Controller
@RequestMapping("/chu-san/san")
public class SanBongController {
    private final SanBongRepository repo;

    public SanBongController(SanBongRepository repo) { this.repo = repo; }

    @GetMapping
    public String danhSach(Model model) {
        model.addAttribute("dsSan", repo.findAll());
        return "san";
    }

    @PostMapping
    public String them(@RequestParam String ten, @RequestParam int giaMoiGio) {
        SanBong san = new SanBong();
        san.setTen(ten);
        san.setGiaMoiGio(giaMoiGio);
        repo.save(san);
        return "redirect:/chu-san/san";
    }

    @PostMapping("/{id}/dong-mo")
    public String dongMo(@PathVariable Long id) {
        SanBong san = repo.findById(id).orElseThrow();
        san.setDangMo(!san.isDangMo());
        repo.save(san);
        return "redirect:/chu-san/san";
    }
}