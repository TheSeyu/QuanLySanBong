package com.example.demo.Repository;

import com.example.demo.Entity.*;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

public interface NhatKyRepository extends JpaRepository<NhatKy, Long> {
    @Query("select n from NhatKy n where (:loai is null or n.loai = :loai) and (:chiLoi = false or n.loi = true) order by n.id desc")
    List<NhatKy> loc(LoaiNhatKy loai, boolean chiLoi, Pageable trang);

    List<NhatKy> findTop30ByNguoiThucHienOrderByIdDesc(String nguoiThucHien);
}
