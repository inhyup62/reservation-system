package com.reservation.service;

import com.reservation.dto.ReservationDto;
import com.reservation.entity.Reservation;
import com.reservation.entity.Reservation.ReservationStatus;
import com.reservation.entity.TimeSlot;
import com.reservation.entity.User;
import com.reservation.repository.ReservationRepository;
import com.reservation.repository.TimeSlotRepository;
import com.reservation.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private TimeSlotRepository timeSlotRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ReservationService reservationService;

    // ---- createReservation ----

    @Test
    @DisplayName("예약 생성 성공")
    void createReservation_withValidInput_returnsSavedReservation() {
        // Arrange
        User user = User.builder().id(1L).email("user@example.com").name("사용자")
                .role(User.Role.USER).enabled(true).build();

        TimeSlot slot = TimeSlot.builder()
                .id(10L).slotDate(LocalDate.now().plusDays(1))
                .startTime(LocalTime.of(10, 0)).endTime(LocalTime.of(11, 0))
                .maxCapacity(5).currentCount(0).available(true).build();

        ReservationDto.CreateRequest request = new ReservationDto.CreateRequest();
        request.setTimeSlotId(10L);
        request.setServiceName("컨설팅");
        request.setCustomerName("홍길동");
        request.setCustomerPhone("01012345678");

        Reservation saved = Reservation.builder()
                .id(100L).user(user).timeSlot(slot)
                .serviceName("컨설팅").customerName("홍길동")
                .customerPhone("01012345678").status(ReservationStatus.PENDING).build();

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));
        when(reservationRepository.existsActiveReservationByUserAndTimeSlot(1L, 10L))
                .thenReturn(false);
        when(timeSlotRepository.save(any(TimeSlot.class))).thenReturn(slot);
        when(reservationRepository.save(any(Reservation.class))).thenReturn(saved);

        // Act
        ReservationDto.Response response = reservationService.createReservation("user@example.com", request);

        // Assert
        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getServiceName()).isEqualTo("컨설팅");
        verify(reservationRepository).save(any(Reservation.class));
    }

    @Test
    @DisplayName("예약 생성 실패 - 사용자 없음")
    void createReservation_withUnknownUser_throwsIllegalArgumentException() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.createReservation(
                "unknown@example.com", new ReservationDto.CreateRequest()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("사용자를 찾을 수 없습니다");
    }

    @Test
    @DisplayName("예약 생성 실패 - 시간 슬롯 없음")
    void createReservation_withUnknownSlot_throwsIllegalArgumentException() {
        User user = User.builder().id(1L).email("user@example.com").name("사용자")
                .role(User.Role.USER).enabled(true).build();

        ReservationDto.CreateRequest request = new ReservationDto.CreateRequest();
        request.setTimeSlotId(999L);

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(timeSlotRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.createReservation("user@example.com", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("시간 슬롯이 존재하지 않습니다");
    }

    @Test
    @DisplayName("예약 생성 실패 - 비가용 슬롯")
    void createReservation_withUnavailableSlot_throwsIllegalStateException() {
        User user = User.builder().id(1L).email("user@example.com").name("사용자")
                .role(User.Role.USER).enabled(true).build();

        TimeSlot slot = TimeSlot.builder()
                .id(10L).slotDate(LocalDate.now().plusDays(1))
                .maxCapacity(1).currentCount(1).available(false).build();

        ReservationDto.CreateRequest request = new ReservationDto.CreateRequest();
        request.setTimeSlotId(10L);

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));

        assertThatThrownBy(() -> reservationService.createReservation("user@example.com", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("이미 예약이 마감된 시간대");
    }

    @Test
    @DisplayName("예약 생성 실패 - 과거 날짜")
    void createReservation_withPastDate_throwsIllegalArgumentException() {
        User user = User.builder().id(1L).email("user@example.com").name("사용자")
                .role(User.Role.USER).enabled(true).build();

        TimeSlot slot = TimeSlot.builder()
                .id(10L).slotDate(LocalDate.now().minusDays(1))  // past
                .maxCapacity(5).currentCount(0).available(true).build();

        ReservationDto.CreateRequest request = new ReservationDto.CreateRequest();
        request.setTimeSlotId(10L);

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));

        assertThatThrownBy(() -> reservationService.createReservation("user@example.com", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("이미 지난 날짜에는 예약할 수 없습니다");
    }

    @Test
    @DisplayName("예약 생성 실패 - 동일 시간대 중복 예약")
    void createReservation_withDuplicateReservation_throwsIllegalStateException() {
        User user = User.builder().id(1L).email("user@example.com").name("사용자")
                .role(User.Role.USER).enabled(true).build();

        TimeSlot slot = TimeSlot.builder()
                .id(10L).slotDate(LocalDate.now().plusDays(1))
                .maxCapacity(5).currentCount(2).available(true).build();

        ReservationDto.CreateRequest request = new ReservationDto.CreateRequest();
        request.setTimeSlotId(10L);

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));
        when(reservationRepository.existsActiveReservationByUserAndTimeSlot(1L, 10L))
                .thenReturn(true);

        assertThatThrownBy(() -> reservationService.createReservation("user@example.com", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("이미 해당 시간대에 예약이 존재합니다");
    }

    // ---- cancelMyReservation ----

    @Test
    @DisplayName("예약 취소 성공")
    void cancelMyReservation_byOwner_returnsCancelledReservation() {
        // Arrange
        User user = User.builder().id(1L).email("user@example.com").name("사용자")
                .role(User.Role.USER).enabled(true).build();

        TimeSlot slot = TimeSlot.builder().id(10L).maxCapacity(5).currentCount(1)
                .available(true).slotDate(LocalDate.now().plusDays(1)).build();

        Reservation reservation = Reservation.builder()
                .id(100L).user(user).timeSlot(slot)
                .status(ReservationStatus.PENDING).build();

        Reservation cancelled = Reservation.builder()
                .id(100L).user(user).timeSlot(slot)
                .status(ReservationStatus.CANCELLED).build();

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(reservationRepository.findById(100L)).thenReturn(Optional.of(reservation));
        when(timeSlotRepository.save(any(TimeSlot.class))).thenReturn(slot);
        when(reservationRepository.save(any(Reservation.class))).thenReturn(cancelled);

        // Act
        ReservationDto.Response response =
                reservationService.cancelMyReservation("user@example.com", 100L);

        // Assert
        assertThat(response.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
    }

    @Test
    @DisplayName("예약 취소 실패 - 본인 예약 아님")
    void cancelMyReservation_byNonOwner_throwsSecurityException() {
        User owner = User.builder().id(1L).email("owner@example.com").name("소유자")
                .role(User.Role.USER).enabled(true).build();
        User other = User.builder().id(2L).email("other@example.com").name("타인")
                .role(User.Role.USER).enabled(true).build();

        TimeSlot slot = TimeSlot.builder().id(10L).build();
        Reservation reservation = Reservation.builder()
                .id(100L).user(owner).timeSlot(slot).status(ReservationStatus.PENDING).build();

        when(userRepository.findByEmail("other@example.com")).thenReturn(Optional.of(other));
        when(reservationRepository.findById(100L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.cancelMyReservation("other@example.com", 100L))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("본인의 예약만 취소할 수 있습니다");
    }

    @Test
    @DisplayName("예약 취소 실패 - 이미 취소된 예약")
    void cancelMyReservation_alreadyCancelled_throwsIllegalStateException() {
        User user = User.builder().id(1L).email("user@example.com").name("사용자")
                .role(User.Role.USER).enabled(true).build();

        TimeSlot slot = TimeSlot.builder().id(10L).build();
        Reservation reservation = Reservation.builder()
                .id(100L).user(user).timeSlot(slot).status(ReservationStatus.CANCELLED).build();

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(reservationRepository.findById(100L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.cancelMyReservation("user@example.com", 100L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("이미 취소된 예약입니다");
    }

    @Test
    @DisplayName("예약 취소 실패 - 완료된 예약")
    void cancelMyReservation_alreadyCompleted_throwsIllegalStateException() {
        User user = User.builder().id(1L).email("user@example.com").name("사용자")
                .role(User.Role.USER).enabled(true).build();

        TimeSlot slot = TimeSlot.builder().id(10L).build();
        Reservation reservation = Reservation.builder()
                .id(100L).user(user).timeSlot(slot).status(ReservationStatus.COMPLETED).build();

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(reservationRepository.findById(100L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.cancelMyReservation("user@example.com", 100L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("완료된 예약은 취소할 수 없습니다");
    }
}
