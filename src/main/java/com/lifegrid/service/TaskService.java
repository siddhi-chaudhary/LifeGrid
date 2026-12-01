package com.lifegrid.service;

import com.lifegrid.dto.TaskDtos;
import com.lifegrid.entity.Priority;
import com.lifegrid.entity.Task;
import com.lifegrid.entity.TaskStatus;
import com.lifegrid.exception.BadRequestException;
import com.lifegrid.exception.ResourceNotFoundException;
import com.lifegrid.repository.TaskRepository;
import com.lifegrid.repository.UserRepository;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class TaskService {

    public enum View { ALL, TODAY, UPCOMING, OVERDUE }

    private final TaskRepository tasks;
    private final UserRepository users;

    public TaskService(TaskRepository tasks, UserRepository users) {
        this.tasks = tasks;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<TaskDtos.Response> list(Long userId, View view, LocalDate date, Priority priority, TaskStatus status,
                                        String category, String q, LocalDate today) {
        View effectiveView = view == null ? View.ALL : view;
        Specification<Task> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("user").get("id"), userId));
            switch (effectiveView) {
                case TODAY -> p.add(cb.equal(root.<LocalDate>get("plannedDate"), today));
                case UPCOMING -> {
                    p.add(cb.greaterThan(root.<LocalDate>get("plannedDate"), today));
                    p.add(cb.notEqual(root.get("status"), TaskStatus.COMPLETED));
                }
                case OVERDUE -> {
                    Expression<LocalDate> due = cb.coalesce(root.<LocalDate>get("dueDate"), root.<LocalDate>get("plannedDate"));
                    p.add(cb.lessThan(due, today));
                    p.add(cb.notEqual(root.get("status"), TaskStatus.COMPLETED));
                }
                default -> { }
            }
            if (date != null) p.add(cb.equal(root.<LocalDate>get("plannedDate"), date));
            if (priority != null) p.add(cb.equal(root.get("priority"), priority));
            if (status != null) p.add(cb.equal(root.get("status"), status));
            String cat = Text.clean(category);
            if (cat != null) p.add(cb.equal(cb.lower(root.<String>get("category")), cat.toLowerCase()));
            String text = Text.clean(q);
            if (text != null) {
                String like = "%" + text.toLowerCase() + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.<String>get("title")), like),
                        cb.like(cb.lower(root.<String>get("description")), like),
                        cb.like(cb.lower(root.<String>get("notes")), like)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        Sort sort = effectiveView == View.ALL
                ? Sort.by(Sort.Order.desc("plannedDate"), Sort.Order.asc("startTime"), Sort.Order.asc("id"))
                : Sort.by(Sort.Order.asc("plannedDate"), Sort.Order.asc("startTime"), Sort.Order.asc("id"));
        return tasks.findAll(spec, sort).stream().map(TaskDtos.Response::from).toList();
    }

    /** Tasks planned for exactly one date: open tasks first, then by start time and priority. */
    @Transactional(readOnly = true)
    public List<TaskDtos.Response> forDate(Long userId, LocalDate date) {
        return tasks.findByUserIdAndPlannedDate(userId, date).stream()
                .sorted(Comparator.comparing((Task t) -> t.getStatus() == TaskStatus.COMPLETED)
                        .thenComparing(Task::getStartTime, Comparator.nullsLast(Comparator.<LocalTime>naturalOrder()))
                        .thenComparingInt(t -> -t.getPriority().ordinal())
                        .thenComparing(Task::getId))
                .map(TaskDtos.Response::from)
                .toList();
    }

    /** Unfinished tasks from earlier days, offered on the diary so they can be rescheduled by hand. */
    @Transactional(readOnly = true)
    public List<TaskDtos.Response> unfinishedBefore(Long userId, LocalDate date, int limit) {
        return tasks.findByUserIdAndPlannedDateBeforeAndStatusNotOrderByPlannedDateDesc(
                        userId, date, TaskStatus.COMPLETED, PageRequest.of(0, limit))
                .stream().map(TaskDtos.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public long countForDate(Long userId, LocalDate date) {
        return tasks.countByUserIdAndPlannedDate(userId, date);
    }

    @Transactional(readOnly = true)
    public TaskDtos.Stats stats(Long userId, LocalDate today) {
        long total = tasks.countByUserId(userId);
        long completed = tasks.countByUserIdAndStatus(userId, TaskStatus.COMPLETED);
        long inProgress = tasks.countByUserIdAndStatus(userId, TaskStatus.IN_PROGRESS);
        long pending = tasks.countByUserIdAndStatus(userId, TaskStatus.PENDING);
        long overdue = tasks.countOverdue(userId, TaskStatus.COMPLETED, today);
        long todayTotal = tasks.countByUserIdAndPlannedDate(userId, today);
        long todayDone = tasks.countByUserIdAndPlannedDateAndStatus(userId, today, TaskStatus.COMPLETED);
        int percent = total == 0 ? 0 : (int) Math.round(completed * 100.0 / total);
        return new TaskDtos.Stats(total, completed, inProgress, pending, overdue, todayTotal, todayDone, percent);
    }

    @Transactional(readOnly = true)
    public TaskDtos.Response get(Long userId, Long id) {
        return TaskDtos.Response.from(find(userId, id));
    }

    @Transactional
    public TaskDtos.Response create(Long userId, TaskDtos.Request request) {
        Task task = new Task();
        task.setUser(users.getReferenceById(userId));
        apply(task, request);
        return TaskDtos.Response.from(tasks.save(task));
    }

    @Transactional
    public TaskDtos.Response update(Long userId, Long id, TaskDtos.Request request) {
        Task task = find(userId, id);
        apply(task, request);
        return TaskDtos.Response.from(task);
    }

    @Transactional
    public TaskDtos.Response changeStatus(Long userId, Long id, TaskStatus status) {
        Task task = find(userId, id);
        applyStatus(task, status);
        return TaskDtos.Response.from(task);
    }

    /** Moves a task to another day. The task keeps its identity; nothing is copied. */
    @Transactional
    public TaskDtos.Response reschedule(Long userId, Long id, LocalDate newDate) {
        Task task = find(userId, id);
        task.setPlannedDate(newDate);
        if (task.getDueDate() != null && task.getDueDate().isBefore(newDate)) {
            task.setDueDate(newDate);
        }
        return TaskDtos.Response.from(task);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        tasks.delete(find(userId, id));
    }

    private Task find(Long userId, Long id) {
        return tasks.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Task"));
    }

    private void apply(Task task, TaskDtos.Request request) {
        if (request.dueDate() != null && request.dueDate().isBefore(request.plannedDate())) {
            throw new BadRequestException("The due date cannot be before the planned date");
        }
        task.setTitle(request.title().trim());
        task.setDescription(Text.clean(request.description()));
        task.setPlannedDate(request.plannedDate());
        task.setDueDate(request.dueDate());
        task.setStartTime(request.startTime());
        task.setPriority(request.priority() == null ? Priority.MEDIUM : request.priority());
        task.setCategory(Text.cleanOr(request.category(), "General"));
        task.setNotes(Text.clean(request.notes()));
        applyStatus(task, request.status() == null ? TaskStatus.PENDING : request.status());
    }

    private void applyStatus(Task task, TaskStatus status) {
        if (status == TaskStatus.COMPLETED && task.getStatus() != TaskStatus.COMPLETED) {
            task.setCompletedAt(LocalDateTime.now());
        } else if (status != TaskStatus.COMPLETED) {
            task.setCompletedAt(null);
        }
        task.setStatus(status);
    }
}
