package com.reservation.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(
    name = "time_slots",
    uniqueConstraints = @UniqueConstraint(columnNames = {"slot_date", "start_time"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EntityListeners(AuditingEntityListener.class)
public class TimeSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "slot_date", nullable = false)
    private LocalDate slotDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "max_capacity", nullable = false)
    @Builder.Default
    private int maxCapacity = 1;

    @Column(name = "current_count", nullable = false)
    @Builder.Default
    private int currentCount = 0;

    @Column(nullable = false)
    @Builder.Default
    private boolean available = true;

    @Column(length = 200)
    private String note;

    @CreatedDate
    @Column(updatable = false)
    private java.time.LocalDateTime createdAt;

    @LastModifiedDate
    private java.time.LocalDateTime updatedAt;

    public boolean isFull() {
        return currentCount >= maxCapacity;
    }

    public void incrementCount() {
        this.currentCount++;
        if (this.currentCount >= this.maxCapacity) {
            this.available = false;
        }
    }

    public void decrementCount() {
        if (this.currentCount > 0) {
            this.currentCount--;
            this.available = true;
        }
    }
}
