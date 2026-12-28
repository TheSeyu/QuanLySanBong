package com.example.demo.Repository;

import com.example.demo.Entity.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface ThongBaoRepository extends JpaRepository<ThongBao, Long> {
    List<ThongBao> findTop50ByNguoiNhanIdOrderByIdDesc(Long nguoiNhanId);

    long countByNguoiNhanIdAndDaDocFalse(Long nguoiNhanId);

    @Modifying
    @Query("update ThongBao t set t.daDoc = true where t.nguoiNhan.id = :nguoiNhanId and t.daDoc = false")
    void docHet(Long nguoiNhanId);
}
