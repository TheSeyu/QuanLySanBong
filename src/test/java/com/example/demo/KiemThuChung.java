package com.example.demo;

import com.example.demo.Entity.*;
import com.example.demo.Repository.*;
import com.example.demo.Service.*;
import java.time.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

/** Nền chung: đồng hồ chỉnh được và cách tạo nhanh người dùng, sân. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class KiemThuChung {
    static final LocalDate HOM_NAY = LocalDate.of(2026, 7, 1);
    private static final AtomicInteger DEM = new AtomicInteger();

    static class DongHoGia extends Clock {
        volatile LocalDateTime luc;
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId z) { return this; }
        public Instant instant() { return luc.toInstant(ZoneOffset.UTC); }
    }

    @TestConfiguration
    static class CauHinh {
        @Bean @Primary
        DongHoGia dongHoGia() { DongHoGia d = new DongHoGia(); d.luc = HOM_NAY.atTime(8, 0); return d; }
    }

    @Autowired DongHoGia dongHo;
    @Autowired NguoiDungRepository nguoiRepo;
    @Autowired SanBongRepository sanRepo;
    @Autowired DatSanRepository datRepo;
    @Autowired PasswordEncoder encoder;
    @Autowired DatSanService datSan;
    @Autowired SanBongService sanService;
    @Autowired TaiKhoanService taiKhoan;
    @Autowired MockMvc mvc;
    @MockitoSpyBean ThuService thu;

    @BeforeEach
    void datLaiDongHo() { dongHo.luc = HOM_NAY.atTime(8, 0); }

    NguoiDung nguoi(VaiTro vaiTro) {
        NguoiDung n = new NguoiDung("nguoi" + DEM.incrementAndGet() + "@test.vn", encoder.encode("matkhau1"), "Người Thử",
            "0912345678", vaiTro, TrangThaiTaiKhoan.HOAT_DONG, dongHo.luc);
        if (vaiTro == VaiTro.CHU_SAN) { n.setMaNganHang("970436"); n.setSoTaiKhoan("0123456789"); }
        return nguoiRepo.save(n);
    }

    SanBong san(NguoiDung chu) {
        SanBong s = new SanBong();
        s.setChuSan(chu);
        s.setTen("Sân Đống Đa " + DEM.incrementAndGet());
        s.setDiaChi("Pleiku, Gia Lai");
        s.setLoaiSan(5);
        s.setGiaMoiGio(200_000);
        s.setTrangThai(TrangThaiSan.HOAT_DONG);
        s.setNgayTao(dongHo.luc);
        return sanRepo.save(s);
    }

    DatSan tai(DatSan d) { return datRepo.findById(d.getId()).orElseThrow(); }
}
