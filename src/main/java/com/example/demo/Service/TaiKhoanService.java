package com.example.demo.Service;

import com.example.demo.Entity.*;
import com.example.demo.Form.*;
import com.example.demo.Repository.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class TaiKhoanService {
    static final int SAI_TOI_DA = 5;
    static final Duration THOI_GIAN_KHOA = Duration.ofMinutes(15);
    static final Duration HAN_OTP = Duration.ofMinutes(5);
    static final Duration HAN_KICH_HOAT = Duration.ofHours(24);
    static final Duration CHO_GUI_LAI = Duration.ofSeconds(60);

    private final NguoiDungRepository repo;
    private final MaXacThucRepository maRepo;
    private final DatSanRepository datRepo;
    private final SanBongRepository sanRepo;
    private final PasswordEncoder encoder;
    private final ThuService thu;
    private final ThongBaoService thongBao;
    private final TepService tep;
    private final Clock dongHo;
    private final String diaChiWeb;
    private final SecureRandom ngauNhien = new SecureRandom();

    public TaiKhoanService(NguoiDungRepository repo, MaXacThucRepository maRepo, DatSanRepository datRepo,
                           SanBongRepository sanRepo, PasswordEncoder encoder, ThuService thu, ThongBaoService thongBao,
                           TepService tep, Clock dongHo, @Value("${app.dia-chi-web}") String diaChiWeb) {
        this.repo = repo;
        this.maRepo = maRepo;
        this.datRepo = datRepo;
        this.sanRepo = sanRepo;
        this.encoder = encoder;
        this.thu = thu;
        this.thongBao = thongBao;
        this.tep = tep;
        this.dongHo = dongHo;
        this.diaChiWeb = diaChiWeb;
    }

    public static String chuanHoa(String email) { return email == null ? "" : email.trim().toLowerCase(Locale.ROOT); }

    // ----- Đăng ký và kích hoạt -----

    public boolean emailDaDung(String email) { return repo.existsByEmail(chuanHoa(email)); }

    public void dangKy(DangKyForm f) {
        // Người dùng chỉ được tự chọn khách thuê hoặc chủ sân
        VaiTro vaiTro = f.getVaiTro() == VaiTro.CHU_SAN ? VaiTro.CHU_SAN : VaiTro.KHACH_THUE;
        NguoiDung n = repo.saveAndFlush(new NguoiDung(chuanHoa(f.getEmail()), encoder.encode(f.getMatKhau()), f.getHoTen(),
            f.getSoDienThoai(), vaiTro, TrangThaiTaiKhoan.CHO_XAC_THUC, bayGio()));
        guiLienKetKichHoat(n);
        thongBao.ghi(LoaiNhatKy.TAI_KHOAN, n.getEmail(), "Đăng ký tài khoản " + vaiTro.getNhan());
    }

    private void guiLienKetKichHoat(NguoiDung n) {
        byte[] b = new byte[32];
        ngauNhien.nextBytes(b);
        String ma = HexFormat.of().formatHex(b);
        luuMa(n, false, bam(ma), HAN_KICH_HOAT);
        thu.gui(n.getEmail(), "[FMS] Kích hoạt tài khoản", "Chào " + n.getHoTen()
            + ",\n\nMở liên kết sau để kích hoạt tài khoản (có hiệu lực 24 giờ):\n" + diaChiWeb + "/kich-hoat?ma=" + ma);
    }

    /** Không báo email có tồn tại hay không. */
    public void guiLaiKichHoat(String email) {
        repo.khoaTheoEmail(chuanHoa(email))
            .filter(n -> n.getTrangThai() == TrangThaiTaiKhoan.CHO_XAC_THUC)
            .filter(n -> !vuaGui(n, false))
            .ifPresent(this::guiLienKetKichHoat);
    }

    public void kichHoat(String ma) {
        MaXacThuc m = maRepo.findByMaBamAndOtpFalse(bam(ma))
            .filter(x -> !x.isDaDung() && x.getHetHan().isAfter(bayGio()))
            .orElseThrow(() -> new NghiepVuException("Liên kết kích hoạt không hợp lệ hoặc đã hết hạn"));
        m.setDaDung(true);
        NguoiDung n = m.getNguoiDung();
        if (n.getTrangThai() == TrangThaiTaiKhoan.CHO_XAC_THUC) n.setTrangThai(TrangThaiTaiKhoan.HOAT_DONG);
    }

    // ----- Quên mật khẩu -----

    public void guiOtp(String email) {
        NguoiDung n = repo.khoaTheoEmail(chuanHoa(email))
            .filter(x -> x.getTrangThai() == TrangThaiTaiKhoan.HOAT_DONG)
            .orElseThrow(() -> new NghiepVuException("Địa chỉ email không hợp lệ"));
        if (vuaGui(n, true)) throw new NghiepVuException("Mã OTP vừa được gửi, vui lòng chờ 1 phút rồi thử lại");
        String otp = String.format("%06d", ngauNhien.nextInt(1_000_000));
        luuMa(n, true, bam(n.getId() + ":" + otp), HAN_OTP);
        thu.gui(n.getEmail(), "[FMS] Mã OTP đặt lại mật khẩu",
            "Mã OTP của bạn là " + otp + ", có hiệu lực trong 5 phút. Không chia sẻ mã này cho bất kỳ ai.");
    }

    // Vẫn phải lưu số lần nhập sai khi ném lỗi
    @Transactional(noRollbackFor = NghiepVuException.class)
    public void datLaiMatKhau(String email, String otp, String matKhauMoi) {
        kiemTraMatKhau(matKhauMoi);
        NghiepVuException loi = new NghiepVuException("Mã OTP không hợp lệ");
        NguoiDung n = repo.khoaTheoEmail(chuanHoa(email))
            .filter(x -> x.getTrangThai() == TrangThaiTaiKhoan.HOAT_DONG).orElseThrow(() -> loi);
        MaXacThuc m = maRepo.findTopByNguoiDungIdAndOtpOrderByIdDesc(n.getId(), true).orElseThrow(() -> loi);
        if (m.isDaDung() || m.getSoLanThu() >= SAI_TOI_DA || !m.getHetHan().isAfter(bayGio())) throw loi;
        if (!m.getMaBam().equals(bam(n.getId() + ":" + (otp == null ? "" : otp.trim())))) {
            m.setSoLanThu(m.getSoLanThu() + 1);
            throw loi;
        }
        m.setDaDung(true);
        n.setMatKhau(encoder.encode(matKhauMoi));
        xoaDemSai(n);
        thongBao.ghi(LoaiNhatKy.TAI_KHOAN, n.getEmail(), "Đặt lại mật khẩu bằng OTP");
    }

    private void luuMa(NguoiDung n, boolean otp, String maBam, Duration han) {
        MaXacThuc m = new MaXacThuc();
        m.setNguoiDung(n);
        m.setOtp(otp);
        m.setMaBam(maBam);
        m.setNgayTao(bayGio());
        m.setHetHan(bayGio().plus(han));
        maRepo.save(m);
    }

    private boolean vuaGui(NguoiDung n, boolean otp) {
        return maRepo.findTopByNguoiDungIdAndOtpOrderByIdDesc(n.getId(), otp)
            .filter(m -> m.getNgayTao().plus(CHO_GUI_LAI).isAfter(bayGio())).isPresent();
    }

    private static String bam(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // ----- Đăng nhập -----

    /** Sai 5 lần liên tiếp trong 15 phút thì khóa tạm 15 phút. */
    public void dangNhapSai(String email) {
        repo.khoaTheoEmail(chuanHoa(email)).ifPresent(n -> {
            LocalDateTime luc = bayGio();
            if (n.getSaiLanDau() == null || n.getSaiLanDau().plus(THOI_GIAN_KHOA).isBefore(luc)) {
                n.setSoLanSai(0);
                n.setSaiLanDau(luc);
            }
            n.setSoLanSai(n.getSoLanSai() + 1);
            if (n.getSoLanSai() >= SAI_TOI_DA) {
                xoaDemSai(n);
                n.setKhoaDen(luc.plus(THOI_GIAN_KHOA));
                thongBao.ghi(LoaiNhatKy.TAI_KHOAN, n.getEmail(), "Khóa tạm 15 phút do đăng nhập sai 5 lần", null, null, true);
            }
        });
    }

    public void dangNhapDung(String email) { repo.khoaTheoEmail(chuanHoa(email)).ifPresent(this::xoaDemSai); }

    private void xoaDemSai(NguoiDung n) {
        n.setSoLanSai(0);
        n.setSaiLanDau(null);
        n.setKhoaDen(null);
    }

    // ----- Hồ sơ -----

    public void capNhatHoSo(Long id, HoSoForm f, MultipartFile anh) {
        NguoiDung n = repo.findById(id).orElseThrow(KhongTimThayException::new);
        String tenAnh = tep.luuAnh(anh);
        if (tenAnh != null) n.setAnhDaiDien(tenAnh);
        n.setHoTen(f.getHoTen());
        n.setSoDienThoai(rongThanhNull(f.getSoDienThoai()));
        n.setNgaySinh(f.getNgaySinh());
        n.setGioiTinh(rongThanhNull(f.getGioiTinh()));
        if (n.getVaiTro() == VaiTro.CHU_SAN) {
            n.setMaNganHang(rongThanhNull(f.getMaNganHang()));
            n.setSoTaiKhoan(rongThanhNull(f.getSoTaiKhoan()));
            n.setTenTaiKhoan(rongThanhNull(f.getTenTaiKhoan()));
            n.setSoMomo(rongThanhNull(f.getSoMomo()));
            n.setSoZalopay(rongThanhNull(f.getSoZalopay()));
        }
    }

    public void doiMatKhau(Long id, String cu, String moi, String nhapLai) {
        NguoiDung n = repo.findById(id).orElseThrow(KhongTimThayException::new);
        if (!encoder.matches(cu, n.getMatKhau())) throw new NghiepVuException("Mật khẩu hiện tại chưa đúng");
        kiemTraMatKhau(moi);
        if (!moi.equals(nhapLai)) throw new NghiepVuException("Mật khẩu nhập lại không khớp");
        n.setMatKhau(encoder.encode(moi));
    }

    private void kiemTraMatKhau(String mk) {
        if (mk == null || mk.length() < 6) throw new NghiepVuException("Mật khẩu cần ít nhất 6 ký tự");
        if (mk.length() > 64) throw new NghiepVuException("Mật khẩu tối đa 64 ký tự");
    }

    private static String rongThanhNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    // ----- Quản trị -----

    @Transactional(readOnly = true)
    public List<NguoiDung> timKiem(String tuKhoa, VaiTro vaiTro, TrangThaiTaiKhoan trangThai) {
        String k = SanBongService.boDau(tuKhoa);
        return repo.findByTrangThaiNotOrderByNgayTaoDesc(TrangThaiTaiKhoan.DA_XOA).stream()
            .filter(n -> vaiTro == null || n.getVaiTro() == vaiTro)
            .filter(n -> trangThai == null || n.getTrangThai() == trangThai)
            .filter(n -> SanBongService.boDau(n.getHoTen()).contains(k) || n.getEmail().contains(k))
            .toList();
    }

    public void khoaMo(Long id, NguoiDung quanTri) {
        NguoiDung n = taiKhoanThuong(id);
        boolean khoa = n.getTrangThai() != TrangThaiTaiKhoan.DA_KHOA;
        n.setTrangThai(khoa ? TrangThaiTaiKhoan.DA_KHOA : TrangThaiTaiKhoan.HOAT_DONG);
        if (!khoa) xoaDemSai(n);
        thongBao.ghi(LoaiNhatKy.TAI_KHOAN, quanTri.getEmail(), (khoa ? "Khóa" : "Mở khóa") + " tài khoản " + n.getEmail());
    }

    /** Lịch sử giao dịch phải giữ lại nên tài khoản được xóa thông tin cá nhân thay vì xóa hẳn dòng dữ liệu. */
    public void xoa(Long id, NguoiDung quanTri) {
        NguoiDung n = taiKhoanThuong(id);
        // Khóa các sân trước khi đếm để không có lượt đặt mới chen vào
        List<SanBong> cacSan = sanRepo.cuaChuSan(id);
        cacSan.forEach(s -> sanRepo.khoa(s.getId()));
        if (datRepo.demDangDoCuaNguoi(id, DatSanRepository.GIU_CHO) > 0)
            throw new NghiepVuException("Không thể xóa tài khoản đã cọc sân hoặc còn lịch đang hoạt động");
        cacSan.forEach(s -> s.setTrangThai(TrangThaiSan.DA_XOA));
        String emailCu = n.getEmail();
        n.setEmail("da-xoa-" + id + "@fms.invalid");
        n.setHoTen("Tài khoản đã xóa");
        n.setMatKhau("");
        n.setSoDienThoai(null);
        n.setAnhDaiDien(null);
        n.setNgaySinh(null);
        n.setGioiTinh(null);
        n.setMaNganHang(null);
        n.setSoTaiKhoan(null);
        n.setTenTaiKhoan(null);
        n.setSoMomo(null);
        n.setSoZalopay(null);
        n.setTrangThai(TrangThaiTaiKhoan.DA_XOA);
        thongBao.ghi(LoaiNhatKy.TAI_KHOAN, quanTri.getEmail(), "Xóa tài khoản " + emailCu);
    }

    private NguoiDung taiKhoanThuong(Long id) {
        NguoiDung n = repo.khoa(id).filter(x -> x.getTrangThai() != TrangThaiTaiKhoan.DA_XOA)
            .orElseThrow(KhongTimThayException::new);
        if (n.getVaiTro() == VaiTro.QUAN_TRI) throw new NghiepVuException("Không thể khóa hoặc xóa tài khoản quản trị");
        return n;
    }

    private LocalDateTime bayGio() { return LocalDateTime.now(dongHo); }
}
