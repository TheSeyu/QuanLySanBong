package com.example.demo.Repository;

import com.example.demo.Entity.*;
import jakarta.persistence.LockModeType;
import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface DatSanRepository extends JpaRepository<DatSan, Long> {
    /** Các trạng thái đang giữ chỗ. */
    Set<TrangThaiDat> GIU_CHO = EnumSet.of(TrangThaiDat.CHO_XAC_NHAN, TrangThaiDat.CHO_COC, TrangThaiDat.DA_DAT_COC);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DatSan d where d.id = :id")
    Optional<DatSan> khoa(Long id);

    @Query("select d from DatSan d where d.san.id = :sanId and d.ngay = :ngay and d.trangThai in :trangThai")
    List<DatSan> trongNgay(Long sanId, LocalDate ngay, Collection<TrangThaiDat> trangThai);

    @Query("select count(d) from DatSan d where d.san.id = :sanId and d.ngay = :ngay and d.trangThai in :trangThai"
        + " and d.phutBatDau < :ketThuc and d.phutKetThuc > :batDau")
    long demTrung(Long sanId, LocalDate ngay, int batDau, int ketThuc, Collection<TrangThaiDat> trangThai);

    @Query("select count(d) from DatSan d where d.san.id = :sanId and d.ngay >= :tuNgay and d.trangThai in :trangThai"
        + " and (d.phutBatDau < :mo or d.phutKetThuc > :dong)")
    long demNgoaiGio(Long sanId, LocalDate tuNgay, int mo, int dong, Collection<TrangThaiDat> trangThai);

    @Query("select d from DatSan d join fetch d.san where d.khach.id = :khachId order by d.ngayTao desc, d.id desc")
    List<DatSan> cuaKhach(Long khachId);

    @Query("select d from DatSan d join fetch d.san s join fetch d.khach where s.chuSan.id = :chuSanId order by d.ngayTao desc, d.id desc")
    List<DatSan> cuaChuSan(Long chuSanId);

    @Query("select d from DatSan d join fetch d.san s join fetch s.chuSan join fetch d.khach where d.id = :id")
    Optional<DatSan> chiTiet(Long id);

    /** Lượt đặt chưa kết thúc hoặc còn nợ tiền hoàn cọc, dùng để chặn xóa sân (BR-08). */
    @Query("select count(d) from DatSan d where d.san.id = :sanId and (d.trangThai in :trangThai"
        + " or d.trangThaiHoan = com.example.demo.Entity.TrangThaiHoan.CHO_HOAN)")
    long demDangDoCuaSan(Long sanId, Collection<TrangThaiDat> trangThai);

    @Query("select count(d) from DatSan d where (d.khach.id = :nguoiId or d.san.chuSan.id = :nguoiId) and (d.trangThai in :trangThai"
        + " or d.trangThaiHoan = com.example.demo.Entity.TrangThaiHoan.CHO_HOAN)")
    long demDangDoCuaNguoi(Long nguoiId, Collection<TrangThaiDat> trangThai);

    @Query("select d.id from DatSan d where d.trangThai in :trangThai and (d.ngay <= :ngay or d.hanCoc < :luc)")
    List<Long> canXuLy(Collection<TrangThaiDat> trangThai, LocalDate ngay, LocalDateTime luc);

    /** Mọi lượt đặt có phát sinh (tạo, nhận cọc, hoàn cọc, thu đủ) trong khoảng thời gian; chuSanId null là toàn hệ thống. */
    @Query("select d from DatSan d join fetch d.san s where (:chuSanId is null or s.chuSan.id = :chuSanId) and ("
        + "(d.ngayTao >= :tu and d.ngayTao < :den) or (d.nhanCocLuc >= :tu and d.nhanCocLuc < :den)"
        + " or (d.hoanLuc >= :tu and d.hoanLuc < :den) or (d.thuDuLuc >= :tu and d.thuDuLuc < :den))")
    List<DatSan> phatSinh(Long chuSanId, LocalDateTime tu, LocalDateTime den);
}
