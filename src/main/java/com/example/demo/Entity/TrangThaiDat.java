package com.example.demo.Entity;

/** Vòng đời của một lượt đặt sân. */
public enum TrangThaiDat {
    CHO_XAC_NHAN("Chờ xác nhận"),
    CHO_COC("Đã xác nhận – Chờ cọc"),
    DA_DAT_COC("Đã đặt cọc"),
    HOAN_THANH("Hoàn thành"),
    TU_CHOI("Từ chối"),
    DA_HUY("Đã hủy");

    private final String nhan;

    TrangThaiDat(String nhan) { this.nhan = nhan; }

    public String getNhan() { return nhan; }
}
