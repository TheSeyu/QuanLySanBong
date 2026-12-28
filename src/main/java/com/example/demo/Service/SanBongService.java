package com.example.demo.Service;

import com.example.demo.Entity.*;
import com.example.demo.Form.SanBongForm;
import com.example.demo.Repository.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Thông tin sân của chủ sân. */
@Service
@Transactional
public class SanBongService {
    public static final int SO_SAN_TOI_DA = 10;

    private final SanBongRepository repo;
    private final DatSanRepository datRepo;
    private final NguoiDungRepository nguoiRepo;
    private final TepService tep;
    private final ThongBaoService thongBao;
    private final Clock dongHo;

    public SanBongService(SanBongRepository repo, DatSanRepository datRepo, NguoiDungRepository nguoiRepo,
                          TepService tep, ThongBaoService thongBao, Clock dongHo) {
        this.repo = repo;
        this.datRepo = datRepo;
        this.nguoiRepo = nguoiRepo;
        this.tep = tep;
        this.thongBao = thongBao;
        this.dongHo = dongHo;
    }

    // ----- Chủ sân -----

    @Transactional(readOnly = true)
    public List<SanBong> cuaChuSan(Long chuSanId) { return repo.cuaChuSan(chuSanId); }

    @Transactional(readOnly = true)
    public SanBong sanCuaToi(Long id, NguoiDung toi) {
        return repo.findById(id).filter(s -> laCuaToi(s, toi)).orElseThrow(KhongTimThayException::new);
    }

    private SanBong khoaSanCuaToi(Long id, NguoiDung toi) {
        return repo.khoa(id).filter(s -> laCuaToi(s, toi)).orElseThrow(KhongTimThayException::new);
    }

    private boolean laCuaToi(SanBong s, NguoiDung toi) {
        return s.getChuSan().getId().equals(toi.getId()) && s.getTrangThai() != TrangThaiSan.DA_XOA;
    }

    public void them(NguoiDung toi, SanBongForm f, MultipartFile anh, MultipartFile giayPhep) {
        NguoiDung chu = nguoiRepo.khoa(toi.getId()).orElseThrow(KhongTimThayException::new);
        if (repo.cuaChuSan(chu.getId()).size() >= SO_SAN_TOI_DA)
            throw new NghiepVuException("Mỗi chủ sân chỉ được quản lý tối đa " + SO_SAN_TOI_DA + " sân");
        SanBong s = new SanBong();
        s.setChuSan(chu);
        s.setNgayTao(LocalDateTime.now(dongHo));
        ghiThongTin(s, f, anh, giayPhep);
        repo.save(s);
        thongBao.ghi(LoaiNhatKy.DUYET_SAN, chu.getEmail(), "Đăng ký sân mới \"" + s.getTen() + "\"");
    }

    public void sua(Long id, NguoiDung toi, SanBongForm f, MultipartFile anh, MultipartFile giayPhep) {
        SanBong s = khoaSanCuaToi(id, toi);
        ghiThongTin(s, f, anh, giayPhep);
    }

    private void ghiThongTin(SanBong s, SanBongForm f, MultipartFile anh, MultipartFile giayPhep) {
        String tenAnh = tep.luuAnh(anh), tenGiayPhep = tep.luuGiayPhep(giayPhep);
        s.setTen(f.getTen());
        s.setDiaChi(f.getDiaChi());
        s.setLoaiSan(f.getLoaiSan());
        s.setGiaMoiGio(f.getGiaMoiGio());
        s.setMoTa(f.getMoTa());
        if (tenAnh != null) s.setAnh(tenAnh);
        if (tenGiayPhep != null) s.setGiayPhep(tenGiayPhep);
    }

    public void dongMo(Long id, NguoiDung toi) {
        SanBong s = khoaSanCuaToi(id, toi);
        s.setDangMo(!s.isDangMo());
    }

    public void xoa(Long id, NguoiDung toi) {
        SanBong s = khoaSanCuaToi(id, toi);
        if (datRepo.demDangDoCuaSan(id, DatSanRepository.GIU_CHO) > 0)
            throw new NghiepVuException("Không thể xóa sân do còn lịch đặt chưa hoàn thành hoặc tiền cọc chưa hoàn");
        s.setTrangThai(TrangThaiSan.DA_XOA);
    }
}
