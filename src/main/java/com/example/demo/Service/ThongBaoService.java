package com.example.demo.Service;

import com.example.demo.Entity.*;
import com.example.demo.Repository.*;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Ghi nhật ký hệ thống. */
@Service
public class ThongBaoService {
    private final NhatKyRepository nhatKyRepo;
    private final Clock dongHo;

    public ThongBaoService(NhatKyRepository nhatKyRepo, Clock dongHo) {
        this.nhatKyRepo = nhatKyRepo;
        this.dongHo = dongHo;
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
