package com.example.demo.Repository;

import com.example.demo.Entity.*;
import jakarta.persistence.LockModeType;
import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface NguoiDungRepository extends JpaRepository<NguoiDung, Long> {
    Optional<NguoiDung> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByVaiTro(VaiTro vaiTro);

    List<NguoiDung> findByTrangThaiNotOrderByNgayTaoDesc(TrangThaiTaiKhoan trangThai);

    @Query("select count(n) from NguoiDung n where n.trangThai <> com.example.demo.Entity.TrangThaiTaiKhoan.DA_XOA")
    long demTatCa();

    @Query("select count(n) from NguoiDung n where n.ngayTao >= :tu and n.ngayTao < :den"
        + " and n.trangThai <> com.example.demo.Entity.TrangThaiTaiKhoan.DA_XOA")
    long demMoi(LocalDateTime tu, LocalDateTime den);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from NguoiDung n where n.email = :email")
    Optional<NguoiDung> khoaTheoEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from NguoiDung n where n.id = :id")
    Optional<NguoiDung> khoa(Long id);
}
