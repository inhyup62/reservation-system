package com.reservation.controller;

import com.reservation.dto.ApiResponse;
import com.reservation.dto.ReservationDto;
import com.reservation.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@Tag(name = "예약 (사용자)", description = "사용자 예약 신청/조회/취소")
@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ReservationController {

    private final ReservationService reservationService;

    @Operation(summary = "예약 신청")
    @PostMapping
    public ResponseEntity<ApiResponse<ReservationDto.Response>> createReservation(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ReservationDto.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("예약이 신청되었습니다.",
                        reservationService.createReservation(userDetails.getUsername(), request)));
    }

    @Operation(summary = "내 예약 목록 조회")
    @GetMapping("/my")
    public ResponseEntity<ApiResponse<Page<ReservationDto.Response>>> getMyReservations(
            @AuthenticationPrincipal UserDetails userDetails,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
                reservationService.getMyReservations(userDetails.getUsername(), pageable)));
    }

    @Operation(summary = "예약 취소 (본인)")
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<ReservationDto.Response>> cancelReservation(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("예약이 취소되었습니다.",
                reservationService.cancelMyReservation(userDetails.getUsername(), id)));
    }
}
