package com.example.demo.Entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Một lượt đặt sân, kèm tiền cọc, hoàn cọc và phần còn lại. */
@Entity
@Table(name = "dat_san", indexes = {@Index(columnList = "san_id, ngay"), @Index(columnList = "khach_id"), @Index(columnList = "trangThai")})
public class DatSan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    private long phienBan;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private SanBong san;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private NguoiDung khach;
    @Column(nullable = false)
    private LocalDate ngay;
    private int phutBatDau;
    private int phutKetThuc;
    private int tongTien;
    private int tienCoc;
    @Column(length = 500)
    private String ghiChu;
    private Integer soNguoi;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TrangThaiDat trangThai = TrangThaiDat.CHO_XAC_NHAN;
    @Column(length = 500)
    private String lyDo;
    private LocalDateTime ngayTao;

    // Tiền cọc
    private LocalDateTime hanCoc;
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private PhuongThuc phuongThuc;
    private String ghiChuCoc;
    private LocalDateTime baoCocLuc; // khách báo đã chuyển
    private LocalDateTime nhanCocLuc; // chủ sân xác nhận đã nhận

    // Hoàn cọc khi hủy
    private int tienHoan;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TrangThaiHoan trangThaiHoan = TrangThaiHoan.KHONG;
    private LocalDateTime hoanLuc;

    private LocalDateTime thuDuLuc; // chủ sân thu nốt phần còn lại
    private boolean daNhac;
    private boolean daDanhGia;

    public LocalDateTime getBatDau() { return ngay.atStartOfDay().plusMinutes(phutBatDau); }
    public LocalDateTime getKetThuc() { return ngay.atStartOfDay().plusMinutes(phutKetThuc); }
    public int getConLai() { return tongTien - tienCoc; }
    public String getMa() { return "FMS" + id; }

    public Long getId() { return id; }
    public long getPhienBan() { return phienBan; }
    public SanBong getSan() { return san; }
    public void setSan(SanBong san) { this.san = san; }
    public NguoiDung getKhach() { return khach; }
    public void setKhach(NguoiDung khach) { this.khach = khach; }
    public LocalDate getNgay() { return ngay; }
    public void setNgay(LocalDate ngay) { this.ngay = ngay; }
    public int getPhutBatDau() { return phutBatDau; }
    public void setPhutBatDau(int phutBatDau) { this.phutBatDau = phutBatDau; }
    public int getPhutKetThuc() { return phutKetThuc; }
    public void setPhutKetThuc(int phutKetThuc) { this.phutKetThuc = phutKetThuc; }
    public int getTongTien() { return tongTien; }
    public void setTongTien(int tongTien) { this.tongTien = tongTien; }
    public int getTienCoc() { return tienCoc; }
    public void setTienCoc(int tienCoc) { this.tienCoc = tienCoc; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
    public Integer getSoNguoi() { return soNguoi; }
    public void setSoNguoi(Integer soNguoi) { this.soNguoi = soNguoi; }
    public TrangThaiDat getTrangThai() { return trangThai; }
    public void setTrangThai(TrangThaiDat trangThai) { this.trangThai = trangThai; }
    public String getLyDo() { return lyDo; }
    public void setLyDo(String lyDo) { this.lyDo = lyDo; }
    public LocalDateTime getNgayTao() { return ngayTao; }
    public void setNgayTao(LocalDateTime ngayTao) { this.ngayTao = ngayTao; }
    public LocalDateTime getHanCoc() { return hanCoc; }
    public void setHanCoc(LocalDateTime hanCoc) { this.hanCoc = hanCoc; }
    public PhuongThuc getPhuongThuc() { return phuongThuc; }
    public void setPhuongThuc(PhuongThuc phuongThuc) { this.phuongThuc = phuongThuc; }
    public String getGhiChuCoc() { return ghiChuCoc; }
    public void setGhiChuCoc(String ghiChuCoc) { this.ghiChuCoc = ghiChuCoc; }
    public LocalDateTime getBaoCocLuc() { return baoCocLuc; }
    public void setBaoCocLuc(LocalDateTime baoCocLuc) { this.baoCocLuc = baoCocLuc; }
    public LocalDateTime getNhanCocLuc() { return nhanCocLuc; }
    public void setNhanCocLuc(LocalDateTime nhanCocLuc) { this.nhanCocLuc = nhanCocLuc; }
    public int getTienHoan() { return tienHoan; }
    public void setTienHoan(int tienHoan) { this.tienHoan = tienHoan; }
    public TrangThaiHoan getTrangThaiHoan() { return trangThaiHoan; }
    public void setTrangThaiHoan(TrangThaiHoan trangThaiHoan) { this.trangThaiHoan = trangThaiHoan; }
    public LocalDateTime getHoanLuc() { return hoanLuc; }
    public void setHoanLuc(LocalDateTime hoanLuc) { this.hoanLuc = hoanLuc; }
    public LocalDateTime getThuDuLuc() { return thuDuLuc; }
    public void setThuDuLuc(LocalDateTime thuDuLuc) { this.thuDuLuc = thuDuLuc; }
    public boolean isDaNhac() { return daNhac; }
    public void setDaNhac(boolean daNhac) { this.daNhac = daNhac; }
    public boolean isDaDanhGia() { return daDanhGia; }
    public void setDaDanhGia(boolean daDanhGia) { this.daDanhGia = daDanhGia; }
}
