package com.example.demo.Service;

import com.example.demo.Entity.*;
import com.example.demo.Repository.DatSanRepository;
import java.io.*;
import java.time.*;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Doanh thu tính theo ngày tiền thực sự vào hoặc ra: cọc đã nhận + phần còn lại đã thu - cọc đã hoàn.
 * Số lượt đặt và lượt hủy tính theo ngày tạo lịch đặt.
 */
@Service
@Transactional(readOnly = true)
public class BaoCaoService {
    public record Cot(String nhan, LocalDateTime tu, LocalDateTime den, long doanhThu, int soLuot, int soHuy) {}

    public record BaoCao(List<Cot> cot) {
        public long getDoanhThu() { return cot.stream().mapToLong(Cot::doanhThu).sum(); }
        public int getSoLuot() { return cot.stream().mapToInt(Cot::soLuot).sum(); }
        public int getSoHuy() { return cot.stream().mapToInt(Cot::soHuy).sum(); }
        public int getTyLeHuy() { return getSoLuot() == 0 ? 0 : Math.round(100f * getSoHuy() / getSoLuot()); }
        public long getLonNhat() { return cot.stream().mapToLong(Cot::doanhThu).max().orElse(0); }
        public boolean isTrong() { return getSoLuot() == 0 && cot.stream().allMatch(c -> c.doanhThu() == 0); }
    }

    private final DatSanRepository repo;
    private final Clock dongHo;

    public BaoCaoService(DatSanRepository repo, Clock dongHo) {
        this.repo = repo;
        this.dongHo = dongHo;
    }

    /** Báo cáo của chủ sân cho các kỳ gần nhất: ngay, tuan, thang, quy hoặc nam. */
    public BaoCao theoKy(Long chuSanId, String ky) {
        LocalDate nay = LocalDate.now(dongHo);
        List<Cot> cot = new ArrayList<>();
        switch (ky) {
            case "tuan" -> {
                LocalDate t2 = nay.with(DayOfWeek.MONDAY);
                for (int i = 11; i >= 0; i--) { LocalDate d = t2.minusWeeks(i); cot.add(khoang(ngan(d), d, d.plusWeeks(1))); }
            }
            case "thang" -> {
                LocalDate dau = nay.withDayOfMonth(1);
                for (int i = 11; i >= 0; i--) { LocalDate d = dau.minusMonths(i); cot.add(khoang(d.getMonthValue() + "/" + d.getYear(), d, d.plusMonths(1))); }
            }
            case "quy" -> {
                LocalDate dau = LocalDate.of(nay.getYear(), (nay.getMonthValue() - 1) / 3 * 3 + 1, 1);
                for (int i = 7; i >= 0; i--) { LocalDate d = dau.minusMonths(3L * i); cot.add(khoang("Q" + ((d.getMonthValue() + 2) / 3) + "/" + d.getYear(), d, d.plusMonths(3))); }
            }
            case "nam" -> {
                for (int i = 4; i >= 0; i--) { LocalDate d = LocalDate.of(nay.getYear() - i, 1, 1); cot.add(khoang("" + d.getYear(), d, d.plusYears(1))); }
            }
            default -> {
                for (int i = 13; i >= 0; i--) { LocalDate d = nay.minusDays(i); cot.add(khoang(ngan(d), d, d.plusDays(1))); }
            }
        }
        return tinh(chuSanId, cot);
    }

    /** Báo cáo toàn hệ thống: tối đa 31 ngày thì chia theo ngày, dài hơn thì chia theo tháng. */
    public BaoCao toanHeThong(LocalDate tu, LocalDate den) {
        List<Cot> cot = new ArrayList<>();
        if (tu.plusDays(31).isAfter(den)) {
            for (LocalDate d = tu; !d.isAfter(den); d = d.plusDays(1)) cot.add(khoang(ngan(d), d, d.plusDays(1)));
        } else {
            for (LocalDate d = tu; !d.isAfter(den); d = d.withDayOfMonth(1).plusMonths(1)) {
                LocalDate het = d.withDayOfMonth(1).plusMonths(1);
                cot.add(khoang(d.getMonthValue() + "/" + d.getYear(), d, het.isAfter(den) ? den.plusDays(1) : het));
            }
        }
        return tinh(null, cot);
    }

    private static String ngan(LocalDate d) { return String.format("%02d/%02d", d.getDayOfMonth(), d.getMonthValue()); }

    private static Cot khoang(String nhan, LocalDate tu, LocalDate den) {
        return new Cot(nhan, tu.atStartOfDay(), den.atStartOfDay(), 0, 0, 0);
    }

    private BaoCao tinh(Long chuSanId, List<Cot> cot) {
        List<DatSan> ds = repo.phatSinh(chuSanId, cot.getFirst().tu(), cot.getLast().den());
        return new BaoCao(cot.stream().map(c -> {
            long tien = 0;
            int luot = 0, huy = 0;
            for (DatSan d : ds) {
                if (trong(d.getNgayTao(), c)) {
                    luot++;
                    if (d.getTrangThai() == TrangThaiDat.DA_HUY) huy++;
                }
                if (trong(d.getNhanCocLuc(), c)) tien += d.getTienCoc();
                if (trong(d.getHoanLuc(), c)) tien -= d.getTienHoan();
                if (trong(d.getThuDuLuc(), c)) tien += d.getConLai();
            }
            return new Cot(c.nhan(), c.tu(), c.den(), tien, luot, huy);
        }).toList());
    }

    private static boolean trong(LocalDateTime t, Cot c) { return t != null && !t.isBefore(c.tu()) && t.isBefore(c.den()); }

    public byte[] excel(BaoCao b, LocalDate tu, LocalDate den, long tongNguoiDung, long nguoiDungMoi) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle dam = wb.createCellStyle(), tien = wb.createCellStyle();
            Font f = wb.createFont();
            f.setBold(true);
            dam.setFont(f);
            tien.setDataFormat(wb.createDataFormat().getFormat("#,##0"));

            Sheet s = wb.createSheet("Tổng quan");
            dong(s, 0, dam, tien, "BÁO CÁO TỔNG QUAN HỆ THỐNG QUẢN LÝ SÂN BÓNG");
            dong(s, 1, null, tien, "Từ ngày", DinhDang.ngay(tu), "Đến ngày", DinhDang.ngay(den));
            dong(s, 3, null, tien, "Tổng người dùng", tongNguoiDung);
            dong(s, 4, null, tien, "Người dùng mới trong kỳ", nguoiDungMoi);
            dong(s, 5, null, tien, "Số lượt đặt sân", (long) b.getSoLuot());
            dong(s, 6, null, tien, "Số lượt hủy", (long) b.getSoHuy());
            dong(s, 7, null, tien, "Doanh thu (VNĐ)", b.getDoanhThu());
            dong(s, 9, dam, tien, "Kỳ", "Doanh thu (VNĐ)", "Lượt đặt", "Lượt hủy");
            int i = 10;
            for (Cot c : b.cot()) dong(s, i++, null, tien, c.nhan(), c.doanhThu(), (long) c.soLuot(), (long) c.soHuy());
            s.setColumnWidth(0, 28 * 256);
            for (int k = 1; k < 4; k++) s.setColumnWidth(k, 18 * 256);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void dong(Sheet s, int so, CellStyle kieu, CellStyle kieuSo, Object... o) {
        Row r = s.createRow(so);
        for (int i = 0; i < o.length; i++) {
            Cell c = r.createCell(i);
            if (o[i] instanceof Long n) { c.setCellValue(n); c.setCellStyle(kieuSo); }
            else { c.setCellValue(String.valueOf(o[i])); if (kieu != null) c.setCellStyle(kieu); }
        }
    }
}
