package com.reservation.controller;

import com.reservation.dto.ApiResponse;
import com.reservation.dto.TimeSlotDto;
import com.reservation.service.TimeSlotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "시간 슬롯 (공개)", description = "예약 가능한 시간 슬롯 조회 (인증 불필요)")
@RestController
@RequestMapping("/api/timeslots")
@RequiredArgsConstructor
public class TimeSlotController {

    private final TimeSlotService timeSlotService;

    @Operation(summary = "날짜 범위 슬롯 조회")
    @GetMapping
    public ResponseEntity<ApiResponse<List<TimeSlotDto.Response>>> getSlots(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(
                ApiResponse.success(timeSlotService.getSlotsByDateRange(startDate, endDate)));
    }

    @Operation(summary = "예약 가능한 슬롯 조회 (날짜 범위)")
    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<TimeSlotDto.Response>>> getAvailableSlots(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        List<TimeSlotDto.Response> slots;
        if (startDate != null && endDate != null) {
            slots = timeSlotService.getAvailableSlots(startDate, endDate);
        } else {
            slots = timeSlotService.getAvailableSlotsFromToday();
        }
        return ResponseEntity.ok(ApiResponse.success(slots));
    }
}
