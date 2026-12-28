package com.example.demo.Service;

import com.example.demo.Entity.*;
import com.example.demo.Repository.*;
import java.time.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Thông báo cho người dùng (trong ứng dụng và email) và ghi nhật ký hệ thống. */
@Service
public class ThongBaoService {
    private final ThongBaoRepository thongBaoRepo;
    private final NhatKyRepository nhatKyRepo;
    private final ThuService thu;
    private final Clock dongHo;
    private final String diaChiWeb;

    public ThongBaoService(ThongBaoRepository thongBaoRepo, NhatKyRepository nhatKyRepo, ThuService thu,
                           Clock dongHo, @Value("${app.dia-chi-web}") String diaChiWeb) {
        this.thongBaoRepo = thongBaoRepo;
        this.nhatKyRepo = nhatKyRepo;
        this.thu = thu;
        this.dongHo = dongHo;
        this.diaChiWeb = diaChiWeb;
    }

    @Transactional
    public void gui(NguoiDung nguoiNhan, String tieuDe, String noiDung, String lienKet) {
        ThongBao t = new ThongBao();
        t.setNguoiNhan(nguoiNhan);
        t.setNoiDung(noiDung);
        t.setLienKet(lienKet);
        t.setNgayTao(LocalDateTime.now(dongHo));
        thongBaoRepo.save(t);
        thu.gui(nguoiNhan.getEmail(), "[FMS] " + tieuDe,
            "Chào " + nguoiNhan.getHoTen() + ",\n\n" + noiDung + "\n\nXem chi tiết: " + diaChiWeb + lienKet);
    }

    @Transactional
    public void ghi(LoaiNhatKy loai, String nguoi, String noiDung, DatSan dat, Integer soTien, boolean loi) {
        NhatKy n = new NhatKy();
        n.setThoiGian(LocalDateTime.now(dongHo));
        n.setLoai(loai);
        n.setNguoiThucHien(nguoi);
        n.setNoiDung(noiDung);
        n.setDatSanId(dat == null ? null : dat.getId());
        n.setSoTien(soTien);
        n.setLoi(loi);
        nhatKyRepo.save(n);
    }

    public void ghi(LoaiNhatKy loai, String nguoi, String noiDung) { ghi(loai, nguoi, noiDung, null, null, false); }
}
