package com.example.demo.Form;

import com.example.demo.Entity.NguoiDung;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public class HoSoForm {
    @NotBlank(message = "Vui lòng nhập họ và tên")
    @Pattern(regexp = "^$|^[\\p{L}\\p{M} ]{2,255}$", message = "Họ tên từ 2 ký tự, không chứa số hay ký tự đặc biệt")
    private String hoTen;
    @Pattern(regexp = "^$|^\\d{10,11}$", message = "Số điện thoại gồm 10–11 chữ số")
    private String soDienThoai;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Past(message = "Ngày sinh phải ở trong quá khứ")
    private LocalDate ngaySinh;
    @Pattern(regexp = "^$|^(Nam|Nữ|Khác)$", message = "Giới tính không hợp lệ")
    private String gioiTinh;
    @Pattern(regexp = "^$|^\\d{6}$", message = "Ngân hàng không hợp lệ")
    private String maNganHang;
    @Pattern(regexp = "^$|^[0-9A-Za-z]{6,19}$", message = "Số tài khoản gồm 6–19 chữ hoặc số")
    private String soTaiKhoan;
    @Size(max = 100, message = "Tên chủ tài khoản tối đa 100 ký tự")
    private String tenTaiKhoan;
    @Pattern(regexp = "^$|^\\d{10,11}$", message = "Số MoMo gồm 10–11 chữ số")
    private String soMomo;
    @Pattern(regexp = "^$|^\\d{10,11}$", message = "Số ZaloPay gồm 10–11 chữ số")
    private String soZalopay;

    public static HoSoForm tu(NguoiDung n) {
        HoSoForm f = new HoSoForm();
        f.hoTen = n.getHoTen();
        f.soDienThoai = n.getSoDienThoai();
        f.ngaySinh = n.getNgaySinh();
        f.gioiTinh = n.getGioiTinh();
        f.maNganHang = n.getMaNganHang();
        f.soTaiKhoan = n.getSoTaiKhoan();
        f.tenTaiKhoan = n.getTenTaiKhoan();
        f.soMomo = n.getSoMomo();
        f.soZalopay = n.getSoZalopay();
        return f;
    }

    public String getHoTen() { return hoTen; }
    public void setHoTen(String v) { hoTen = v == null ? null : v.trim(); }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String v) { soDienThoai = v; }
    public LocalDate getNgaySinh() { return ngaySinh; }
    public void setNgaySinh(LocalDate v) { ngaySinh = v; }
    public String getGioiTinh() { return gioiTinh; }
    public void setGioiTinh(String v) { gioiTinh = v; }
    public String getMaNganHang() { return maNganHang; }
    public void setMaNganHang(String v) { maNganHang = v; }
    public String getSoTaiKhoan() { return soTaiKhoan; }
    public void setSoTaiKhoan(String v) { soTaiKhoan = v; }
    public String getTenTaiKhoan() { return tenTaiKhoan; }
    public void setTenTaiKhoan(String v) { tenTaiKhoan = v; }
    public String getSoMomo() { return soMomo; }
    public void setSoMomo(String v) { soMomo = v; }
    public String getSoZalopay() { return soZalopay; }
    public void setSoZalopay(String v) { soZalopay = v; }
}
