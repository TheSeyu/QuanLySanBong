package com.example.demo.Service;

import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.stereotype.Component;

/** Tạo mã VietQR ngay trên máy chủ, không gửi số tài khoản cho bên thứ ba. */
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

    public String tenNganHang(String ma) { return NGAN_HANG.getOrDefault(ma, ""); }

    /** Chuỗi EMVCo cho mã QR động có sẵn số tiền và nội dung. */
    static String noiDung(String maNganHang, String soTaiKhoan, int soTien, String loiNhan) {
        String nguoiNhan = o("00", maNganHang) + o("01", soTaiKhoan);
        String napas = o("00", "A000000727") + o("01", nguoiNhan) + o("02", "QRIBFTTA");
        String s = o("00", "01") + o("01", "12") + o("38", napas) + o("53", "704")
            + o("54", String.valueOf(soTien)) + o("58", "VN") + o("62", o("08", loiNhan)) + "6304";
        return s + String.format("%04X", crc(s));
    }

    private static String o(String ma, String giaTri) { return ma + String.format("%02d", giaTri.length()) + giaTri; }

    private static int crc(String s) {
        int crc = 0xFFFF;
        for (byte b : s.getBytes(StandardCharsets.US_ASCII)) {
            crc ^= (b & 0xFF) << 8;
            for (int i = 0; i < 8; i++) crc = (crc & 0x8000) != 0 ? (crc << 1) ^ 0x1021 : crc << 1;
        }
        return crc & 0xFFFF;
    }

    /** Mã QR dạng SVG để chèn thẳng vào trang. */
    public String svg(String maNganHang, String soTaiKhoan, int soTien, String loiNhan) {
        try {
            BitMatrix m = new QRCodeWriter().encode(noiDung(maNganHang, soTaiKhoan, soTien, loiNhan),
                BarcodeFormat.QR_CODE, 0, 0, Map.of(EncodeHintType.MARGIN, 2));
            StringBuilder d = new StringBuilder();
            for (int y = 0; y < m.getHeight(); y++)
                for (int x = 0; x < m.getWidth(); x++)
                    if (m.get(x, y)) d.append('M').append(x).append(' ').append(y).append("h1v1h-1z");
            return "<svg viewBox=\"0 0 " + m.getWidth() + " " + m.getHeight() + "\" role=\"img\" aria-label=\"Mã VietQR\""
                + " shape-rendering=\"crispEdges\"><rect width=\"100%\" height=\"100%\" fill=\"#fff\"/><path fill=\"#000\" d=\"" + d + "\"/></svg>";
        } catch (WriterException e) {
            throw new IllegalStateException(e);
        }
    }
}
