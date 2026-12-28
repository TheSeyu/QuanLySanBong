package com.example.demo.Form;

import com.example.demo.Entity.SanBong;
import jakarta.validation.constraints.*;

public class SanBongForm {
    @NotBlank(message = "Vui lòng nhập tên sân")
    @Size(max = 255, message = "Tên sân tối đa 255 ký tự")
    private String ten;
    @NotBlank(message = "Vui lòng nhập địa chỉ")
    @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự")
    private String diaChi;
    @NotNull(message = "Vui lòng chọn loại sân")
    private Integer loaiSan = 5;
    @NotNull(message = "Vui lòng nhập giá thuê")
    @Min(value = 1000, message = "Giá thuê từ 1.000đ trở lên")
    @Max(value = 100_000_000, message = "Giá thuê quá lớn")
    private Integer giaMoiGio;
    @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự")
    private String moTa;

    @AssertTrue(message = "Loại sân là 5, 7 hoặc 11 người")
    public boolean isLoaiHopLe() { return loaiSan == null || loaiSan == 5 || loaiSan == 7 || loaiSan == 11; }

    public static SanBongForm tu(SanBong s) {
        SanBongForm f = new SanBongForm();
        f.ten = s.getTen();
        f.diaChi = s.getDiaChi();
        f.loaiSan = s.getLoaiSan();
        f.giaMoiGio = s.getGiaMoiGio();
        f.moTa = s.getMoTa();
        return f;
    }

    public String getTen() { return ten; }
    public void setTen(String v) { ten = v == null ? null : v.trim(); }
    public String getDiaChi() { return diaChi; }
    public void setDiaChi(String v) { diaChi = v == null ? null : v.trim(); }
    public Integer getLoaiSan() { return loaiSan; }
    public void setLoaiSan(Integer v) { loaiSan = v; }
    public Integer getGiaMoiGio() { return giaMoiGio; }
    public void setGiaMoiGio(Integer v) { giaMoiGio = v; }
    public String getMoTa() { return moTa; }
    public void setMoTa(String v) { moTa = v; }
}
