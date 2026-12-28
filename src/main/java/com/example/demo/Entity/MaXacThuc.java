package com.example.demo.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Mã dùng một lần: liên kết kích hoạt tài khoản hoặc OTP đặt lại mật khẩu. Chỉ lưu bản băm. */
@Entity
@Table(name = "ma_xac_thuc")
public class MaXacThuc {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private NguoiDung nguoiDung;
    private boolean otp;
    @Column(nullable = false, length = 64)
    private String maBam;
    private LocalDateTime ngayTao;
    private LocalDateTime hetHan;
    private int soLanThu;
    private boolean daDung;

    public Long getId() { return id; }
    public NguoiDung getNguoiDung() { return nguoiDung; }
    public void setNguoiDung(NguoiDung nguoiDung) { this.nguoiDung = nguoiDung; }
    public boolean isOtp() { return otp; }
    public void setOtp(boolean otp) { this.otp = otp; }
    public String getMaBam() { return maBam; }
    public void setMaBam(String maBam) { this.maBam = maBam; }
    public LocalDateTime getNgayTao() { return ngayTao; }
    public void setNgayTao(LocalDateTime ngayTao) { this.ngayTao = ngayTao; }
    public LocalDateTime getHetHan() { return hetHan; }
    public void setHetHan(LocalDateTime hetHan) { this.hetHan = hetHan; }
    public int getSoLanThu() { return soLanThu; }
    public void setSoLanThu(int soLanThu) { this.soLanThu = soLanThu; }
    public boolean isDaDung() { return daDung; }
    public void setDaDung(boolean daDung) { this.daDung = daDung; }
}
