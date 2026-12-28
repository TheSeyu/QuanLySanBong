package com.example.demo.Repository;

import com.example.demo.Entity.*;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface SanBongRepository extends JpaRepository<SanBong, Long> {
    @Query("select s from SanBong s join fetch s.chuSan where s.trangThai = :trangThai order by s.ngayTao")
    List<SanBong> theoTrangThai(TrangThaiSan trangThai);

    @Query("select s from SanBong s where s.chuSan.id = :chuSanId and s.trangThai <> com.example.demo.Entity.TrangThaiSan.DA_XOA order by s.ten")
    List<SanBong> cuaChuSan(Long chuSanId);

    long countByTrangThai(TrangThaiSan trangThai);

    /** Khóa dòng sân: mọi thao tác giữ chỗ trên cùng một sân phải xếp hàng tại đây. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SanBong s where s.id = :id")
    Optional<SanBong> khoa(Long id);
}
