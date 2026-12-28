package com.example.demo.Entity;

/** Tình trạng hoàn cọc sau khi hủy. */
public enum TrangThaiHoan {
    KHONG("Không hoàn cọc"),
    CHO_HOAN("Chờ hoàn cọc"),
    DA_HOAN("Đã hoàn cọc");

    private final String nhan;

    TrangThaiHoan(String nhan) { this.nhan = nhan; }

    public String getNhan() { return nhan; }
}
