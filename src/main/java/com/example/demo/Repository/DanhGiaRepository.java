package com.example.demo.Repository;

import com.example.demo.Entity.*;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

public interface DanhGiaRepository extends JpaRepository<DanhGia, Long> {
    @Query("select g from DanhGia g join fetch g.khach where g.san.id = :sanId order by g.ngayTao desc")
    List<DanhGia> cuaSan(Long sanId, Pageable trang);

    @Query("select coalesce(avg(g.soSao * 1.0), 0) from DanhGia g where g.san.id = :sanId")
    double diemTrungBinh(Long sanId);

    int countBySanId(Long sanId);
}
