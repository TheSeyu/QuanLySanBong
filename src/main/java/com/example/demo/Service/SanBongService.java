package com.example.demo.Service;

import com.example.demo.Entity.*;
import com.example.demo.Form.SanBongForm;
import com.example.demo.Repository.*;
import java.text.Normalizer;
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
    public static final int DAT_TRUOC_TOI_DA = 60; // ngày

    public enum TinhTrang { TRONG, DA_DAT, KHOA, DA_QUA }

    /** Một khung giờ trên lịch; dat chỉ có khi khung giờ đã được đặt. */
    public record Slot(int batDau, int ketThuc, int gia, TinhTrang tinhTrang, DatSan dat) {
        public boolean isTrong() { return tinhTrang == TinhTrang.TRONG; }
        public String getKhung() { return DinhDang.khung(batDau, ketThuc); }
    }

    public record TieuChi(String ten, String diaDiem, Integer loai, Integer giaTu, Integer giaDen, LocalDate ngay, String gio) {}

    private final SanBongRepository repo;
    private final KhungGiaRepository giaRepo;
    private final LichKhoaRepository khoaRepo;
    private final DatSanRepository datRepo;
    private final NguoiDungRepository nguoiRepo;
    private final TepService tep;
    private final ThongBaoService thongBao;
    private final Clock dongHo;

    public SanBongService(SanBongRepository repo, KhungGiaRepository giaRepo, LichKhoaRepository khoaRepo,
                          DatSanRepository datRepo, NguoiDungRepository nguoiRepo, TepService tep,
                          ThongBaoService thongBao, Clock dongHo) {
        this.repo = repo;
        this.giaRepo = giaRepo;
        this.khoaRepo = khoaRepo;
        this.datRepo = datRepo;
        this.nguoiRepo = nguoiRepo;
        this.tep = tep;
        this.thongBao = thongBao;
        this.dongHo = dongHo;
    }

    // ----- Xem và tìm kiếm -----

    /** Bỏ dấu và viết thường để tìm "phu dong" vẫn ra "Phù Đổng". */
    static String boDau(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").replace('đ', 'd');
    }

    @Transactional(readOnly = true)
    public List<SanBong> timKiem(TieuChi t) {
        String ten = boDau(t.ten()), diaDiem = boDau(t.diaDiem());
        Integer phut = t.gio() == null || t.gio().isBlank() ? null : DinhDang.phut(t.gio());
        LocalDate ngay = t.ngay() == null && phut != null ? LocalDate.now(dongHo) : t.ngay();
        return repo.theoTrangThai(TrangThaiSan.HOAT_DONG).stream()
            .filter(SanBong::isDangMo)
            .filter(s -> boDau(s.getTen()).contains(ten) && boDau(s.getDiaChi()).contains(diaDiem))
            .filter(s -> t.loai() == null || s.getLoaiSan() == t.loai())
            .filter(s -> t.giaTu() == null || s.getGiaMoiGio() >= t.giaTu())
            .filter(s -> t.giaDen() == null || s.getGiaMoiGio() <= t.giaDen())
            .filter(s -> ngay == null || lich(s, ngay).stream().anyMatch(k -> k.isTrong()
                && (phut == null || k.batDau() <= phut && phut < k.ketThuc())))
            .sorted(Comparator.comparingDouble(SanBong::getDiemTrungBinh).reversed().thenComparing(SanBong::getTen))
            .toList();
    }

    /** Sân đang hiển thị công khai. */
    @Transactional(readOnly = true)
    public SanBong congKhai(Long id) {
        return repo.findById(id).filter(SanBong::isNhanKhach).orElseThrow(KhongTimThayException::new);
    }

    @Transactional(readOnly = true)
    public List<Slot> lich(SanBong s, LocalDate ngay) {
        List<KhungGia> bangGia = giaRepo.findBySanIdOrderByPhutTu(s.getId());
        List<LichKhoa> cacKhoa = khoaRepo.findBySanIdAndNgay(s.getId(), ngay);
        List<DatSan> cacDat = datRepo.trongNgay(s.getId(), ngay, EnumSet.of(TrangThaiDat.CHO_XAC_NHAN,
            TrangThaiDat.CHO_COC, TrangThaiDat.DA_DAT_COC, TrangThaiDat.HOAN_THANH));
        LocalDateTime luc = LocalDateTime.now(dongHo);
        List<Slot> kq = new ArrayList<>();
        for (int bd = s.getPhutMo(); bd + s.getThoiLuongSlot() <= s.getPhutDong(); bd += s.getThoiLuongSlot()) {
            int tu = bd, den = bd + s.getThoiLuongSlot();
            DatSan dat = cacDat.stream().filter(d -> d.getPhutBatDau() < den && d.getPhutKetThuc() > tu).findFirst().orElse(null);
            TinhTrang tt = dat != null ? TinhTrang.DA_DAT
                : cacKhoa.stream().anyMatch(k -> k.getPhutBatDau() < den && k.getPhutKetThuc() > tu) ? TinhTrang.KHOA
                : !ngay.atStartOfDay().plusMinutes(tu).isAfter(luc) ? TinhTrang.DA_QUA : TinhTrang.TRONG;
            kq.add(new Slot(tu, den, giaSlot(s, bangGia, tu, den), tt, dat));
        }
        return kq;
    }

    /** Giá theo khoảng giờ chứa thời điểm bắt đầu; không có thì dùng giá mặc định. */
    private int giaSlot(SanBong s, List<KhungGia> bangGia, int tu, int den) {
        int gia = bangGia.stream().filter(g -> g.getPhutTu() <= tu && tu < g.getPhutDen())
            .map(KhungGia::getGiaMoiGio).findFirst().orElse(s.getGiaMoiGio());
        return (int) ((long) gia * (den - tu) / 60);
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

    public void cauHinhGio(Long id, NguoiDung toi, String gioMo, String gioDong, int thoiLuong, int phanTramCoc) {
        SanBong s = khoaSanCuaToi(id, toi);
        int mo = DinhDang.phut(gioMo), dong = DinhDang.phutKetThuc(gioDong);
        if (mo >= dong) throw new NghiepVuException("Giờ mở cửa phải trước giờ đóng cửa");
        if (!Set.of(30, 60, 90).contains(thoiLuong)) throw new NghiepVuException("Thời lượng khung giờ là 30, 60 hoặc 90 phút");
        if (dong - mo < thoiLuong) throw new NghiepVuException("Giờ hoạt động phải đủ cho ít nhất một khung giờ");
        if (phanTramCoc < 20 || phanTramCoc > 50) throw new NghiepVuException("Tiền cọc trong khoảng 20% – 50%");
        if (datRepo.demNgoaiGio(id, LocalDate.now(dongHo), mo, dong, DatSanRepository.GIU_CHO) > 0)
            throw new NghiepVuException("Đang có lịch đặt nằm ngoài giờ hoạt động mới, không thể thay đổi");
        s.setPhutMo(mo);
        s.setPhutDong(dong);
        s.setThoiLuongSlot(thoiLuong);
        s.setPhanTramCoc(phanTramCoc);
    }

    public void themGia(Long id, NguoiDung toi, String tuGio, String denGio, int gia) {
        SanBong s = khoaSanCuaToi(id, toi);
        int tu = DinhDang.phut(tuGio), den = DinhDang.phutKetThuc(denGio);
        if (tu >= den) throw new NghiepVuException("Giờ bắt đầu phải trước giờ kết thúc");
        if (gia < 1000 || gia > 100_000_000) throw new NghiepVuException("Giá phải từ 1.000đ đến 100.000.000đ");
        if (giaRepo.findBySanIdOrderByPhutTu(id).stream().anyMatch(g -> g.getPhutTu() < den && g.getPhutDen() > tu))
            throw new NghiepVuException("Khoảng giờ này đã có giá riêng, hãy xóa giá cũ trước");
        KhungGia g = new KhungGia();
        g.setSan(s);
        g.setPhutTu(tu);
        g.setPhutDen(den);
        g.setGiaMoiGio(gia);
        giaRepo.save(g);
    }

    public void xoaGia(Long id, NguoiDung toi, Long giaId) {
        khoaSanCuaToi(id, toi);
        giaRepo.findById(giaId).filter(g -> g.getSan().getId().equals(id)).ifPresent(giaRepo::delete);
    }

    public void khoaKhung(Long id, NguoiDung toi, LocalDate ngay, int batDau, int ketThuc) {
        SanBong s = khoaSanCuaToi(id, toi);
        if (ngay.isBefore(LocalDate.now(dongHo))) throw new NghiepVuException("Không thể khóa lịch của ngày đã qua");
        if (batDau < 0 || ketThuc > 1440 || batDau >= ketThuc) throw new NghiepVuException("Khung giờ không hợp lệ");
        if (datRepo.demTrung(id, ngay, batDau, ketThuc, DatSanRepository.GIU_CHO) > 0)
            throw new NghiepVuException("Khung giờ đang có lịch đặt, không thể khóa");
        List<LichKhoa> daCo = khoaRepo.findBySanIdAndNgay(id, ngay);
        if (daCo.stream().anyMatch(k -> k.getPhutBatDau() <= batDau && k.getPhutKetThuc() >= ketThuc)) return;
        LichKhoa k = new LichKhoa();
        k.setSan(s);
        k.setNgay(ngay);
        k.setPhutBatDau(batDau);
        k.setPhutKetThuc(ketThuc);
        khoaRepo.save(k);
    }

    public void moKhung(Long id, NguoiDung toi, LocalDate ngay, int batDau, int ketThuc) {
        khoaSanCuaToi(id, toi);
        khoaRepo.deleteAll(khoaRepo.findBySanIdAndNgay(id, ngay).stream()
            .filter(k -> k.getPhutBatDau() < ketThuc && k.getPhutKetThuc() > batDau).toList());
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
