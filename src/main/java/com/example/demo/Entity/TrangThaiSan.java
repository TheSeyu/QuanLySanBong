package com.example.demo.Entity;

/** Trạng thái xét duyệt sân. */
public enum TrangThaiSan {
    CHO_DUYET("Chờ duyệt"),
    HOAT_DONG("Đang hoạt động"),
    BI_TU_CHOI("Bị từ chối"),
    DA_XOA("Đã xóa");

    private final String nhan;

    TrangThaiSan(String nhan) { this.nhan = nhan; }

    public String getNhan() { return nhan; }
}
