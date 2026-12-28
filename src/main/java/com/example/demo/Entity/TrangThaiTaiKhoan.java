package com.example.demo.Entity;

/** Trạng thái tài khoản. */
public enum TrangThaiTaiKhoan {
    CHO_XAC_THUC("Chờ xác thực email"),
    HOAT_DONG("Đang hoạt động"),
    DA_KHOA("Đã khóa"),
    DA_XOA("Đã xóa");

    private final String nhan;

    TrangThaiTaiKhoan(String nhan) { this.nhan = nhan; }

    public String getNhan() { return nhan; }
}
