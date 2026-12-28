package com.example.demo.Entity;

/** Vai trò người dùng, dùng cho phân quyền. */
public enum VaiTro {
    KHACH_THUE("Khách thuê"),
    CHU_SAN("Chủ sân"),
    QUAN_TRI("Quản trị viên");

    private final String nhan;

    VaiTro(String nhan) { this.nhan = nhan; }

    public String getNhan() { return nhan; }
}
