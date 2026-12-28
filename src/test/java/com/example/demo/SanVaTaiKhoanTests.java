package com.example.demo;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;

import com.example.demo.Entity.*;
import com.example.demo.Form.*;
import com.example.demo.Service.*;
import java.util.regex.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SanVaTaiKhoanTests extends KiemThuChung {

    SanBongForm form() {
        SanBongForm f = new SanBongForm();
        f.setTen("Sân mới");
        f.setDiaChi("Pleiku");
        f.setLoaiSan(7);
        f.setGiaMoiGio(300_000);
        return f;
    }

    String thuCuoi(String email) {
        ArgumentCaptor<String> nd = ArgumentCaptor.forClass(String.class);
        verify(thu, org.mockito.Mockito.atLeastOnce()).gui(eq(email), anyString(), nd.capture());
        return nd.getValue();
    }

    String tim(String mau, String s) {
        Matcher m = Pattern.compile(mau).matcher(s);
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    @Test
    void sanMoiPhaiDuocDuyetMoiHienThi() {
        NguoiDung chu = nguoi(VaiTro.CHU_SAN), admin = nguoi(VaiTro.QUAN_TRI);
        sanService.them(chu, form(), null, null);
        SanBong s = sanService.cuaChuSan(chu.getId()).getFirst();
        assertThatThrownBy(() -> sanService.congKhai(s.getId())).isInstanceOf(KhongTimThayException.class);
        sanService.tuChoi(s.getId(), admin, "Thiếu giấy phép");
        sanService.sua(s.getId(), chu, form(), null, null);
        sanService.duyet(s.getId(), admin);
        assertThat(sanService.congKhai(s.getId()).getTen()).isEqualTo("Sân mới");
    }

    @Test
    void moiChuSanToiDa10San() {
        NguoiDung chu = nguoi(VaiTro.CHU_SAN);
        for (int i = 0; i < 10; i++) sanService.them(chu, form(), null, null);
        assertThatThrownBy(() -> sanService.them(chu, form(), null, null)).hasMessageContaining("tối đa 10 sân");
    }

    @Test
    void khongKhoaKhungGioVaKhongXoaKhiConLichDat() {
        NguoiDung chu = nguoi(VaiTro.CHU_SAN), khach = nguoi(VaiTro.KHACH_THUE), admin = nguoi(VaiTro.QUAN_TRI);
        SanBong s = san(chu);
        DatSan d = datSan.dat(khach, s.getId(), HOM_NAY.plusDays(1), 1080, null, null);
        assertThatThrownBy(() -> sanService.khoaKhung(s.getId(), chu, HOM_NAY.plusDays(1), 1080, 1140))
            .hasMessage("Khung giờ đang có lịch đặt, không thể khóa");
        assertThatThrownBy(() -> sanService.xoa(s.getId(), chu)).hasMessageContaining("Không thể xóa sân");
        assertThatThrownBy(() -> sanService.cauHinhGio(s.getId(), chu, "06:00", "17:00", 60, 30)).hasMessageContaining("ngoài giờ");
        assertThatThrownBy(() -> taiKhoan.xoa(khach.getId(), admin)).hasMessageContaining("Không thể xóa tài khoản đã cọc sân");
        assertThatThrownBy(() -> taiKhoan.xoa(chu.getId(), admin)).hasMessageContaining("Không thể xóa tài khoản đã cọc sân");
        datSan.huy(d.getId(), khach);
        taiKhoan.xoa(khach.getId(), admin);
        assertThat(nguoiRepo.findByEmail(khach.getEmail())).isEmpty();
        sanService.xoa(s.getId(), chu);
        assertThat(sanService.cuaChuSan(chu.getId())).isEmpty();
    }

    @Test
    void giaCaoDiemVaGioHoatDong() {
        NguoiDung chu = nguoi(VaiTro.CHU_SAN);
        SanBong s = san(chu);
        sanService.cauHinhGio(s.getId(), chu, "06:00", "00:00", 90, 50);
        sanService.themGia(s.getId(), chu, "18:00", "21:00", 300_000);
        assertThatThrownBy(() -> sanService.themGia(s.getId(), chu, "20:00", "22:00", 1_000)).hasMessageContaining("đã có giá riêng");
        assertThatThrownBy(() -> sanService.cauHinhGio(s.getId(), chu, "10:00", "09:00", 60, 30)).hasMessageContaining("trước giờ đóng cửa");
        assertThatThrownBy(() -> sanService.cauHinhGio(s.getId(), chu, "06:00", "22:00", 60, 60)).hasMessageContaining("20%");
        var lich = sanService.lich(sanRepo.findById(s.getId()).orElseThrow(), HOM_NAY.plusDays(1));
        assertThat(lich).hasSize(12);
        assertThat(lich.getFirst().gia()).isEqualTo(300_000);
        assertThat(lich.stream().filter(k -> k.batDau() == 1080).findFirst().orElseThrow().gia()).isEqualTo(450_000);
    }

    @Test
    void timKiemKhongDauVaTheoGioTrong() {
        NguoiDung chu = nguoi(VaiTro.CHU_SAN), khach = nguoi(VaiTro.KHACH_THUE);
        SanBong s = san(chu);
        String ten = "san dong da " + s.getTen().replaceAll("\\D", "");
        var t = new SanBongService.TieuChi(ten, "pleiku", 5, 100_000, 200_000, HOM_NAY.plusDays(1), "18:30");
        assertThat(sanService.timKiem(t)).extracting(SanBong::getId).contains(s.getId());
        datSan.dat(khach, s.getId(), HOM_NAY.plusDays(1), 1080, null, null);
        assertThat(sanService.timKiem(t)).extracting(SanBong::getId).doesNotContain(s.getId());
    }

    @Test
    void dangKyPhaiKichHoatVaKhongTuPhongQuanTri() {
        DangKyForm f = new DangKyForm();
        f.setHoTen("Nguyễn Văn A");
        f.setEmail("  Moi@Test.vn ");
        f.setMatKhau("abc123");
        f.setSoDienThoai("0987654321");
        f.setVaiTro(VaiTro.QUAN_TRI);
        taiKhoan.dangKy(f);
        NguoiDung n = nguoiRepo.findByEmail("moi@test.vn").orElseThrow();
        assertThat(n.getVaiTro()).isEqualTo(VaiTro.KHACH_THUE);
        assertThat(n.getTrangThai()).isEqualTo(TrangThaiTaiKhoan.CHO_XAC_THUC);
        String ma = tim("ma=([0-9a-f]+)", thuCuoi("moi@test.vn"));
        taiKhoan.kichHoat(ma);
        assertThat(nguoiRepo.findByEmail("moi@test.vn").orElseThrow().getTrangThai()).isEqualTo(TrangThaiTaiKhoan.HOAT_DONG);
        assertThatThrownBy(() -> taiKhoan.kichHoat(ma)).isInstanceOf(NghiepVuException.class);
    }

    @Test
    void otpHetHanDungMotLanVaGioiHanSoLanThu() {
        NguoiDung n = nguoi(VaiTro.KHACH_THUE);
        taiKhoan.guiOtp(n.getEmail());
        assertThatThrownBy(() -> taiKhoan.guiOtp(n.getEmail())).hasMessageContaining("vừa được gửi");
        String otp = tim("là (\\d{6})", thuCuoi(n.getEmail()));
        dongHo.luc = dongHo.luc.plusMinutes(5);
        assertThatThrownBy(() -> taiKhoan.datLaiMatKhau(n.getEmail(), otp, "matkhau2")).hasMessage("Mã OTP không hợp lệ");

        taiKhoan.guiOtp(n.getEmail());
        String otp2 = tim("là (\\d{6})", thuCuoi(n.getEmail()));
        taiKhoan.datLaiMatKhau(n.getEmail(), otp2, "matkhau2");
        assertThat(encoder.matches("matkhau2", nguoiRepo.findByEmail(n.getEmail()).orElseThrow().getMatKhau())).isTrue();
        assertThatThrownBy(() -> taiKhoan.datLaiMatKhau(n.getEmail(), otp2, "matkhau3")).hasMessage("Mã OTP không hợp lệ");

        dongHo.luc = dongHo.luc.plusMinutes(2);
        taiKhoan.guiOtp(n.getEmail());
        String otp3 = tim("là (\\d{6})", thuCuoi(n.getEmail()));
        String sai = otp3.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 5; i++) assertThatThrownBy(() -> taiKhoan.datLaiMatKhau(n.getEmail(), sai, "matkhau3"));
        assertThatThrownBy(() -> taiKhoan.datLaiMatKhau(n.getEmail(), otp3, "matkhau3")).hasMessage("Mã OTP không hợp lệ");
    }
}
