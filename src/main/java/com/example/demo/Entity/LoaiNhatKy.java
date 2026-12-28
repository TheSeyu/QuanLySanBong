package com.example.demo.Entity;

/** Loại sự kiện trong nhật ký hệ thống. */
public enum LoaiNhatKy {
    DAT_SAN("Đặt sân"),
    HUY_SAN("Hủy sân"),
    THANH_TOAN("Thanh toán"),
    DUYET_SAN("Duyệt sân"),
    TAI_KHOAN("Tài khoản");

    private final String nhan;

    LoaiNhatKy(String nhan) { this.nhan = nhan; }

    public String getNhan() { return nhan; }
}
