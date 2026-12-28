package com.example.demo.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Sân bóng và cấu hình lịch hoạt động của sân. */
@Entity
@Table(name = "san")
public class SanBong {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private NguoiDung chuSan;
    @Column(nullable = false)
    private String ten;
    @Column(nullable = false, length = 500)
    private String diaChi;
    private int loaiSan; // 5, 7 hoặc 11 người
    private int giaMoiGio;
    @Column(length = 2000)
    private String moTa;
    private String anh;
    private String giayPhep;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TrangThaiSan trangThai = TrangThaiSan.CHO_DUYET;
    @Column(length = 500)
    private String lyDoTuChoi;
    private boolean dangMo = true;
    private LocalDateTime ngayTao;

    // Giờ được lưu bằng số phút tính từ 0h: 6h = 360, 24h = 1440
    private int phutMo = 360;
    private int phutDong = 1320;
    private int thoiLuongSlot = 60;
    private int phanTramCoc = 30;

    private double diemTrungBinh;
    private int soDanhGia;

    public boolean isNhanKhach() {
        return dangMo && trangThai == TrangThaiSan.HOAT_DONG;
    }

    public Long getId() { return id; }
    public NguoiDung getChuSan() { return chuSan; }
    public void setChuSan(NguoiDung chuSan) { this.chuSan = chuSan; }
    public String getTen() { return ten; }
    public void setTen(String ten) { this.ten = ten; }
    public String getDiaChi() { return diaChi; }
    public void setDiaChi(String diaChi) { this.diaChi = diaChi; }
    public int getLoaiSan() { return loaiSan; }
    public void setLoaiSan(int loaiSan) { this.loaiSan = loaiSan; }
    public int getGiaMoiGio() { return giaMoiGio; }
    public void setGiaMoiGio(int giaMoiGio) { this.giaMoiGio = giaMoiGio; }
    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }
    public String getAnh() { return anh; }
    public void setAnh(String anh) { this.anh = anh; }
    public String getGiayPhep() { return giayPhep; }
    public void setGiayPhep(String giayPhep) { this.giayPhep = giayPhep; }
    public TrangThaiSan getTrangThai() { return trangThai; }
    public void setTrangThai(TrangThaiSan trangThai) { this.trangThai = trangThai; }
    public String getLyDoTuChoi() { return lyDoTuChoi; }
    public void setLyDoTuChoi(String lyDoTuChoi) { this.lyDoTuChoi = lyDoTuChoi; }
    public boolean isDangMo() { return dangMo; }
    public void setDangMo(boolean dangMo) { this.dangMo = dangMo; }
    public LocalDateTime getNgayTao() { return ngayTao; }
    public void setNgayTao(LocalDateTime ngayTao) { this.ngayTao = ngayTao; }
    public int getPhutMo() { return phutMo; }
    public void setPhutMo(int phutMo) { this.phutMo = phutMo; }
    public int getPhutDong() { return phutDong; }
    public void setPhutDong(int phutDong) { this.phutDong = phutDong; }
    public int getThoiLuongSlot() { return thoiLuongSlot; }
    public void setThoiLuongSlot(int thoiLuongSlot) { this.thoiLuongSlot = thoiLuongSlot; }
    public int getPhanTramCoc() { return phanTramCoc; }
    public void setPhanTramCoc(int phanTramCoc) { this.phanTramCoc = phanTramCoc; }
    public double getDiemTrungBinh() { return diemTrungBinh; }
    public void setDiemTrungBinh(double diemTrungBinh) { this.diemTrungBinh = diemTrungBinh; }
    public int getSoDanhGia() { return soDanhGia; }
    public void setSoDanhGia(int soDanhGia) { this.soDanhGia = soDanhGia; }
}
