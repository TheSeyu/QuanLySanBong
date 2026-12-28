package com.example.demo.Config;

import com.example.demo.Entity.*;
import com.example.demo.Repository.*;
import java.time.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Dữ liệu mẫu để dùng thử, chỉ tạo khi chưa có quản trị viên nào.
 * Tài khoản: admin@fms.vn, chusan@fms.vn, khach@fms.vn; mật khẩu chung 123456.
 */
@Configuration
@ConditionalOnProperty("app.du-lieu-mau")
public class DuLieuMau {

    @Bean
    CommandLineRunner taoDuLieuMau(NguoiDungRepository nguoiRepo, SanBongRepository sanRepo, KhungGiaRepository giaRepo,
                                   DatSanRepository datRepo, DanhGiaRepository danhGiaRepo, PasswordEncoder encoder,
                                   TransactionTemplate tx, Clock dongHo) {
        return args -> tx.executeWithoutResult(t -> {
            if (nguoiRepo.existsByVaiTro(VaiTro.QUAN_TRI)) return;
            LocalDateTime luc = LocalDateTime.now(dongHo);
            String mk = encoder.encode("123456");
            nguoiRepo.save(new NguoiDung("admin@fms.vn", mk, "Quản trị viên", "0900000001", VaiTro.QUAN_TRI, TrangThaiTaiKhoan.HOAT_DONG, luc));
            NguoiDung chu = new NguoiDung("chusan@fms.vn", mk, "Chủ sân mẫu", "0900000002", VaiTro.CHU_SAN, TrangThaiTaiKhoan.HOAT_DONG, luc);
            chu.setMaNganHang("970436");
            chu.setSoTaiKhoan("0000000000");
            chu.setTenTaiKhoan("CHU SAN MAU");
            chu.setSoMomo("0900000002");
            nguoiRepo.save(chu);
            NguoiDung khach = nguoiRepo.save(new NguoiDung("khach@fms.vn", mk, "Khách thuê mẫu", "0900000003", VaiTro.KHACH_THUE, TrangThaiTaiKhoan.HOAT_DONG, luc));

            SanBong a = san(sanRepo, chu, "Sân Phù Đổng", "Phường Phù Đổng, Pleiku, Gia Lai", 5, 200_000, TrangThaiSan.HOAT_DONG, luc);
            SanBong b = san(sanRepo, chu, "Sân Biển Hồ", "Xã Biển Hồ, Pleiku, Gia Lai", 7, 320_000, TrangThaiSan.HOAT_DONG, luc);
            SanBong c = san(sanRepo, chu, "Sân Hoa Lư", "Phường Hoa Lư, Pleiku, Gia Lai", 11, 600_000, TrangThaiSan.HOAT_DONG, luc);
            c.setThoiLuongSlot(90);
            san(sanRepo, chu, "Sân Trà Bá", "Phường Trà Bá, Pleiku, Gia Lai", 5, 180_000, TrangThaiSan.CHO_DUYET, luc);
            gia(giaRepo, a, 300_000);
            gia(giaRepo, b, 450_000);

            // Vài lượt đã đá xong để báo cáo và đánh giá có số liệu
            int[] sao = {5, 4, 5, 4, 3, 5};
            for (int i = 0; i < 12; i++) {
                SanBong s = i % 3 == 0 ? b : a;
                boolean caoDiem = i % 2 == 0;
                int batDau = caoDiem ? 1080 : 900, tien = caoDiem ? (s == a ? 300_000 : 450_000) : s.getGiaMoiGio();
                LocalDate ngay = luc.toLocalDate().minusDays(i + 1);
                DatSan d = new DatSan();
                d.setSan(s);
                d.setKhach(khach);
                d.setNgay(ngay);
                d.setPhutBatDau(batDau);
                d.setPhutKetThuc(batDau + 60);
                d.setTongTien(tien);
                d.setTienCoc(tien * 30 / 100);
                d.setNgayTao(ngay.minusDays(1).atTime(9, 0));
                if (i == 5) {
                    d.setTrangThai(TrangThaiDat.DA_HUY);
                    d.setLyDo("Khách thuê hủy");
                } else {
                    d.setTrangThai(TrangThaiDat.HOAN_THANH);
                    d.setPhuongThuc(PhuongThuc.CHUYEN_KHOAN);
                    d.setBaoCocLuc(ngay.minusDays(1).atTime(9, 20));
                    d.setNhanCocLuc(ngay.minusDays(1).atTime(9, 25));
                    if (i > 1) d.setThuDuLuc(d.getKetThuc());
                }
                boolean danhGia = i > 5;
                d.setDaDanhGia(danhGia);
                datRepo.save(d);
                if (danhGia) {
                    DanhGia g = new DanhGia();
                    g.setDatSan(d);
                    g.setSan(s);
                    g.setKhach(khach);
                    g.setSoSao(sao[i - 6]);
                    g.setNhanXet("Nhận xét mẫu để dùng thử");
                    g.setNgayTao(d.getKetThuc().plusHours(1));
                    danhGiaRepo.save(g);
                }
            }
            danhGiaRepo.flush();
            for (SanBong s : new SanBong[] {a, b}) {
                s.setDiemTrungBinh(danhGiaRepo.diemTrungBinh(s.getId()));
                s.setSoDanhGia(danhGiaRepo.countBySanId(s.getId()));
            }
        });
    }

    private static SanBong san(SanBongRepository repo, NguoiDung chu, String ten, String diaChi, int loai, int gia,
                               TrangThaiSan trangThai, LocalDateTime luc) {
        SanBong s = new SanBong();
        s.setChuSan(chu);
        s.setTen(ten);
        s.setDiaChi(diaChi);
        s.setLoaiSan(loai);
        s.setGiaMoiGio(gia);
        s.setMoTa("Dữ liệu mẫu. Sân cỏ nhân tạo, có đèn chiếu sáng và chỗ gửi xe.");
        s.setTrangThai(trangThai);
        s.setNgayTao(luc);
        return repo.save(s);
    }

    /** Giá cao điểm 17h – 21h. */
    private static void gia(KhungGiaRepository repo, SanBong s, int gia) {
        KhungGia g = new KhungGia();
        g.setSan(s);
        g.setPhutTu(1020);
        g.setPhutDen(1260);
        g.setGiaMoiGio(gia);
        repo.save(g);
    }
}
