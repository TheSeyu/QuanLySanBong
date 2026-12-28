package com.example.demo.Service;

import java.util.*;
import org.springframework.stereotype.Component;

/** Danh sách ngân hàng nhận chuyển khoản. */
@Component("vietQr")
public class VietQr {
    /** Mã BIN của ngân hàng theo NAPAS. */
    private static final Map<String, String> NGAN_HANG = new LinkedHashMap<>();
    static {
        NGAN_HANG.put("970436", "Vietcombank");
        NGAN_HANG.put("970415", "VietinBank");
        NGAN_HANG.put("970418", "BIDV");
        NGAN_HANG.put("970405", "Agribank");
        NGAN_HANG.put("970407", "Techcombank");
        NGAN_HANG.put("970422", "MB Bank");
        NGAN_HANG.put("970416", "ACB");
        NGAN_HANG.put("970432", "VPBank");
        NGAN_HANG.put("970423", "TPBank");
        NGAN_HANG.put("970403", "Sacombank");
        NGAN_HANG.put("970437", "HDBank");
        NGAN_HANG.put("970441", "VIB");
        NGAN_HANG.put("970443", "SHB");
    }

    public Map<String, String> getNganHang() { return NGAN_HANG; }
}
