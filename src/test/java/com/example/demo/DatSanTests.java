package com.example.demo;

import static org.assertj.core.api.Assertions.*;

import com.example.demo.Entity.*;
import com.example.demo.Service.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

class DatSanTests extends KiemThuChung {
    @Autowired BaoCaoService baoCao;
    NguoiDung chu, khach;
    SanBong san;

    @BeforeEach
    void tao() {
        chu = nguoi(VaiTro.CHU_SAN);
        khach = nguoi(VaiTro.KHACH_THUE);
        san = san(chu);
    }

    DatSan dat(int gio) { return datSan.dat(khach, san.getId(), HOM_NAY.plusDays(2), gio * 60, null, null); }

    DatSan daCoc(int gio) {
        DatSan d = dat(gio);
        datSan.xacNhan(d.getId(), chu);
        datSan.baoDaChuyenCoc(d.getId(), khach, PhuongThuc.CHUYEN_KHOAN, null);
        datSan.nhanCoc(d.getId(), chu);
        return tai(d);
    }

    @Test
    void luongDayDuTuDatDenDanhGia() {
        DatSan d = dat(18);
        assertThat(d.getTrangThai()).isEqualTo(TrangThaiDat.CHO_XAC_NHAN);
        assertThat(d.getTienCoc()).isEqualTo(60_000);
        datSan.xacNhan(d.getId(), chu);
        assertThat(tai(d).getTrangThai()).isEqualTo(TrangThaiDat.CHO_COC);
        datSan.baoDaChuyenCoc(d.getId(), khach, PhuongThuc.CHUYEN_KHOAN, null);
        datSan.nhanCoc(d.getId(), chu);
        assertThat(tai(d).getTrangThai()).isEqualTo(TrangThaiDat.DA_DAT_COC);
        assertThatThrownBy(() -> datSan.danhGia(d.getId(), khach, 5, null)).hasMessageContaining("hoàn thành");

        dongHo.luc = d.getKetThuc();
        datSan.xuLyTuDong(d.getId());
        assertThat(tai(d).getTrangThai()).isEqualTo(TrangThaiDat.HOAN_THANH);
        assertThatThrownBy(() -> datSan.danhGia(d.getId(), khach, null, null)).hasMessageContaining("số sao");
        datSan.danhGia(d.getId(), khach, 4, "Sân đẹp");
        assertThatThrownBy(() -> datSan.danhGia(d.getId(), khach, 5, null)).hasMessageContaining("đã đánh giá");
        assertThat(sanRepo.findById(san.getId()).orElseThrow().getDiemTrungBinh()).isEqualTo(4.0);

        datSan.thuDu(d.getId(), chu);
        assertThat(baoCao.theoKy(chu.getId(), "ngay").getDoanhThu()).isEqualTo(200_000);
    }

    @Test
    void khungGioDaDatThiKhongDatDuocVaCoGoiY() {
        dat(18);
        assertThatThrownBy(() -> dat(18)).isInstanceOf(NghiepVuException.class)
            .hasMessageContaining("Khung giờ đã được đặt, vui lòng chọn giờ khác").hasMessageContaining("17:00 – 18:00");
    }

    @Test
    void nhieuNguoiDatCungLucChiMotNguoiDuoc() throws Exception {
        List<NguoiDung> ds = new ArrayList<>();
        for (int i = 0; i < 8; i++) ds.add(nguoi(VaiTro.KHACH_THUE));
        CountDownLatch xuatPhat = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            List<Future<Boolean>> kq = ds.stream().map(k -> pool.submit(() -> {
                xuatPhat.await();
                try {
                    datSan.dat(k, san.getId(), HOM_NAY.plusDays(1), 19 * 60, null, null);
                    return true;
                } catch (NghiepVuException e) {
                    return false;
                }
            })).toList();
            xuatPhat.countDown();
            int thanhCong = 0;
            for (Future<Boolean> f : kq) if (f.get(20, TimeUnit.SECONDS)) thanhCong++;
            assertThat(thanhCong).isEqualTo(1);
        }
    }

    @Test
    void quaHanCocThiTuHuyVaMoLaiKhungGio() {
        DatSan d = dat(18);
        datSan.xacNhan(d.getId(), chu);
        dongHo.luc = dongHo.luc.plusMinutes(29);
        datSan.xuLyTuDong(d.getId());
        assertThat(tai(d).getTrangThai()).isEqualTo(TrangThaiDat.CHO_COC);
        dongHo.luc = dongHo.luc.plusMinutes(1);
        assertThat(datSan.canXuLyTuDong()).isNotNull();
        datSan.xuLyTuDong(d.getId());
        assertThat(tai(d).getTrangThai()).isEqualTo(TrangThaiDat.DA_HUY);
        assertThatCode(() -> dat(18)).doesNotThrowAnyException();
    }

    @Test
    void daBaoChuyenCocThiKhongBiTuHuy() {
        DatSan d = dat(18);
        datSan.xacNhan(d.getId(), chu);
        datSan.baoDaChuyenCoc(d.getId(), khach, PhuongThuc.CHUYEN_KHOAN, null);
        dongHo.luc = dongHo.luc.plusHours(2);
        datSan.xuLyTuDong(d.getId());
        assertThat(tai(d).getTrangThai()).isEqualTo(TrangThaiDat.CHO_COC);
        datSan.chuaNhanCoc(d.getId(), chu);
        assertThat(tai(d).getHanCoc()).isEqualTo(dongHo.luc.plusMinutes(30));
    }

    @ParameterizedTest
    @CsvSource({"1440,60000", "1439,30000", "720,30000", "719,0", "1,0"})
    void hoanCocTheoThoiDiemHuy(int phutTruoc, int tienHoan) {
        DatSan d = daCoc(18);
        dongHo.luc = d.getBatDau().minusMinutes(phutTruoc);
        datSan.huy(d.getId(), khach);
        assertThat(tai(d).getTrangThai()).isEqualTo(TrangThaiDat.DA_HUY);
        assertThat(tai(d).getTienHoan()).isEqualTo(tienHoan);
    }

    @Test
    void tuGioBatDauThiKhongHuyDuoc() {
        DatSan d = daCoc(18);
        dongHo.luc = d.getBatDau();
        assertThatThrownBy(() -> datSan.huy(d.getId(), khach)).hasMessage("Không thể hủy vì quá thời hạn cho phép");
    }

    @Test
    void hoanCocDuocTruKhoiDoanhThu() {
        DatSan d = daCoc(18);
        datSan.huy(d.getId(), khach);
        datSan.daHoanCoc(d.getId(), chu);
        var b = baoCao.theoKy(chu.getId(), "thang");
        assertThat(b.getDoanhThu()).isZero();
        assertThat(b.getTyLeHuy()).isEqualTo(100);
    }

    @Test
    void khongDatDuocKhungDaQuaNgayCuVaNgayNghi() {
        assertThatThrownBy(() -> datSan.dat(khach, san.getId(), HOM_NAY, 7 * 60, null, null)).hasMessageContaining("đã qua");
        assertThatThrownBy(() -> datSan.dat(khach, san.getId(), HOM_NAY.minusDays(1), 18 * 60, null, null)).hasMessageContaining("hôm nay");
        sanService.khoaKhung(san.getId(), chu, HOM_NAY.plusDays(2), 0, 1440);
        assertThatThrownBy(() -> dat(18)).hasMessageContaining("bị khóa");
    }

    @Test
    void nguoiKhacKhongThaoTacDuocLichCuaMinh() {
        DatSan d = dat(18);
        assertThatThrownBy(() -> datSan.huy(d.getId(), nguoi(VaiTro.KHACH_THUE))).isInstanceOf(KhongTimThayException.class);
        assertThatThrownBy(() -> datSan.xacNhan(d.getId(), nguoi(VaiTro.CHU_SAN))).isInstanceOf(KhongTimThayException.class);
    }
}
