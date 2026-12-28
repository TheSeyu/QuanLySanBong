package com.example.demo.Service;

import com.example.demo.Entity.*;
import com.example.demo.Form.SanBongForm;
import com.example.demo.Repository.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Thông tin sân, lịch hoạt động, giá theo giờ và xét duyệt. */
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
        // Sân bị từ chối được gửi duyệt lại sau khi chỉnh sửa
        if (s.getTrangThai() == TrangThaiSan.BI_TU_CHOI) {
            s.setTrangThai(TrangThaiSan.CHO_DUYET);
            s.setLyDoTuChoi(null);
        }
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

    // ----- Quản trị viên -----

    public void duyet(Long id, NguoiDung quanTri) {
        SanBong s = choDuyet(id);
        s.setTrangThai(TrangThaiSan.HOAT_DONG);
        thongBao.gui(s.getChuSan(), "Sân đã được duyệt", "Sân \"" + s.getTen() + "\" đã được duyệt và hiển thị cho khách thuê.", "/chu-san/san");
        thongBao.ghi(LoaiNhatKy.DUYET_SAN, quanTri.getEmail(), "Duyệt sân \"" + s.getTen() + "\"");
    }

    public void tuChoi(Long id, NguoiDung quanTri, String lyDo) {
        SanBong s = choDuyet(id);
        if (lyDo == null || lyDo.isBlank()) throw new NghiepVuException("Vui lòng nhập lý do từ chối");
        if (lyDo.length() > 500) throw new NghiepVuException("Lý do tối đa 500 ký tự");
        s.setTrangThai(TrangThaiSan.BI_TU_CHOI);
        s.setLyDoTuChoi(lyDo.trim());
        thongBao.gui(s.getChuSan(), "Sân bị từ chối", "Sân \"" + s.getTen() + "\" bị từ chối. Lý do: " + lyDo.trim(), "/chu-san/san");
        thongBao.ghi(LoaiNhatKy.DUYET_SAN, quanTri.getEmail(), "Từ chối sân \"" + s.getTen() + "\": " + lyDo.trim());
    }

    private SanBong choDuyet(Long id) {
        SanBong s = repo.khoa(id).orElseThrow(KhongTimThayException::new);
        if (s.getTrangThai() != TrangThaiSan.CHO_DUYET) throw new NghiepVuException("Sân này đã được xử lý");
        return s;
    }
}
