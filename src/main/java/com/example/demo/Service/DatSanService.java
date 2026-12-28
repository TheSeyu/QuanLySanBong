package com.example.demo.Service;

import com.example.demo.Entity.*;
import com.example.demo.Repository.*;
import com.example.demo.Service.SanBongService.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Vòng đời một lượt đặt sân:
 * Chờ xác nhận → Chờ cọc → Đã đặt cọc → Hoàn thành, hoặc kết thúc ở Từ chối / Đã hủy.
 * Mỗi bước đều khóa dòng dữ liệu trước khi kiểm tra nên hai người thao tác cùng lúc không ghi đè nhau.
 */
@Service
@Transactional
public class DatSanService {
    public static final Duration HAN_COC = Duration.ofMinutes(30);
    static final Duration NHAC_TRUOC = Duration.ofHours(2);
    private static final String HE_THONG = "Hệ thống";

    private final DatSanRepository repo;
    private final SanBongRepository sanRepo;
    private final DanhGiaRepository danhGiaRepo;
    private final SanBongService sanService;
    private final ThongBaoService thongBao;
    private final Clock dongHo;

    public DatSanService(DatSanRepository repo, SanBongRepository sanRepo, DanhGiaRepository danhGiaRepo,
                         SanBongService sanService, ThongBaoService thongBao, Clock dongHo) {
        this.repo = repo;
        this.sanRepo = sanRepo;
        this.danhGiaRepo = danhGiaRepo;
        this.sanService = sanService;
        this.thongBao = thongBao;
        this.dongHo = dongHo;
    }

    // ----- Khách thuê -----

    public DatSan dat(NguoiDung khach, Long sanId, LocalDate ngay, int batDau, String ghiChu, Integer soNguoi) {
        // Ai khóa được dòng sân trước thì đặt trước; người sau chờ và thấy khung giờ đã có chủ
        SanBong s = sanRepo.khoa(sanId).filter(SanBong::isNhanKhach)
            .orElseThrow(() -> new NghiepVuException("Sân hiện không nhận đặt"));
        LocalDate homNay = LocalDate.now(dongHo);
        if (ngay.isBefore(homNay)) throw new NghiepVuException("Ngày đặt phải từ hôm nay trở đi");
        if (ngay.isAfter(homNay.plusDays(SanBongService.DAT_TRUOC_TOI_DA)))
            throw new NghiepVuException("Chỉ nhận đặt trước tối đa " + SanBongService.DAT_TRUOC_TOI_DA + " ngày");
        if (ghiChu != null && ghiChu.length() > 500) throw new NghiepVuException("Ghi chú tối đa 500 ký tự");
        if (soNguoi != null && (soNguoi < 1 || soNguoi > 100)) throw new NghiepVuException("Số người phải từ 1 đến 100");

        List<Slot> lich = sanService.lich(s, ngay);
        Slot k = lich.stream().filter(x -> x.batDau() == batDau).findFirst()
            .orElseThrow(() -> new NghiepVuException("Khung giờ không hợp lệ, vui lòng chọn lại"));
        if (!k.isTrong()) throw new NghiepVuException(switch (k.tinhTrang()) {
            case DA_DAT -> "Khung giờ đã được đặt, vui lòng chọn giờ khác.";
            case KHOA -> "Khung giờ đang bị khóa, vui lòng chọn giờ khác.";
            default -> "Khung giờ đã qua, vui lòng chọn giờ khác.";
        } + goiY(lich, batDau));

        DatSan d = new DatSan();
        d.setSan(s);
        d.setKhach(khach);
        d.setNgay(ngay);
        d.setPhutBatDau(k.batDau());
        d.setPhutKetThuc(k.ketThuc());
        d.setTongTien(k.gia());
        d.setTienCoc((int) ((long) k.gia() * s.getPhanTramCoc() / 100));
        d.setGhiChu(ghiChu == null || ghiChu.isBlank() ? null : ghiChu.trim());
        d.setSoNguoi(soNguoi);
        d.setNgayTao(bayGio());
        repo.save(d);
        thongBao.gui(s.getChuSan(), "Yêu cầu đặt sân mới", khach.getHoTen() + " muốn đặt " + moTa(d) + ".", "/chu-san/dat-san");
        thongBao.ghi(LoaiNhatKy.DAT_SAN, khach.getEmail(), "Đặt " + moTa(d), d, k.gia(), false);
        return d;
    }

    /** Gợi ý tối đa ba khung giờ còn trống gần nhất trong ngày. */
    private String goiY(List<Slot> lich, int batDau) {
        String s = lich.stream().filter(Slot::isTrong)
            .sorted(Comparator.comparingInt(x -> Math.abs(x.batDau() - batDau))).limit(3)
            .sorted(Comparator.comparingInt(Slot::batDau)).map(Slot::getKhung).collect(Collectors.joining(", "));
        return s.isEmpty() ? " Ngày này đã hết khung giờ trống." : " Gần nhất còn trống: " + s + ".";
    }

    public void baoDaChuyenCoc(Long id, NguoiDung khach, PhuongThuc phuongThuc, String ghiChu) {
        DatSan d = cuaKhach(id, khach);
        canTrangThai(d, TrangThaiDat.CHO_COC);
        if (d.getBaoCocLuc() != null) throw new NghiepVuException("Bạn đã báo chuyển cọc, vui lòng chờ chủ sân xác minh");
        if (d.getHanCoc().isBefore(bayGio())) throw new NghiepVuException("Đã hết thời gian chờ thanh toán (30 phút)");
        if (ghiChu != null && ghiChu.length() > 255) throw new NghiepVuException("Ghi chú tối đa 255 ký tự");
        NguoiDung chu = d.getSan().getChuSan();
        if (!phuongThucNhan(chu).contains(phuongThuc)) throw new NghiepVuException("Chủ sân không nhận phương thức này");
        d.setPhuongThuc(phuongThuc);
        d.setGhiChuCoc(ghiChu);
        d.setBaoCocLuc(bayGio());
        thongBao.gui(chu, "Khách báo đã chuyển cọc", khach.getHoTen() + " báo đã chuyển " + DinhDang.tien(d.getTienCoc())
            + " qua " + phuongThuc.getNhan() + " cho " + moTa(d) + ". Hãy kiểm tra và xác nhận.", "/chu-san/thanh-toan");
        thongBao.ghi(LoaiNhatKy.THANH_TOAN, khach.getEmail(), "Báo đã chuyển cọc " + d.getMa() + " qua " + phuongThuc.getNhan(), d, d.getTienCoc(), false);
    }

    public static List<PhuongThuc> phuongThucNhan(NguoiDung chu) {
        List<PhuongThuc> kq = new ArrayList<>();
        if (chu.isCoTaiKhoanNganHang()) kq.add(PhuongThuc.CHUYEN_KHOAN);
        if (chu.getSoMomo() != null) kq.add(PhuongThuc.MOMO);
        if (chu.getSoZalopay() != null) kq.add(PhuongThuc.ZALOPAY);
        return kq;
    }

    /** Hủy trước 24 giờ hoàn 100%, từ 12 đến 24 giờ hoàn 50%, dưới 12 giờ không hoàn. */
    public int phanTramHoan(DatSan d) {
        Duration con = Duration.between(bayGio(), d.getBatDau());
        return con.compareTo(Duration.ofHours(24)) >= 0 ? 100 : con.compareTo(Duration.ofHours(12)) >= 0 ? 50 : 0;
    }

    public boolean coTheHuy(DatSan d) {
        return DatSanRepository.GIU_CHO.contains(d.getTrangThai()) && bayGio().isBefore(d.getBatDau());
    }

    public void huy(Long id, NguoiDung khach) {
        DatSan d = cuaKhach(id, khach);
        if (!DatSanRepository.GIU_CHO.contains(d.getTrangThai())) throw new NghiepVuException("Lịch này không thể hủy");
        if (!coTheHuy(d)) throw new NghiepVuException("Không thể hủy vì quá thời hạn cho phép");
        boolean daChuyen = d.getBaoCocLuc() != null || d.getNhanCocLuc() != null;
        if (daChuyen) {
            d.setTienHoan((int) ((long) d.getTienCoc() * phanTramHoan(d) / 100));
            if (d.getTienHoan() > 0) d.setTrangThaiHoan(TrangThaiHoan.CHO_HOAN);
        }
        d.setTrangThai(TrangThaiDat.DA_HUY);
        d.setLyDo("Khách thuê hủy");
        String hoan = !daChuyen ? "" : d.getTienHoan() > 0
            ? " Tiền cọc cần hoàn: " + DinhDang.tien(d.getTienHoan()) + "." : " Không hoàn cọc theo chính sách hủy.";
        thongBao.gui(d.getSan().getChuSan(), "Khách hủy lịch", khach.getHoTen() + " đã hủy " + moTa(d) + "." + hoan, "/chu-san/dat-san");
        thongBao.gui(khach, "Đã hủy lịch đặt sân", "Bạn đã hủy " + moTa(d) + "." + hoan, lienKet(d));
        thongBao.ghi(LoaiNhatKy.HUY_SAN, khach.getEmail(), "Hủy " + moTa(d), d, d.getTienHoan(), false);
    }

    public void danhGia(Long id, NguoiDung khach, Integer soSao, String nhanXet) {
        DatSan d = cuaKhach(id, khach);
        if (d.getTrangThai() != TrangThaiDat.HOAN_THANH) throw new NghiepVuException("Chỉ đánh giá được lịch đã hoàn thành");
        if (d.isDaDanhGia()) throw new NghiepVuException("Bạn đã đánh giá lượt đặt này");
        if (soSao == null || soSao < 1 || soSao > 5) throw new NghiepVuException("Vui lòng chọn số sao trước khi gửi");
        if (nhanXet != null && nhanXet.length() > 1000) throw new NghiepVuException("Nhận xét tối đa 1000 ký tự");
        SanBong s = sanRepo.khoa(d.getSan().getId()).orElseThrow(KhongTimThayException::new);
        DanhGia g = new DanhGia();
        g.setDatSan(d);
        g.setSan(s);
        g.setKhach(khach);
        g.setSoSao(soSao);
        g.setNhanXet(nhanXet == null || nhanXet.isBlank() ? null : nhanXet.trim());
        g.setNgayTao(bayGio());
        danhGiaRepo.saveAndFlush(g);
        d.setDaDanhGia(true);
        s.setDiemTrungBinh(danhGiaRepo.diemTrungBinh(s.getId()));
        s.setSoDanhGia(danhGiaRepo.countBySanId(s.getId()));
    }

    // ----- Chủ sân -----

    public void xacNhan(Long id, NguoiDung chu) {
        DatSan d = cuaChuSan(id, chu);
        canTrangThai(d, TrangThaiDat.CHO_XAC_NHAN);
        if (!bayGio().isBefore(d.getBatDau())) throw new NghiepVuException("Đã qua giờ bắt đầu, không thể xác nhận");
        if (phuongThucNhan(chu).isEmpty())
            throw new NghiepVuException("Hãy thêm tài khoản ngân hàng hoặc ví điện tử trong Hồ sơ trước để khách chuyển cọc");
        d.setTrangThai(TrangThaiDat.CHO_COC);
        d.setHanCoc(hanCocMoi(d));
        thongBao.gui(d.getKhach(), "Chủ sân đã xác nhận", "Chủ sân đã xác nhận " + moTa(d) + ". Hãy chuyển cọc "
            + DinhDang.tien(d.getTienCoc()) + " trước " + DinhDang.luc(d.getHanCoc()) + ", quá hạn lịch sẽ tự hủy.", lienKet(d));
        thongBao.ghi(LoaiNhatKy.DAT_SAN, chu.getEmail(), "Xác nhận " + moTa(d), d, null, false);
    }

    private LocalDateTime hanCocMoi(DatSan d) {
        LocalDateTime han = bayGio().plus(HAN_COC);
        return han.isAfter(d.getBatDau()) ? d.getBatDau() : han;
    }

    public void tuChoi(Long id, NguoiDung chu, String lyDo) {
        DatSan d = cuaChuSan(id, chu);
        canTrangThai(d, TrangThaiDat.CHO_XAC_NHAN);
        if (lyDo == null || lyDo.isBlank()) throw new NghiepVuException("Vui lòng nhập lý do từ chối");
        if (lyDo.length() > 500) throw new NghiepVuException("Lý do tối đa 500 ký tự");
        d.setTrangThai(TrangThaiDat.TU_CHOI);
        d.setLyDo(lyDo.trim());
        thongBao.gui(d.getKhach(), "Yêu cầu đặt sân bị từ chối", "Chủ sân từ chối " + moTa(d) + ". Lý do: " + d.getLyDo(), lienKet(d));
        thongBao.ghi(LoaiNhatKy.HUY_SAN, chu.getEmail(), "Từ chối " + moTa(d) + ": " + d.getLyDo(), d, null, false);
    }

    /** Xác nhận đã nhận cọc; cũng dùng cho lịch đã hủy khi khách từng báo chuyển tiền, để sổ tiền luôn đúng. */
    public void nhanCoc(Long id, NguoiDung chu) {
        DatSan d = cuaChuSan(id, chu);
        boolean huySauKhiChuyen = d.getTrangThai() == TrangThaiDat.DA_HUY && d.getBaoCocLuc() != null;
        if (d.getNhanCocLuc() != null || !huySauKhiChuyen && d.getTrangThai() != TrangThaiDat.CHO_COC)
            throw new NghiepVuException("Lịch này không chờ xác nhận tiền cọc");
        d.setNhanCocLuc(bayGio());
        if (!huySauKhiChuyen) {
            d.setTrangThai(TrangThaiDat.DA_DAT_COC);
            thongBao.gui(d.getKhach(), "Đặt cọc thành công", "Chủ sân đã nhận " + DinhDang.tien(d.getTienCoc()) + " tiền cọc cho "
                + moTa(d) + ". Bạn có thể xem biên nhận trong chi tiết lịch đặt.", lienKet(d));
        }
        thongBao.ghi(LoaiNhatKy.THANH_TOAN, chu.getEmail(), "Nhận cọc " + d.getMa(), d, d.getTienCoc(), false);
    }

    public void chuaNhanCoc(Long id, NguoiDung chu) {
        DatSan d = cuaChuSan(id, chu);
        if (d.getBaoCocLuc() == null || d.getNhanCocLuc() != null) throw new NghiepVuException("Lịch này không chờ xác nhận tiền cọc");
        d.setBaoCocLuc(null);
        if (d.getTrangThai() == TrangThaiDat.CHO_COC) {
            // Khách có thêm 30 phút để kiểm tra và chuyển lại
            d.setHanCoc(hanCocMoi(d));
        } else {
            d.setTienHoan(0);
            d.setTrangThaiHoan(TrangThaiHoan.KHONG);
        }
        thongBao.gui(d.getKhach(), "Chủ sân chưa nhận được cọc", "Chủ sân chưa nhận được tiền cọc của " + moTa(d)
            + ". Hãy kiểm tra giao dịch hoặc liên hệ chủ sân qua số " + Objects.requireNonNullElse(chu.getSoDienThoai(), "(chưa có)") + ".", lienKet(d));
        thongBao.ghi(LoaiNhatKy.THANH_TOAN, chu.getEmail(), "Chưa nhận được cọc " + d.getMa(), d, d.getTienCoc(), true);
    }

    public void daHoanCoc(Long id, NguoiDung chu) {
        DatSan d = cuaChuSan(id, chu);
        if (d.getTrangThaiHoan() != TrangThaiHoan.CHO_HOAN) throw new NghiepVuException("Lịch này không chờ hoàn cọc");
        if (d.getNhanCocLuc() == null) throw new NghiepVuException("Hãy xác nhận đã nhận cọc trước khi ghi nhận hoàn");
        d.setTrangThaiHoan(TrangThaiHoan.DA_HOAN);
        d.setHoanLuc(bayGio());
        thongBao.gui(d.getKhach(), "Đã hoàn cọc", "Chủ sân đã hoàn " + DinhDang.tien(d.getTienHoan()) + " cho " + moTa(d) + ".", lienKet(d));
        thongBao.ghi(LoaiNhatKy.THANH_TOAN, chu.getEmail(), "Hoàn cọc " + d.getMa(), d, d.getTienHoan(), false);
    }

    public void thuDu(Long id, NguoiDung chu) {
        DatSan d = cuaChuSan(id, chu);
        if (d.getThuDuLuc() != null || !Set.of(TrangThaiDat.DA_DAT_COC, TrangThaiDat.HOAN_THANH).contains(d.getTrangThai()))
            throw new NghiepVuException("Lịch này không còn khoản cần thu");
        if (bayGio().isBefore(d.getBatDau())) throw new NghiepVuException("Phần còn lại được thu tại sân, từ giờ bắt đầu trận");
        d.setThuDuLuc(bayGio());
        thongBao.gui(d.getKhach(), "Đã thanh toán đủ", "Chủ sân đã nhận đủ tiền cho " + moTa(d) + ". Biên nhận đã sẵn sàng.", "/bien-nhan/" + d.getId());
        thongBao.ghi(LoaiNhatKy.THANH_TOAN, chu.getEmail(), "Thu phần còn lại " + d.getMa(), d, d.getConLai(), false);
    }

    // ----- Hệ thống -----

    @Transactional(readOnly = true)
    public List<Long> canXuLyTuDong() {
        return repo.canXuLy(DatSanRepository.GIU_CHO, LocalDate.now(dongHo).plusDays(1), bayGio());
    }

    /** Hủy lịch quá hạn, hoàn thành lịch đã đá xong và nhắc lịch sắp tới. */
    public void xuLyTuDong(Long id) {
        DatSan d = repo.khoa(id).orElse(null);
        if (d == null) return;
        LocalDateTime luc = bayGio();
        switch (d.getTrangThai()) {
            case CHO_XAC_NHAN -> {
                if (!luc.isBefore(d.getBatDau())) tuHuy(d, "Chủ sân không xác nhận trước giờ bắt đầu", "/chu-san/dat-san");
            }
            case CHO_COC -> {
                if (d.getBaoCocLuc() == null && !luc.isBefore(d.getHanCoc()))
                    tuHuy(d, "Quá thời hạn thanh toán tiền cọc", "/chu-san/dat-san");
            }
            case DA_DAT_COC -> {
                if (!luc.isBefore(d.getKetThuc())) {
                    d.setTrangThai(TrangThaiDat.HOAN_THANH);
                    thongBao.gui(d.getKhach(), "Mời bạn đánh giá sân", "Bạn vừa hoàn thành " + moTa(d) + ". Hãy để lại đánh giá nhé!", lienKet(d));
                } else if (!d.isDaNhac() && luc.isBefore(d.getBatDau()) && !luc.isBefore(d.getBatDau().minus(NHAC_TRUOC))) {
                    d.setDaNhac(true);
                    thongBao.gui(d.getKhach(), "Sắp đến giờ đá", "Nhắc bạn: " + moTa(d) + ". Phần còn lại trả tại sân: "
                        + DinhDang.tien(d.getConLai()) + ".", lienKet(d));
                }
            }
            default -> { }
        }
    }

    private void tuHuy(DatSan d, String lyDo, String lienKetChu) {
        d.setTrangThai(TrangThaiDat.DA_HUY);
        d.setLyDo(lyDo);
        String nd = "Lịch " + moTa(d) + " đã tự động hủy. Lý do: " + lyDo + ".";
        thongBao.gui(d.getKhach(), "Lịch đặt sân đã tự hủy", nd, lienKet(d));
        thongBao.gui(d.getSan().getChuSan(), "Lịch đặt sân đã tự hủy", nd, lienKetChu);
        thongBao.ghi(LoaiNhatKy.HUY_SAN, HE_THONG, "Tự hủy " + moTa(d) + ": " + lyDo, d, null, false);
    }

    // ----- Dùng chung -----

    private DatSan cuaKhach(Long id, NguoiDung khach) {
        return repo.khoa(id).filter(d -> d.getKhach().getId().equals(khach.getId())).orElseThrow(KhongTimThayException::new);
    }

    private DatSan cuaChuSan(Long id, NguoiDung chu) {
        return repo.khoa(id).filter(d -> d.getSan().getChuSan().getId().equals(chu.getId())).orElseThrow(KhongTimThayException::new);
    }

    private void canTrangThai(DatSan d, TrangThaiDat can) {
        if (d.getTrangThai() != can)
            throw new NghiepVuException("Lịch đang ở trạng thái \"" + d.getTrangThai().getNhan() + "\", không thể thực hiện thao tác này");
    }

    private static String moTa(DatSan d) {
        return "sân \"" + d.getSan().getTen() + "\" " + DinhDang.khung(d.getPhutBatDau(), d.getPhutKetThuc())
            + " ngày " + DinhDang.ngay(d.getNgay());
    }

    private static String lienKet(DatSan d) { return "/khach/dat-san/" + d.getId(); }

    private LocalDateTime bayGio() { return LocalDateTime.now(dongHo); }
}
