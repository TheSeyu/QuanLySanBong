package com.example.demo.Entity;

import jakarta.persistence.*;

@Entity
public class SanBong {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String ten;
    private int giaMoiGio;
    private boolean dangMo = true;

    public Long getId() { return id; }
    public String getTen() { return ten; }
    public void setTen(String ten) { this.ten = ten; }
    public int getGiaMoiGio() { return giaMoiGio; }
    public void setGiaMoiGio(int gia) { this.giaMoiGio = gia; }
    public boolean isDangMo() { return dangMo; }
    public void setDangMo(boolean dangMo) { this.dangMo = dangMo; }
}