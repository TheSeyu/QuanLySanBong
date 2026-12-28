package com.example.demo.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Thông báo trong ứng dụng. */
@Entity
@Table(name = "thong_bao")
public class ThongBao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private NguoiDung nguoiNhan;
    @Column(length = 1000)
    private String noiDung;
    private String lienKet;
    private boolean daDoc;
    private LocalDateTime ngayTao;

    public Long getId() { return id; }
    public NguoiDung getNguoiNhan() { return nguoiNhan; }
    public void setNguoiNhan(NguoiDung nguoiNhan) { this.nguoiNhan = nguoiNhan; }
    public String getNoiDung() { return noiDung; }
    public void setNoiDung(String noiDung) { this.noiDung = noiDung; }
    public String getLienKet() { return lienKet; }
    public void setLienKet(String lienKet) { this.lienKet = lienKet; }
    public boolean isDaDoc() { return daDoc; }
    public void setDaDoc(boolean daDoc) { this.daDoc = daDoc; }
    public LocalDateTime getNgayTao() { return ngayTao; }
    public void setNgayTao(LocalDateTime ngayTao) { this.ngayTao = ngayTao; }
}
