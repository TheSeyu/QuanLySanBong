package com.example.demo.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Nhật ký giao dịch và thao tác quản trị. */
@Entity
@Table(name = "nhat_ky")
public class NhatKy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private LocalDateTime thoiGian;
    private String nguoiThucHien;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LoaiNhatKy loai;
    @Column(length = 1000)
    private String noiDung;
    private Long datSanId;
    private Integer soTien;
    private boolean loi;

    public Long getId() { return id; }
    public LocalDateTime getThoiGian() { return thoiGian; }
    public void setThoiGian(LocalDateTime thoiGian) { this.thoiGian = thoiGian; }
    public String getNguoiThucHien() { return nguoiThucHien; }
    public void setNguoiThucHien(String nguoiThucHien) { this.nguoiThucHien = nguoiThucHien; }
    public LoaiNhatKy getLoai() { return loai; }
    public void setLoai(LoaiNhatKy loai) { this.loai = loai; }
    public String getNoiDung() { return noiDung; }
    public void setNoiDung(String noiDung) { this.noiDung = noiDung; }
    public Long getDatSanId() { return datSanId; }
    public void setDatSanId(Long datSanId) { this.datSanId = datSanId; }
    public Integer getSoTien() { return soTien; }
    public void setSoTien(Integer soTien) { this.soTien = soTien; }
    public boolean isLoi() { return loi; }
    public void setLoi(boolean loi) { this.loi = loi; }
}
