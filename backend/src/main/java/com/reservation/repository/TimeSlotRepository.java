package com.reservation.repository;

import com.reservation.entity.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

    List<TimeSlot> findBySlotDateOrderByStartTimeAsc(LocalDate slotDate);

    List<TimeSlot> findBySlotDateBetweenOrderBySlotDateAscStartTimeAsc(
            LocalDate startDate, LocalDate endDate);

    List<TimeSlot> findBySlotDateBetweenAndAvailableTrueOrderBySlotDateAscStartTimeAsc(
            LocalDate startDate, LocalDate endDate);

    @Query("SELECT t FROM TimeSlot t WHERE t.slotDate >= :today AND t.available = true ORDER BY t.slotDate, t.startTime")
    List<TimeSlot> findAvailableSlotsFromToday(@Param("today") LocalDate today);

    Optional<TimeSlot> findBySlotDateAndStartTime(LocalDate slotDate, LocalTime startTime);

    @Query("SELECT CASE WHEN COUNT(t) > 0 THEN true ELSE false END FROM TimeSlot t " +
           "WHERE t.slotDate = :date AND t.startTime = :startTime AND t.id != :excludeId")
    boolean existsBySlotDateAndStartTimeAndIdNot(
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("excludeId") Long excludeId);
}
