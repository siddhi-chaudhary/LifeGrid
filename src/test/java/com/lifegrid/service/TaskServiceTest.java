package com.lifegrid.service;

import com.lifegrid.dto.TaskDtos;
import com.lifegrid.entity.Priority;
import com.lifegrid.entity.Task;
import com.lifegrid.entity.TaskStatus;
import com.lifegrid.entity.User;
import com.lifegrid.exception.BadRequestException;
import com.lifegrid.exception.ResourceNotFoundException;
import com.lifegrid.repository.TaskRepository;
import com.lifegrid.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock TaskRepository tasks;
    @Mock UserRepository users;
    @InjectMocks TaskService service;

    private static TaskDtos.Request request(LocalDate planned, LocalDate due) {
        return new TaskDtos.Request("Pack the bag", null, planned, due, null, null, null, null, null);
    }

    @Test
    void taskPlannedForTomorrowKeepsItsRealPlannedDate() {
        User owner = new User();
        when(users.getReferenceById(7L)).thenReturn(owner);
        when(tasks.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        TaskDtos.Response created = service.create(7L, request(tomorrow, null));

        assertThat(created.plannedDate()).isEqualTo(tomorrow);
        assertThat(created.status()).isEqualTo(TaskStatus.PENDING);
        assertThat(created.priority()).isEqualTo(Priority.MEDIUM);
        assertThat(created.category()).isEqualTo("General");
        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(tasks, times(1)).save(saved.capture());   // exactly one row: no per-day copies
        assertThat(saved.getValue().getUser()).isSameAs(owner);
    }

    @Test
    void dueDateBeforePlannedDateIsRejected() {
        LocalDate day = LocalDate.now();
        assertThatThrownBy(() -> service.create(1L, request(day, day.minusDays(1))))
                .isInstanceOf(BadRequestException.class);
        verify(tasks, never()).save(any());
    }

    @Test
    void completingRecordsTimeAndReopeningClearsIt() {
        Task task = new Task();
        task.setStatus(TaskStatus.PENDING);
        when(tasks.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(task));

        service.changeStatus(1L, 5L, TaskStatus.COMPLETED);
        assertThat(task.getStatus()).isEqualTo(TaskStatus.COMPLETED);
        assertThat(task.getCompletedAt()).isNotNull();

        service.changeStatus(1L, 5L, TaskStatus.IN_PROGRESS);
        assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(task.getCompletedAt()).isNull();
    }

    @Test
    void reschedulingMovesTheSameTaskInsteadOfCopyingIt() {
        Task task = new Task();
        LocalDate today = LocalDate.now();
        task.setPlannedDate(today);
        task.setDueDate(today);
        when(tasks.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(task));

        TaskDtos.Response moved = service.reschedule(1L, 5L, today.plusDays(3));

        assertThat(moved.plannedDate()).isEqualTo(today.plusDays(3));
        assertThat(moved.dueDate()).isEqualTo(today.plusDays(3)); // due date cannot precede the planned date
        verify(tasks, never()).save(any());
    }

    @Test
    void anotherUsersTaskIsReportedAsNotFound() {
        when(tasks.findByIdAndUserId(5L, 99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L, 5L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(99L, 5L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.changeStatus(99L, 5L, TaskStatus.COMPLETED)).isInstanceOf(ResourceNotFoundException.class);
        verify(tasks, never()).delete(any(Task.class));
    }

    @Test
    void tasksOnADayAreOrderedOpenFirstThenByTime() {
        LocalDate day = LocalDate.of(2026, 12, 1);
        Task done = task(1L, "Done early", TaskStatus.COMPLETED, LocalTime.of(7, 0), Priority.LOW);
        Task late = task(2L, "Late open", TaskStatus.PENDING, LocalTime.of(18, 0), Priority.LOW);
        Task early = task(3L, "Early open", TaskStatus.PENDING, LocalTime.of(9, 0), Priority.LOW);
        Task noTime = task(4L, "No time", TaskStatus.IN_PROGRESS, null, Priority.HIGH);
        when(tasks.findByUserIdAndPlannedDate(1L, day)).thenReturn(List.of(done, late, early, noTime));

        List<String> titles = service.forDate(1L, day).stream().map(TaskDtos.Response::title).toList();

        assertThat(titles).containsExactly("Early open", "Late open", "No time", "Done early");
    }

    private static Task task(Long id, String title, TaskStatus status, LocalTime time, Priority priority) {
        Task t = new Task();
        ReflectionTestUtils.setField(t, "id", id);
        t.setTitle(title);
        t.setStatus(status);
        t.setStartTime(time);
        t.setPriority(priority);
        return t;
    }
}
