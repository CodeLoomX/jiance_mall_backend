package com.jiance.business.course.domain;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonFormat;

public record Lesson(LocalDate date, @JsonFormat(pattern="HH:mm") LocalTime start,
                     @JsonFormat(pattern="HH:mm") LocalTime end) {
    public LocalDateTime begins() { return date.atTime(start); }
    public LocalDateTime finishes() { return date.atTime(end); }
    public boolean overlaps(Lesson other) {
        return date.equals(other.date()) && start.isBefore(other.end()) && other.start().isBefore(end);
    }
}
