package com.example.demo.Entity;

import jakarta.persistence.*;
import java.time.LocalDate;

/** Khoảng giờ chủ sân khóa trong một ngày; ngày nghỉ là khóa từ 0h đến 24h. */
@Entity
@Table(name = "lich_khoa")
public class LichKhoa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private SanBong san;
    @Column(nullable = false)
    private LocalDate ngay;
    private int phutBatDau;
    private int phutKetThuc;

    public boolean isCaNgay() {
        return phutBatDau == 0 && phutKetThuc == 1440;
    }

    public Long getId() { return id; }
    public SanBong getSan() { return san; }
    public void setSan(SanBong san) { this.san = san; }
    public LocalDate getNgay() { return ngay; }
    public void setNgay(LocalDate ngay) { this.ngay = ngay; }
    public int getPhutBatDau() { return phutBatDau; }
    public void setPhutBatDau(int phutBatDau) { this.phutBatDau = phutBatDau; }
    public int getPhutKetThuc() { return phutKetThuc; }
    public void setPhutKetThuc(int phutKetThuc) { this.phutKetThuc = phutKetThuc; }
}
