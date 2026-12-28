package com.example.demo.Form;

import com.example.demo.Entity.VaiTro;
import jakarta.validation.constraints.*;

public class DangKyForm {
    @NotBlank(message = "Vui lòng nhập họ và tên")
    @Pattern(regexp = "^$|^[\\p{L}\\p{M} ]{2,50}$", message = "Họ tên từ 2–50 ký tự, không chứa số hay ký tự đặc biệt")
    private String hoTen;
    @NotBlank(message = "Vui lòng nhập email")
    @Pattern(regexp = "^$|^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "Email không đúng định dạng")
    @Size(max = 255, message = "Email quá dài")
    private String email;
    // bcrypt chỉ dùng 72 byte đầu nên giới hạn độ dài
    @NotNull(message = "Vui lòng nhập mật khẩu")
    @Size(min = 6, max = 64, message = "Mật khẩu cần ít nhất 6 ký tự (tối đa 64)")
    private String matKhau;
    private String nhapLai;
    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^$|^\\d{10,11}$", message = "Số điện thoại gồm 10–11 chữ số")
    private String soDienThoai;
    private VaiTro vaiTro = VaiTro.KHACH_THUE;

    public String getHoTen() { return hoTen; }
    public void setHoTen(String v) { hoTen = v == null ? null : v.trim(); }
    public String getEmail() { return email; }
    public void setEmail(String v) { email = v == null ? null : v.trim(); }
    public String getMatKhau() { return matKhau; }
    public void setMatKhau(String v) { matKhau = v; }
    public String getNhapLai() { return nhapLai; }
    public void setNhapLai(String v) { nhapLai = v; }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String v) { soDienThoai = v == null ? null : v.trim(); }
    public VaiTro getVaiTro() { return vaiTro; }
    public void setVaiTro(VaiTro v) { vaiTro = v; }
}
