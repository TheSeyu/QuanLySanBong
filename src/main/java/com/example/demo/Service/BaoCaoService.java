package com.example.demo.Service;

import com.example.demo.Entity.*;
import com.example.demo.Repository.DatSanRepository;
import java.time.*;
import java.util.*;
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
}
