package com.example.demo.Entity;

import jakarta.persistence.*;

/** Giá riêng cho một khoảng giờ (cao điểm / thấp điểm). */
@Entity
@Table(name = "khung_gia")
public class KhungGia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private SanBong san;
    private int phutTu;
    private int phutDen;
    private int giaMoiGio;

    public Long getId() { return id; }
    public SanBong getSan() { return san; }
    public void setSan(SanBong san) { this.san = san; }
    public int getPhutTu() { return phutTu; }
    public void setPhutTu(int phutTu) { this.phutTu = phutTu; }
    public int getPhutDen() { return phutDen; }
    public void setPhutDen(int phutDen) { this.phutDen = phutDen; }
    public int getGiaMoiGio() { return giaMoiGio; }
    public void setGiaMoiGio(int giaMoiGio) { this.giaMoiGio = giaMoiGio; }
}
