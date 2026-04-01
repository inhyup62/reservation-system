package com.reservation.repository;

import com.reservation.entity.Reservation;
import com.reservation.entity.Reservation.ReservationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // 사용자 예약 목록 (최신순)
    Page<Reservation> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    // 관리자용 전체 예약 목록 (날짜 기준 정렬)
    @Query("SELECT r FROM Reservation r JOIN FETCH r.user JOIN FETCH r.timeSlot " +
           "ORDER BY r.timeSlot.slotDate DESC, r.timeSlot.startTime ASC")
    List<Reservation> findAllWithDetails();

    // 관리자용 상태 필터 조회
    Page<Reservation> findByStatusOrderByCreatedAtDesc(ReservationStatus status, Pageable pageable);

    // 날짜 범위 조회 (달력용)
    @Query("SELECT r FROM Reservation r JOIN FETCH r.user JOIN FETCH r.timeSlot t " +
           "WHERE t.slotDate BETWEEN :startDate AND :endDate AND r.status != 'CANCELLED' " +
           "ORDER BY t.slotDate, t.startTime")
    List<Reservation> findByDateRange(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    // 중복 예약 체킹: 같은 유저가 같은 시간대에 취소되지 않은 예약이 있는지
    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END FROM Reservation r " +
           "WHERE r.user.id = :userId AND r.timeSlot.id = :timeSlotId AND r.status != 'CANCELLED'")
    boolean existsActiveReservationByUserAndTimeSlot(
            @Param("userId") Long userId,
            @Param("timeSlotId") Long timeSlotId);

    // 특정 시간 슬롯의 예약 수 (취소 제외)
    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.timeSlot.id = :timeSlotId AND r.status != 'CANCELLED'")
    long countActiveReservationsByTimeSlot(@Param("timeSlotId") Long timeSlotId);

    // 특정 날짜의 모든 활성 예약
    @Query("SELECT r FROM Reservation r JOIN FETCH r.user JOIN FETCH r.timeSlot t " +
           "WHERE t.slotDate = :date AND r.status != 'CANCELLED' " +
           "ORDER BY t.startTime")
    List<Reservation> findActiveReservationsByDate(@Param("date") LocalDate date);
}
