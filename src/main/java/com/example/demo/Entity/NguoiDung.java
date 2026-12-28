package com.example.demo.Entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Tài khoản của khách thuê, chủ sân và quản trị viên. */
@Entity
@Table(name = "tai_khoan")
public class NguoiDung {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String email;
    private String matKhau;
    private String hoTen;
    @Column(length = 15)
    private String soDienThoai;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VaiTro vaiTro;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TrangThaiTaiKhoan trangThai;
    private String anhDaiDien;
    private LocalDate ngaySinh;
    @Column(length = 10)
    private String gioiTinh;
    private LocalDateTime ngayTao;

    // Chống dò mật khẩu
    private int soLanSai;
    private LocalDateTime saiLanDau;
    private LocalDateTime khoaDen;

    // Nơi chủ sân nhận tiền cọc
    @Column(length = 10)
    private String maNganHang;
    @Column(length = 30)
    private String soTaiKhoan;
    private String tenTaiKhoan;
    @Column(length = 15)
    private String soMomo;
    @Column(length = 15)
    private String soZalopay;

    public NguoiDung() {}

    public NguoiDung(String email, String matKhau, String hoTen, String soDienThoai,
                     VaiTro vaiTro, TrangThaiTaiKhoan trangThai, LocalDateTime ngayTao) {
        this.email = email;
        this.matKhau = matKhau;
        this.hoTen = hoTen;
        this.soDienThoai = soDienThoai;
        this.vaiTro = vaiTro;
        this.trangThai = trangThai;
        this.ngayTao = ngayTao;
    }

    public boolean isCoTaiKhoanNganHang() {
        return maNganHang != null && soTaiKhoan != null;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMatKhau() { return matKhau; }
    public void setMatKhau(String matKhau) { this.matKhau = matKhau; }
    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = hoTen; }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String soDienThoai) { this.soDienThoai = soDienThoai; }
    public VaiTro getVaiTro() { return vaiTro; }
    public void setVaiTro(VaiTro vaiTro) { this.vaiTro = vaiTro; }
    public TrangThaiTaiKhoan getTrangThai() { return trangThai; }
    public void setTrangThai(TrangThaiTaiKhoan trangThai) { this.trangThai = trangThai; }
    public String getAnhDaiDien() { return anhDaiDien; }
    public void setAnhDaiDien(String anhDaiDien) { this.anhDaiDien = anhDaiDien; }
    public LocalDate getNgaySinh() { return ngaySinh; }
    public void setNgaySinh(LocalDate ngaySinh) { this.ngaySinh = ngaySinh; }
    public String getGioiTinh() { return gioiTinh; }
    public void setGioiTinh(String gioiTinh) { this.gioiTinh = gioiTinh; }
    public LocalDateTime getNgayTao() { return ngayTao; }
    public void setNgayTao(LocalDateTime ngayTao) { this.ngayTao = ngayTao; }
    public int getSoLanSai() { return soLanSai; }
    public void setSoLanSai(int soLanSai) { this.soLanSai = soLanSai; }
    public LocalDateTime getSaiLanDau() { return saiLanDau; }
    public void setSaiLanDau(LocalDateTime saiLanDau) { this.saiLanDau = saiLanDau; }
    public LocalDateTime getKhoaDen() { return khoaDen; }
    public void setKhoaDen(LocalDateTime khoaDen) { this.khoaDen = khoaDen; }
    public String getMaNganHang() { return maNganHang; }
    public void setMaNganHang(String maNganHang) { this.maNganHang = maNganHang; }
    public String getSoTaiKhoan() { return soTaiKhoan; }
    public void setSoTaiKhoan(String soTaiKhoan) { this.soTaiKhoan = soTaiKhoan; }
    public String getTenTaiKhoan() { return tenTaiKhoan; }
    public void setTenTaiKhoan(String tenTaiKhoan) { this.tenTaiKhoan = tenTaiKhoan; }
    public String getSoMomo() { return soMomo; }
    public void setSoMomo(String soMomo) { this.soMomo = soMomo; }
    public String getSoZalopay() { return soZalopay; }
    public void setSoZalopay(String soZalopay) { this.soZalopay = soZalopay; }
}
