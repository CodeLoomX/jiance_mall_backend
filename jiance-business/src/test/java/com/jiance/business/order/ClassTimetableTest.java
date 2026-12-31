package com.jiance.business.order;

import com.jiance.business.course.domain.Lesson;
import com.jiance.common.exception.ServiceException;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ClassTimetableTest {
    private final LocalDate day = LocalDate.of(2027,1,16);
    private Lesson at(int offset, int hour, int end) {
        return new Lesson(day.plusDays(offset),LocalTime.of(hour,0),LocalTime.of(end,0));
    }

    @Test void weekendCanSkipWeekdays() {
        var lessons=List.of(at(0,9,17),at(1,9,17),at(7,9,17),at(8,9,17),at(14,9,17));
        ClassTimetable.validate(lessons,day,LocalTime.of(9,0),5);
        assertEquals(LocalDate.of(2027,1,30),lessons.get(4).finishes().toLocalDate());
    }

    @Test void adjacentLessonsAllowedButDoNotCountAsTwoDays() {
        var list=List.of(at(0,9,11),at(0,11,14));
        ClassTimetable.validate(list,day,LocalTime.of(9,0),1);
        assertThrows(ServiceException.class,()->ClassTimetable.validate(list,day,LocalTime.of(9,0),2));
    }

    @Test void invalidScheduleRejected() {
        var nine=LocalTime.of(9,0);
        for(var lessons:List.of(List.of(at(0,9,9)),List.of(at(1,9,17)),List.of(at(0,9,12),at(0,11,13))))
            assertThrows(ServiceException.class,()->ClassTimetable.validate(lessons,day,nine,1));
    }
}
