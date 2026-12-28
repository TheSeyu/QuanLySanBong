package com.example.demo.Entity;

/** Phương thức chuyển tiền cọc. */
public enum PhuongThuc {
    CHUYEN_KHOAN("Chuyển khoản ngân hàng"),
    MOMO("Ví MoMo"),
    ZALOPAY("Ví ZaloPay");

    private final String nhan;

    PhuongThuc(String nhan) { this.nhan = nhan; }

    public String getNhan() { return nhan; }
}
