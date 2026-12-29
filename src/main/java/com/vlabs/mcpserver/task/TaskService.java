package com.vlabs.mcpserver.task;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The rules for working with tasks: checking input, filling in defaults and updating the database.
 *
 * <p>The MCP classes call this class, so the rules are the same whichever tool, resource or prompt is
 * used. {@code @Transactional} makes each method all-or-nothing: if it fails, the database is unchanged.
 */
@Service
@Transactional(readOnly = true)
public class TaskService {

    public static final int DEFAULT_LIMIT = 50;
    public static final int MAX_LIMIT = 200;

    private final TaskRepository repository;
    /** Supplies the current time. Passing it in lets a test use a fixed date. */
    private final Clock clock;

    public TaskService(TaskRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /** Saves a new task. The priority is MEDIUM if none is given. */
    @Transactional
    public TaskView create(String title, String description, TaskPriority priority, LocalDate dueDate) {
        Task task = new Task(validTitle(title), validDescription(description),
                priority == null ? TaskPriority.MEDIUM : priority, dueDate, clock.instant());
        return view(repository.save(task));
    }

    public TaskView get(long id) {
        return view(find(id));
    }

    /** Finds tasks. A null status or priority means "any". */
    public List<TaskView> list(TaskStatus status, TaskPriority priority, Integer limit) {
        int size = limit == null ? DEFAULT_LIMIT : limit;
        if (size < 1 || size > MAX_LIMIT) {
            throw new IllegalArgumentException("limit must be between 1 and " + MAX_LIMIT);
        }
        return repository.search(status, priority, PageRequest.of(0, size)).stream().map(this::view).toList();
    }

    /** Every task that is not finished. */
    public List<TaskView> listOpen() {
        return repository.findByStatusNotOrderByIdAsc(TaskStatus.DONE).stream().map(this::view).toList();
    }

    /** Changes only the fields that were given; null means "leave as it is". */
    @Transactional
    public TaskView update(long id, TaskUpdate update) {
        if (update.clearDueDate() && update.dueDate() != null) {
            throw new IllegalArgumentException("Set either dueDate or clearDueDate, not both");
        }
        // Validate everything first so a bad field never leaves a half-applied update.
        String title = update.title() == null ? null : validTitle(update.title());
        String description = validDescription(update.description());

        Task task = find(id);
        if (title != null) {
            task.setTitle(title);
        }
        if (description != null) {
            task.setDescription(description);
        }
        if (update.status() != null) {
            task.setStatus(update.status());
        }
        if (update.priority() != null) {
            task.setPriority(update.priority());
        }
        if (update.dueDate() != null) {
            task.setDueDate(update.dueDate());
        }
        else if (update.clearDueDate()) {
            task.setDueDate(null);
        }
        // No save() call is needed: JPA writes changes to a loaded task when the transaction ends.
        task.setUpdatedAt(clock.instant());
        return view(task);
    }

    @Transactional
    public void delete(long id) {
        repository.delete(find(id));
    }

    public TaskSummary summary() {
        return new TaskSummary(repository.count(), repository.countByStatus(TaskStatus.TODO),
                repository.countByStatus(TaskStatus.IN_PROGRESS), repository.countByStatus(TaskStatus.DONE),
                repository.countByDueDateBeforeAndStatusNot(today(), TaskStatus.DONE));
    }

    /** Loads a task, or fails with a message that tells Claude what to do next. */
    private Task find(long id) {
        return repository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
    }

    private TaskView view(Task task) {
        return TaskView.of(task, today());
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static String validTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        String trimmed = title.strip();
        if (trimmed.length() > Task.MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException("title must be at most " + Task.MAX_TITLE_LENGTH + " characters");
        }
        return trimmed;
    }

    private static String validDescription(String description) {
        if (description != null && description.length() > Task.MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException(
                    "description must be at most " + Task.MAX_DESCRIPTION_LENGTH + " characters");
        }
        return description;
    }

}
