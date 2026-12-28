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

    private final DatSanRepository repo;
    private final SanBongRepository sanRepo;
    private final SanBongService sanService;
    private final ThongBaoService thongBao;
    private final Clock dongHo;

    public DatSanService(DatSanRepository repo, SanBongRepository sanRepo, SanBongService sanService,
                         ThongBaoService thongBao, Clock dongHo) {
        this.repo = repo;
        this.sanRepo = sanRepo;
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

    public static List<PhuongThuc> phuongThucNhan(NguoiDung chu) {
        List<PhuongThuc> kq = new ArrayList<>();
        if (chu.isCoTaiKhoanNganHang()) kq.add(PhuongThuc.CHUYEN_KHOAN);
        if (chu.getSoMomo() != null) kq.add(PhuongThuc.MOMO);
        if (chu.getSoZalopay() != null) kq.add(PhuongThuc.ZALOPAY);
        return kq;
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

    // ----- Dùng chung -----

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
