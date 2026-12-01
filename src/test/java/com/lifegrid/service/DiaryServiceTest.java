package com.lifegrid.service;

import com.lifegrid.dto.DiaryDtos;
import com.lifegrid.dto.HabitDtos;
import com.lifegrid.dto.JournalDtos;
import com.lifegrid.dto.TaskDtos;
import com.lifegrid.entity.Priority;
import com.lifegrid.entity.TaskStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DiaryServiceTest {

    @Mock TaskService taskService;
    @Mock HabitService habitService;
    @Mock FinanceService financeService;
    @Mock CalendarService calendarService;
    @Mock JournalService journalService;
    @InjectMocks DiaryService diary;

    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);

    private static TaskDtos.Response task(long id, TaskStatus status) {
        return new TaskDtos.Response(id, "Task " + id, null, DEC_1, null, null, Priority.MEDIUM, "General", status, null, null);
    }

    private static HabitDtos.DailyItem habit(long id, boolean done) {
        return new HabitDtos.DailyItem(id, "Habit " + id, null, "General", null, null, done, null);
    }

    @Test
    void dayCombinesTasksHabitsAndJournalForTheRequestedDate() {
        when(taskService.forDate(1L, DEC_1)).thenReturn(List.of(task(1, TaskStatus.COMPLETED), task(2, TaskStatus.PENDING)));
        when(habitService.daily(1L, DEC_1)).thenReturn(List.of(habit(1, true), habit(2, false)));
        when(journalService.get(1L, DEC_1)).thenReturn(
                new JournalDtos.Response(DEC_1, "HAPPY", "", "", "", "", "", "", ""));
        when(taskService.countForDate(1L, DEC_1.plusDays(1))).thenReturn(4L);

        DiaryDtos.Response day = diary.day(1L, DEC_1);

        assertThat(day.date()).isEqualTo(DEC_1);
        assertThat(day.dayName()).isEqualTo("Tuesday");
        assertThat(day.tasks().total()).isEqualTo(2);
        assertThat(day.tasks().completed()).isEqualTo(1);
        assertThat(day.tasks().pending()).isEqualTo(1);
        assertThat(day.habits().percent()).isEqualTo(50);
        assertThat(day.overallProgress()).isEqualTo(50);
        assertThat(day.journal().mood()).isEqualTo("HAPPY");
        assertThat(day.tomorrowTaskCount()).isEqualTo(4);
    }

    @Test
    void emptyDayHasZeroProgress() {
        DiaryDtos.Response day = diary.day(1L, DEC_1);
        assertThat(day.overallProgress()).isZero();
        assertThat(day.tasks().items()).isEmpty();
    }
}
