package com.example.demo.Repository;

import com.example.demo.Entity.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface MaXacThucRepository extends JpaRepository<MaXacThuc, Long> {
    Optional<MaXacThuc> findByMaBamAndOtpFalse(String maBam);

    Optional<MaXacThuc> findTopByNguoiDungIdAndOtpOrderByIdDesc(Long nguoiDungId, boolean otp);
}
