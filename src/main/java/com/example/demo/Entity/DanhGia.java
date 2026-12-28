package com.example.demo.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Đánh giá của khách; mỗi lượt đặt chỉ có một đánh giá. */
@Entity
@Table(name = "danh_gia")
public class DanhGia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    private DatSan datSan;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private SanBong san;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private NguoiDung khach;
    private int soSao;
    @Column(length = 1000)
    private String nhanXet;
    private LocalDateTime ngayTao;

    public Long getId() { return id; }
    public DatSan getDatSan() { return datSan; }
    public void setDatSan(DatSan datSan) { this.datSan = datSan; }
    public SanBong getSan() { return san; }
    public void setSan(SanBong san) { this.san = san; }
    public NguoiDung getKhach() { return khach; }
    public void setKhach(NguoiDung khach) { this.khach = khach; }
    public int getSoSao() { return soSao; }
    public void setSoSao(int soSao) { this.soSao = soSao; }
    public String getNhanXet() { return nhanXet; }
    public void setNhanXet(String nhanXet) { this.nhanXet = nhanXet; }
    public LocalDateTime getNgayTao() { return ngayTao; }
    public void setNgayTao(LocalDateTime ngayTao) { this.ngayTao = ngayTao; }
}
