package com.example.demo.Repository;

import com.example.demo.Entity.*;
import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface LichKhoaRepository extends JpaRepository<LichKhoa, Long> {
    List<LichKhoa> findBySanIdAndNgay(Long sanId, LocalDate ngay);

    List<LichKhoa> findBySanIdAndNgayGreaterThanEqualOrderByNgayAscPhutBatDauAsc(Long sanId, LocalDate ngay);
}
