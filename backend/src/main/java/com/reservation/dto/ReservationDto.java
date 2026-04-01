package com.reservation.dto;

import com.reservation.entity.Reservation;
import com.reservation.entity.Reservation.ReservationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class ReservationDto {

    @Data
    public static class CreateRequest {
        @NotNull(message = "시간 슬롯을 선택해주세요")
        private Long timeSlotId;

        @NotBlank(message = "서비스 종류를 입력해주세요")
        @Size(max = 100, message = "서비스명은 100자 이하여야 합니다")
        private String serviceName;

        @NotBlank(message = "예약자 이름을 입력해주세요")
        @Size(min = 2, max = 50, message = "이름은 2자 이상 50자 이하여야 합니다")
        private String customerName;

        @NotBlank(message = "연락처를 입력해주세요")
        @Pattern(regexp = "^\\d{10,11}$", message = "올바른 전화번호 형식이 아닙니다")
        private String customerPhone;

        @Size(max = 500, message = "요청사항은 500자 이하여야 합니다")
        private String notes;
    }

    @Data
    public static class StatusUpdateRequest {
        @NotNull(message = "상태를 선택해주세요")
        private ReservationStatus status;

        @Size(max = 500, message = "관리자 메모는 500자 이하여야 합니다")
        private String adminMemo;
    }

    @Data
    public static class Response {
        private Long id;
        private Long userId;
        private String userEmail;
        private String userName;
        private Long timeSlotId;
        private LocalDate slotDate;
        private LocalTime startTime;
        private LocalTime endTime;
        private String serviceName;
        private String customerName;
        private String customerPhone;
        private String notes;
        private String adminMemo;
        private ReservationStatus status;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Response(Reservation reservation) {
            this.id = reservation.getId();
            this.userId = reservation.getUser().getId();
            this.userEmail = reservation.getUser().getEmail();
            this.userName = reservation.getUser().getName();
            this.timeSlotId = reservation.getTimeSlot().getId();
            this.slotDate = reservation.getTimeSlot().getSlotDate();
            this.startTime = reservation.getTimeSlot().getStartTime();
            this.endTime = reservation.getTimeSlot().getEndTime();
            this.serviceName = reservation.getServiceName();
            this.customerName = reservation.getCustomerName();
            this.customerPhone = reservation.getCustomerPhone();
            this.notes = reservation.getNotes();
            this.adminMemo = reservation.getAdminMemo();
            this.status = reservation.getStatus();
            this.createdAt = reservation.getCreatedAt();
            this.updatedAt = reservation.getUpdatedAt();
        }
    }
}
