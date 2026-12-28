package com.example.demo.Service;

/** Lỗi nghiệp vụ: nội dung được hiển thị thẳng cho người dùng. */
public class NghiepVuException extends RuntimeException {
    public NghiepVuException(String thongBao) { super(thongBao); }
}
