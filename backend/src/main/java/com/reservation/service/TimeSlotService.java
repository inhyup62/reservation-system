package com.reservation.service;

import com.reservation.dto.TimeSlotDto;
import com.reservation.entity.TimeSlot;
import com.reservation.repository.TimeSlotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TimeSlotService {

    private final TimeSlotRepository timeSlotRepository;

    @Transactional(readOnly = true)
    public List<TimeSlotDto.Response> getSlotsByDateRange(LocalDate startDate, LocalDate endDate) {
        return timeSlotRepository
                .findBySlotDateBetweenOrderBySlotDateAscStartTimeAsc(startDate, endDate)
                .stream()
                .map(TimeSlotDto.Response::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TimeSlotDto.Response> getAvailableSlots(LocalDate startDate, LocalDate endDate) {
        return timeSlotRepository
                .findBySlotDateBetweenAndAvailableTrueOrderBySlotDateAscStartTimeAsc(startDate, endDate)
                .stream()
                .filter(slot -> !slot.isFull())
                .map(TimeSlotDto.Response::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TimeSlotDto.Response> getAvailableSlotsFromToday() {
        return timeSlotRepository
                .findAvailableSlotsFromToday(LocalDate.now())
                .stream()
                .filter(slot -> !slot.isFull())
                .map(TimeSlotDto.Response::new)
                .collect(Collectors.toList());
    }

    @Transactional
    public TimeSlotDto.Response createSlot(TimeSlotDto.CreateRequest request) {
        // 동일 날짜/시간 슬롯 중복 체크
        timeSlotRepository.findBySlotDateAndStartTime(request.getSlotDate(), request.getStartTime())
                .ifPresent(slot -> {
                    throw new IllegalArgumentException("해당 날짜에 동일한 시작 시간의 슬롯이 이미 존재합니다.");
                });

        if (request.getEndTime().isBefore(request.getStartTime()) ||
            request.getEndTime().equals(request.getStartTime())) {
            throw new IllegalArgumentException("종료 시간은 시작 시간 이후여야 합니다.");
        }

        TimeSlot timeSlot = TimeSlot.builder()
                .slotDate(request.getSlotDate())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .maxCapacity(request.getMaxCapacity())
                .available(true)
                .note(request.getNote())
                .build();

        return new TimeSlotDto.Response(timeSlotRepository.save(timeSlot));
    }

    @Transactional
    public TimeSlotDto.Response updateSlot(Long id, TimeSlotDto.UpdateRequest request) {
        TimeSlot timeSlot = timeSlotRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("시간 슬롯을 찾을 수 없습니다."));

        if (request.getStartTime() != null) {
            timeSlot.setStartTime(request.getStartTime());
        }
        if (request.getEndTime() != null) {
            timeSlot.setEndTime(request.getEndTime());
        }
        if (request.getMaxCapacity() != null) {
            if (request.getMaxCapacity() < timeSlot.getCurrentCount()) {
                throw new IllegalArgumentException("최대 인원은 현재 예약 인원보다 적을 수 없습니다.");
            }
            timeSlot.setMaxCapacity(request.getMaxCapacity());
        }
        if (request.getAvailable() != null) {
            timeSlot.setAvailable(request.getAvailable());
        }
        if (request.getNote() != null) {
            timeSlot.setNote(request.getNote());
        }

        return new TimeSlotDto.Response(timeSlotRepository.save(timeSlot));
    }

    @Transactional
    public void deleteSlot(Long id) {
        TimeSlot timeSlot = timeSlotRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("시간 슬롯을 찾을 수 없습니다."));

        if (timeSlot.getCurrentCount() > 0) {
            throw new IllegalStateException("예약이 있는 슬롯은 삭제할 수 없습니다. 먼저 예약을 취소해주세요.");
        }

        timeSlotRepository.delete(timeSlot);
        log.info("시간 슬롯 삭제: id={}, date={}, time={}", id, timeSlot.getSlotDate(), timeSlot.getStartTime());
    }
}
