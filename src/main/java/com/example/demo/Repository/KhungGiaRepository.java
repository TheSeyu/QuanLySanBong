package com.example.demo.Repository;

import com.example.demo.Entity.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface KhungGiaRepository extends JpaRepository<KhungGia, Long> {
    List<KhungGia> findBySanIdOrderByPhutTu(Long sanId);
}
