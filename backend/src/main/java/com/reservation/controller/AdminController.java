package com.reservation.controller;

import com.reservation.dto.ApiResponse;
import com.reservation.dto.ReservationDto;
import com.reservation.dto.TimeSlotDto;
import com.reservation.entity.Reservation.ReservationStatus;
import com.reservation.service.ReservationService;
import com.reservation.service.TimeSlotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "관리자", description = "관리자 전용 예약/슬롯 관리 API")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final ReservationService reservationService;
    private final TimeSlotService timeSlotService;

    // ===== 시간 슬롯 관리 =====

    @Operation(summary = "[관리자] 시간 슬롯 생성")
    @PostMapping("/timeslots")
    public ResponseEntity<ApiResponse<TimeSlotDto.Response>> createSlot(
            @Valid @RequestBody TimeSlotDto.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("시간 슬롯이 생성되었습니다.", timeSlotService.createSlot(request)));
    }

    @Operation(summary = "[관리자] 시간 슬롯 수정")
    @PutMapping("/timeslots/{id}")
    public ResponseEntity<ApiResponse<TimeSlotDto.Response>> updateSlot(
            @PathVariable Long id,
            @Valid @RequestBody TimeSlotDto.UpdateRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success("시간 슬롯이 수정되었습니다.", timeSlotService.updateSlot(id, request)));
    }

    @Operation(summary = "[관리자] 시간 슬롯 삭제")
    @DeleteMapping("/timeslots/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSlot(@PathVariable Long id) {
        timeSlotService.deleteSlot(id);
        return ResponseEntity.ok(ApiResponse.success("시간 슬롯이 삭제되었습니다.", null));
    }

    // ===== 예약 관리 =====

    @Operation(summary = "[관리자] 전체 예약 목록")
    @GetMapping("/reservations")
    public ResponseEntity<ApiResponse<List<ReservationDto.Response>>> getAllReservations() {
        return ResponseEntity.ok(ApiResponse.success(reservationService.getAllReservations()));
    }

    @Operation(summary = "[관리자] 날짜 범위 예약 조회 (달력용)")
    @GetMapping("/reservations/calendar")
    public ResponseEntity<ApiResponse<List<ReservationDto.Response>>> getReservationsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(
                ApiResponse.success(reservationService.getReservationsByDateRange(startDate, endDate)));
    }

    @Operation(summary = "[관리자] 상태별 예약 조회")
    @GetMapping("/reservations/status/{status}")
    public ResponseEntity<ApiResponse<Page<ReservationDto.Response>>> getReservationsByStatus(
            @PathVariable ReservationStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(
                ApiResponse.success(reservationService.getReservationsByStatus(status, pageable)));
    }

    @Operation(summary = "[관리자] 예약 상태 변경 (확정/취소/완료)")
    @PatchMapping("/reservations/{id}/status")
    public ResponseEntity<ApiResponse<ReservationDto.Response>> updateReservationStatus(
            @PathVariable Long id,
            @Valid @RequestBody ReservationDto.StatusUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success("예약 상태가 변경되었습니다.",
                reservationService.updateReservationStatus(id, request)));
    }
}
