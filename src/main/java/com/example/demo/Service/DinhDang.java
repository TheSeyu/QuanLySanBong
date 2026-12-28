package com.example.demo.Service;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Định dạng giờ, ngày, tiền; dùng trong template qua ${@dd...}. */
@Component("dd")
public class DinhDang {
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter LUC = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final String[] THU = {"Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ nhật"};

    public static String gio(int phut) { return String.format("%02d:%02d", phut / 60, phut % 60); }

    public static String khung(int batDau, int ketThuc) { return gio(batDau) + " – " + gio(ketThuc); }

    public static String ngay(LocalDate d) { return d == null ? "" : d.format(NGAY); }

    public static String thu(LocalDate d) { return THU[d.getDayOfWeek().getValue() - 1]; }

    public static String luc(LocalDateTime t) { return t == null ? "" : t.format(LUC); }

    public static String tien(long so) { return String.format(Locale.US, "%,d", so).replace(',', '.') + "đ"; }

    /** Đổi "HH:mm" thành số phút trong ngày. */
    public static int phut(String gio) {
        try {
            LocalTime t = LocalTime.parse(gio);
            return t.getHour() * 60 + t.getMinute();
        } catch (DateTimeException | NullPointerException e) {
            throw new NghiepVuException("Giờ không hợp lệ");
        }
    }

    /** Như phut(), nhưng 00:00 được hiểu là 24:00 (dùng cho giờ kết thúc). */
    public static int phutKetThuc(String gio) {
        int p = phut(gio);
        return p == 0 ? 1440 : p;
    }
}
