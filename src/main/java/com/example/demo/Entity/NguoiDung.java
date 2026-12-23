package com.example.demo.Entity;

import jakarta.persistence.*;

@Entity
public class NguoiDung {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String tenDangNhap;
    private String matKhau;
    private String vaiTro; // CHU_SAN hoặc KHACH

    public NguoiDung() {}
    public NguoiDung(String ten, String matKhau, String vaiTro) {
        this.tenDangNhap = ten;
        this.matKhau = matKhau;
        this.vaiTro = vaiTro;
    }

    public String getTenDangNhap() { return tenDangNhap; }
    public String getMatKhau() { return matKhau; }
    public String getVaiTro() { return vaiTro; }
}