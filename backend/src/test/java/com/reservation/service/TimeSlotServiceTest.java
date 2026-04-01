package com.reservation.service;

import com.reservation.dto.TimeSlotDto;
import com.reservation.entity.TimeSlot;
import com.reservation.repository.TimeSlotRepository;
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
class TimeSlotServiceTest {

    @Mock
    private TimeSlotRepository timeSlotRepository;

    @InjectMocks
    private TimeSlotService timeSlotService;

    // ---- createSlot ----

    @Test
    @DisplayName("시간 슬롯 생성 성공")
    void createSlot_withValidRequest_returnsSavedSlot() {
        // Arrange
        TimeSlotDto.CreateRequest request = new TimeSlotDto.CreateRequest();
        request.setSlotDate(LocalDate.now().plusDays(1));
        request.setStartTime(LocalTime.of(10, 0));
        request.setEndTime(LocalTime.of(11, 0));
        request.setMaxCapacity(5);

        TimeSlot saved = TimeSlot.builder()
                .id(1L)
                .slotDate(request.getSlotDate())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .maxCapacity(5)
                .available(true)
                .build();

        when(timeSlotRepository.findBySlotDateAndStartTime(
                request.getSlotDate(), request.getStartTime()))
                .thenReturn(Optional.empty());
        when(timeSlotRepository.save(any(TimeSlot.class))).thenReturn(saved);

        // Act
        TimeSlotDto.Response response = timeSlotService.createSlot(request);

        // Assert
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getMaxCapacity()).isEqualTo(5);
        verify(timeSlotRepository).save(any(TimeSlot.class));
    }

    @Test
    @DisplayName("시간 슬롯 생성 실패 - 동일 날짜/시간 슬롯 중복")
    void createSlot_withDuplicateDateTime_throwsIllegalArgumentException() {
        // Arrange
        TimeSlotDto.CreateRequest request = new TimeSlotDto.CreateRequest();
        request.setSlotDate(LocalDate.now().plusDays(1));
        request.setStartTime(LocalTime.of(10, 0));
        request.setEndTime(LocalTime.of(11, 0));
        request.setMaxCapacity(2);

        TimeSlot existing = TimeSlot.builder().id(99L).build();
        when(timeSlotRepository.findBySlotDateAndStartTime(
                request.getSlotDate(), request.getStartTime()))
                .thenReturn(Optional.of(existing));

        // Act & Assert
        assertThatThrownBy(() -> timeSlotService.createSlot(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("동일한 시작 시간의 슬롯이 이미 존재");
    }

    @Test
    @DisplayName("시간 슬롯 생성 실패 - 종료 시간이 시작 시간보다 이전")
    void createSlot_withInvalidTimeRange_throwsIllegalArgumentException() {
        // Arrange
        TimeSlotDto.CreateRequest request = new TimeSlotDto.CreateRequest();
        request.setSlotDate(LocalDate.now().plusDays(1));
        request.setStartTime(LocalTime.of(11, 0));
        request.setEndTime(LocalTime.of(10, 0));  // end before start
        request.setMaxCapacity(2);

        when(timeSlotRepository.findBySlotDateAndStartTime(any(), any()))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> timeSlotService.createSlot(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("종료 시간은 시작 시간 이후여야");
    }

    @Test
    @DisplayName("시간 슬롯 생성 실패 - 종료 시간이 시작 시간과 동일")
    void createSlot_withEqualStartEndTime_throwsIllegalArgumentException() {
        // Arrange
        TimeSlotDto.CreateRequest request = new TimeSlotDto.CreateRequest();
        request.setSlotDate(LocalDate.now().plusDays(1));
        request.setStartTime(LocalTime.of(10, 0));
        request.setEndTime(LocalTime.of(10, 0));  // equal
        request.setMaxCapacity(2);

        when(timeSlotRepository.findBySlotDateAndStartTime(any(), any()))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> timeSlotService.createSlot(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("종료 시간은 시작 시간 이후여야");
    }

    // ---- updateSlot ----

    @Test
    @DisplayName("시간 슬롯 최대 인원 수정 성공")
    void updateSlot_withValidCapacity_returnsUpdatedSlot() {
        // Arrange
        TimeSlot existing = TimeSlot.builder()
                .id(1L)
                .slotDate(LocalDate.now().plusDays(1))
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(11, 0))
                .maxCapacity(5)
                .currentCount(2)
                .available(true)
                .build();

        TimeSlotDto.UpdateRequest request = new TimeSlotDto.UpdateRequest();
        request.setMaxCapacity(10);

        when(timeSlotRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(timeSlotRepository.save(any(TimeSlot.class))).thenReturn(existing);

        // Act
        TimeSlotDto.Response response = timeSlotService.updateSlot(1L, request);

        // Assert
        assertThat(response).isNotNull();
        verify(timeSlotRepository).save(existing);
    }

    @Test
    @DisplayName("시간 슬롯 수정 실패 - 최대 인원을 현재 예약보다 적게 설정")
    void updateSlot_withCapacityBelowCurrentCount_throwsIllegalArgumentException() {
        // Arrange
        TimeSlot existing = TimeSlot.builder()
                .id(1L)
                .slotDate(LocalDate.now().plusDays(1))
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(11, 0))
                .maxCapacity(5)
                .currentCount(3)
                .available(true)
                .build();

        TimeSlotDto.UpdateRequest request = new TimeSlotDto.UpdateRequest();
        request.setMaxCapacity(2);  // below currentCount=3

        when(timeSlotRepository.findById(1L)).thenReturn(Optional.of(existing));

        // Act & Assert
        assertThatThrownBy(() -> timeSlotService.updateSlot(1L, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("현재 예약 인원보다 적을 수 없습니다");
    }

    @Test
    @DisplayName("시간 슬롯 수정 실패 - 존재하지 않는 슬롯")
    void updateSlot_withNonExistentId_throwsIllegalArgumentException() {
        // Arrange
        when(timeSlotRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> timeSlotService.updateSlot(999L, new TimeSlotDto.UpdateRequest()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("시간 슬롯을 찾을 수 없습니다");
    }
}
