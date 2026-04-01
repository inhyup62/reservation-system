package com.reservation.service;

import com.reservation.dto.ReservationDto;
import com.reservation.entity.Reservation;
import com.reservation.entity.Reservation.ReservationStatus;
import com.reservation.entity.TimeSlot;
import com.reservation.entity.User;
import com.reservation.repository.ReservationRepository;
import com.reservation.repository.TimeSlotRepository;
import com.reservation.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final UserRepository userRepository;

    // ========== 사용자 예약 기능 ==========

    @Transactional
    public ReservationDto.Response createReservation(String email, ReservationDto.CreateRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));

        TimeSlot timeSlot = timeSlotRepository.findById(request.getTimeSlotId())
                .orElseThrow(() -> new IllegalArgumentException("선택한 시간 슬롯이 존재하지 않습니다."));

        // 1. 시간 슬롯 가용성 체크 (애플리케이션 레벨)
        if (!timeSlot.isAvailable() || timeSlot.isFull()) {
            throw new IllegalStateException("이미 예약이 마감된 시간대입니다.");
        }

        // 2. 선택한 날짜가 과거인지 체크
        if (timeSlot.getSlotDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("이미 지난 날짜에는 예약할 수 없습니다.");
        }

        // 3. 동일 사용자 중복 예약 체크 (DB 레벨)
        boolean isDuplicate = reservationRepository.existsActiveReservationByUserAndTimeSlot(
                user.getId(), timeSlot.getId());
        if (isDuplicate) {
            throw new IllegalStateException("이미 해당 시간대에 예약이 존재합니다.");
        }

        // 예약 생성
        Reservation reservation = Reservation.builder()
                .user(user)
                .timeSlot(timeSlot)
                .serviceName(request.getServiceName())
                .customerName(request.getCustomerName())
                .customerPhone(request.getCustomerPhone())
                .notes(request.getNotes())
                .status(ReservationStatus.PENDING)
                .build();

        // 시간 슬롯 카운트 증가 (낙관적 동시성 제어)
        timeSlot.incrementCount();
        timeSlotRepository.save(timeSlot);
        Reservation saved = reservationRepository.save(reservation);

        log.info("예약 생성: userId={}, timeSlotId={}, date={}",
                user.getId(), timeSlot.getId(), timeSlot.getSlotDate());

        return new ReservationDto.Response(saved);
    }

    @Transactional(readOnly = true)
    public Page<ReservationDto.Response> getMyReservations(String email, Pageable pageable) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));

        return reservationRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable)
                .map(ReservationDto.Response::new);
    }

    @Transactional
    public ReservationDto.Response cancelMyReservation(String email, Long reservationId) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));

        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new IllegalArgumentException("예약을 찾을 수 없습니다."));

        if (!reservation.getUser().getId().equals(user.getId())) {
            throw new SecurityException("본인의 예약만 취소할 수 있습니다.");
        }

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("이미 취소된 예약입니다.");
        }

        if (reservation.getStatus() == ReservationStatus.COMPLETED) {
            throw new IllegalStateException("완료된 예약은 취소할 수 없습니다.");
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.getTimeSlot().decrementCount();
        timeSlotRepository.save(reservation.getTimeSlot());

        log.info("예약 취소(사용자): reservationId={}, userId={}", reservationId, user.getId());
        return new ReservationDto.Response(reservationRepository.save(reservation));
    }

    // ========== 관리자 예약 기능 ==========

    @Transactional(readOnly = true)
    public List<ReservationDto.Response> getAllReservations() {
        return reservationRepository.findAllWithDetails()
                .stream()
                .map(ReservationDto.Response::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ReservationDto.Response> getReservationsByDateRange(LocalDate startDate, LocalDate endDate) {
        return reservationRepository.findByDateRange(startDate, endDate)
                .stream()
                .map(ReservationDto.Response::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<ReservationDto.Response> getReservationsByStatus(ReservationStatus status, Pageable pageable) {
        return reservationRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                .map(ReservationDto.Response::new);
    }

    @Transactional
    public ReservationDto.Response updateReservationStatus(Long reservationId,
                                                           ReservationDto.StatusUpdateRequest request) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new IllegalArgumentException("예약을 찾을 수 없습니다."));

        ReservationStatus previousStatus = reservation.getStatus();
        ReservationStatus newStatus = request.getStatus();

        // 취소로 변경 시 슬롯 카운트 복구
        if (newStatus == ReservationStatus.CANCELLED
                && previousStatus != ReservationStatus.CANCELLED) {
            reservation.getTimeSlot().decrementCount();
            timeSlotRepository.save(reservation.getTimeSlot());
        }

        // 취소 -> 다른 상태 복구 시 슬롯 카운트 증가
        if (previousStatus == ReservationStatus.CANCELLED
                && newStatus != ReservationStatus.CANCELLED) {
            if (reservation.getTimeSlot().isFull()) {
                throw new IllegalStateException("시간 슬롯이 이미 가득 찼습니다.");
            }
            reservation.getTimeSlot().incrementCount();
            timeSlotRepository.save(reservation.getTimeSlot());
        }

        reservation.setStatus(newStatus);
        if (request.getAdminMemo() != null) {
            reservation.setAdminMemo(request.getAdminMemo());
        }

        log.info("예약 상태 변경(관리자): reservationId={}, {} -> {}",
                reservationId, previousStatus, newStatus);
        return new ReservationDto.Response(reservationRepository.save(reservation));
    }
}
