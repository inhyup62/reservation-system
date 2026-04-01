package com.reservation.dto;

import com.reservation.entity.TimeSlot;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

public class TimeSlotDto {

    @Data
    public static class CreateRequest {
        @NotNull(message = "날짜를 선택해주세요")
        @FutureOrPresent(message = "오늘 이후의 날짜를 선택해주세요")
        private LocalDate slotDate;

        @NotNull(message = "시작 시간을 입력해주세요")
        private LocalTime startTime;

        @NotNull(message = "종료 시간을 입력해주세요")
        private LocalTime endTime;

        @Min(value = 1, message = "최대 수용 인원은 1명 이상이어야 합니다")
        private int maxCapacity = 1;

        private String note;
    }

    @Data
    public static class UpdateRequest {
        private LocalTime startTime;
        private LocalTime endTime;

        @Min(value = 1, message = "최대 수용 인원은 1명 이상이어야 합니다")
        private Integer maxCapacity;

        private Boolean available;
        private String note;
    }

    @Data
    public static class Response {
        private Long id;
        private LocalDate slotDate;
        private LocalTime startTime;
        private LocalTime endTime;
        private int maxCapacity;
        private int currentCount;
        private boolean available;
        private String note;

        public Response(TimeSlot timeSlot) {
            this.id = timeSlot.getId();
            this.slotDate = timeSlot.getSlotDate();
            this.startTime = timeSlot.getStartTime();
            this.endTime = timeSlot.getEndTime();
            this.maxCapacity = timeSlot.getMaxCapacity();
            this.currentCount = timeSlot.getCurrentCount();
            this.available = timeSlot.isAvailable() && !timeSlot.isFull();
            this.note = timeSlot.getNote();
        }
    }
}
