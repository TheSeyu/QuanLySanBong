package com.example.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.demo.Entity.*;
import com.example.demo.Service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

class PhanQuyenTests extends KiemThuChung {

    RequestPostProcessor la(NguoiDung n) { return user(n.getEmail()).roles(n.getVaiTro().name()); }

    void dangNhap(NguoiDung n, String mk, String den) throws Exception {
        mvc.perform(post("/dang-nhap").with(csrf()).param("email", n.getEmail()).param("matKhau", mk)).andExpect(redirectedUrl(den));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/khach/lich-su", "/chu-san/san", "/quan-tri/tai-khoan", "/ho-so"})
    void chuaDangNhapThiVeTrangDangNhap(String url) throws Exception {
        mvc.perform(get(url)).andExpect(redirectedUrl("/dang-nhap"));
    }

    @ParameterizedTest
    @CsvSource({"KHACH_THUE,/chu-san/san", "KHACH_THUE,/quan-tri/tong-quan", "CHU_SAN,/quan-tri/tai-khoan", "CHU_SAN,/khach/lich-su", "QUAN_TRI,/chu-san/san"})
    void saiVaiTroThiBiChan(VaiTro vaiTro, String url) throws Exception {
        mvc.perform(get(url).with(la(nguoi(vaiTro)))).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @CsvSource({"KHACH_THUE,/khach/lich-su", "KHACH_THUE,/ho-so", "KHACH_THUE,/thong-bao", "CHU_SAN,/chu-san/san", "CHU_SAN,/chu-san/san/them",
        "CHU_SAN,/chu-san/dat-san", "CHU_SAN,/chu-san/thanh-toan", "CHU_SAN,/chu-san/bao-cao?ky=quy", "CHU_SAN,/ho-so", "QUAN_TRI,/quan-tri/tong-quan",
        "QUAN_TRI,/quan-tri/duyet-san", "QUAN_TRI,/quan-tri/tai-khoan", "QUAN_TRI,/quan-tri/giam-sat", "QUAN_TRI,/quan-tri/bao-cao.xlsx"})
    void dungVaiTroThiMoDuocTrang(VaiTro vaiTro, String url) throws Exception {
        mvc.perform(get(url).with(la(nguoi(vaiTro)))).andExpect(status().isOk());
    }

    @Test
    void saiMatKhau5LanThiKhoa15Phut() throws Exception {
        NguoiDung n = nguoi(VaiTro.KHACH_THUE);
        for (int i = 0; i < 5; i++) dangNhap(n, "sai-mat-khau", "/dang-nhap?loi=sai");
        dangNhap(n, "matkhau1", "/dang-nhap?loi=khoa-tam");
        dongHo.luc = dongHo.luc.plusMinutes(16);
        dangNhap(n, "matkhau1", "/trang-chinh");
    }

    @Test
    void taiKhoanBiKhoaThiMatPhienNgay() throws Exception {
        NguoiDung n = nguoi(VaiTro.KHACH_THUE);
        taiKhoan.khoaMo(n.getId(), nguoi(VaiTro.QUAN_TRI));
        mvc.perform(get("/khach/lich-su").with(la(n))).andExpect(redirectedUrl("/dang-nhap?loi=da-khoa"));
        dangNhap(n, "matkhau1", "/dang-nhap?loi=da-khoa");
    }

    @Test
    void chuSanKhacKhongSuaDuocSanVaThieuCsrfThiBiChan() throws Exception {
        SanBong s = san(nguoi(VaiTro.CHU_SAN));
        NguoiDung khac = nguoi(VaiTro.CHU_SAN);
        mvc.perform(get("/chu-san/san/" + s.getId() + "/sua").with(la(khac))).andExpect(status().isNotFound());
        mvc.perform(post("/chu-san/san/" + s.getId() + "/xoa").with(la(khac)).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post("/chu-san/san/" + s.getId() + "/xoa").with(la(khac))).andExpect(status().isForbidden());
    }

    @Test
    void noiDungNguoiDungNhapDuocMaHoa() throws Exception {
        SanBong s = san(nguoi(VaiTro.CHU_SAN));
        s.setMoTa("<script>alert(1)</script>");
        sanRepo.save(s);
        mvc.perform(get("/san/" + s.getId())).andExpect(status().isOk())
            .andExpect(content().string(containsString("&lt;script&gt;alert(1)")));
    }

    @Test
    void hoSoKhongDoiDuocVaiTroVaTuChoiTepGiaAnh() throws Exception {
        NguoiDung n = nguoi(VaiTro.KHACH_THUE);
        mvc.perform(multipart("/ho-so").file(new MockMultipartFile("anh", "", null, new byte[0])).with(la(n)).with(csrf())
            .param("hoTen", "Tên Mới").param("vaiTro", "QUAN_TRI").param("email", "khac@test.vn")).andExpect(redirectedUrl("/ho-so"));
        NguoiDung sau = nguoiRepo.findByEmail(n.getEmail()).orElseThrow();
        assertThat(sau.getHoTen()).isEqualTo("Tên Mới");
        assertThat(sau.getVaiTro()).isEqualTo(VaiTro.KHACH_THUE);
        mvc.perform(multipart("/ho-so").file(new MockMultipartFile("anh", "a.png", "image/png", "<html>".getBytes())).with(la(n)).with(csrf())
            .param("hoTen", "Tên Mới")).andExpect(flash().attribute("loi", containsString("Ảnh phải là")));
    }

    /** Mở mọi trang có hiển thị lịch đặt ở từng bước để bắt lỗi giao diện chỉ xuất hiện khi có dữ liệu. */
    @Test
    void cacTrangHienThiDungOTungBuoc() throws Exception {
        NguoiDung chu = nguoi(VaiTro.CHU_SAN), khach = nguoi(VaiTro.KHACH_THUE), admin = nguoi(VaiTro.QUAN_TRI);
        SanBong s = san(chu);
        DatSan d = datSan.dat(khach, s.getId(), HOM_NAY.plusDays(2), 1080, "Ghi chú", 10);
        moCacTrang(d, chu, khach, admin);
        datSan.xacNhan(d.getId(), chu);
        mvc.perform(get("/khach/dat-san/" + d.getId()).with(la(khach))).andExpect(content().string(containsString("Mã VietQR")));
        moCacTrang(d, chu, khach, admin);
        datSan.baoDaChuyenCoc(d.getId(), khach, PhuongThuc.CHUYEN_KHOAN, "Đã chuyển");
        moCacTrang(d, chu, khach, admin);
        datSan.nhanCoc(d.getId(), chu);
        moCacTrang(d, chu, khach, admin);
        mvc.perform(get("/bien-nhan/" + d.getId()).with(la(khach))).andExpect(status().isOk());
        mvc.perform(get("/bien-nhan/" + d.getId()).with(la(nguoi(VaiTro.KHACH_THUE)))).andExpect(status().isNotFound());
        dongHo.luc = d.getKetThuc();
        datSan.xuLyTuDong(d.getId());
        moCacTrang(d, chu, khach, admin);

        DatSan huy = datSan.dat(khach, s.getId(), HOM_NAY.plusDays(9), 1080, null, null);
        datSan.xacNhan(huy.getId(), chu);
        datSan.baoDaChuyenCoc(huy.getId(), khach, PhuongThuc.CHUYEN_KHOAN, null);
        datSan.huy(huy.getId(), khach);
        moCacTrang(huy, chu, khach, admin);
        datSan.nhanCoc(huy.getId(), chu);
        moCacTrang(huy, chu, khach, admin);
    }

    private void moCacTrang(DatSan d, NguoiDung chu, NguoiDung khach, NguoiDung admin) throws Exception {
        Long sanId = d.getSan().getId();
        for (String u : new String[] {"/khach/lich-su", "/khach/dat-san/" + d.getId(), "/thong-bao", "/san/" + sanId + "?ngay=" + d.getNgay()})
            mvc.perform(get(u).with(la(khach))).andExpect(status().isOk());
        for (String u : new String[] {"/chu-san/dat-san", "/chu-san/thanh-toan", "/chu-san/bao-cao", "/chu-san/san", "/chu-san/san/" + sanId + "/lich?ngay=" + d.getNgay()})
            mvc.perform(get(u).with(la(chu))).andExpect(status().isOk());
        for (String u : new String[] {"/quan-tri/giam-sat", "/quan-tri/giao-dich/" + d.getId(), "/quan-tri/tai-khoan/" + chu.getId(), "/quan-tri/tong-quan"})
            mvc.perform(get(u).with(la(admin))).andExpect(status().isOk());
    }
}
