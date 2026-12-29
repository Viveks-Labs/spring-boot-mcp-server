package com.vlabs.mcpserver.task;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Each test rolls back, so they all start from an empty table. */
@SpringBootTest(properties = { "app.seed-demo-data=false", "spring.datasource.url=jdbc:h2:mem:service-test" })
@Transactional
class TaskServiceTest {

    @Autowired
    private TaskService tasks;

    @Test
    void createAppliesDefaults() {
        TaskView task = tasks.create("  Buy milk ", null, null, null);

        assertThat(task.title()).isEqualTo("Buy milk");
        assertThat(task.status()).isEqualTo(TaskStatus.TODO);
        assertThat(task.priority()).isEqualTo(TaskPriority.MEDIUM);
        assertThat(task.overdue()).isFalse();
    }

    @Test
    void createRejectsBadTitles() {
        assertThatIllegalArgumentException().isThrownBy(() -> tasks.create(" ", null, null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> tasks.create("x".repeat(201), null, null, null));
    }

    @Test
    void listFiltersAndPutsUndatedTasksLast() {
        LocalDate today = LocalDate.now();
        tasks.create("undated", null, TaskPriority.HIGH, null);
        tasks.create("later", null, TaskPriority.HIGH, today.plusDays(5));
        tasks.create("sooner", null, TaskPriority.LOW, today.plusDays(1));

        assertThat(tasks.list(null, null, null)).extracting(TaskView::title)
            .containsExactly("sooner", "later", "undated");
        assertThat(tasks.list(TaskStatus.TODO, TaskPriority.HIGH, null)).extracting(TaskView::title)
            .containsExactly("later", "undated");
        assertThat(tasks.list(TaskStatus.DONE, null, null)).isEmpty();
        assertThat(tasks.list(null, null, 1)).hasSize(1);
        assertThatIllegalArgumentException().isThrownBy(() -> tasks.list(null, null, 0));
    }

    @Test
    void updateChangesOnlyTheGivenFields() {
        LocalDate due = LocalDate.now().plusDays(1);
        TaskView created = tasks.create("Write docs", "Draft", TaskPriority.LOW, due);

        TaskView started = tasks.update(created.id(),
                new TaskUpdate(null, null, TaskStatus.IN_PROGRESS, null, null, false));
        assertThat(started.status()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(started.title()).isEqualTo("Write docs");
        assertThat(started.description()).isEqualTo("Draft");
        assertThat(started.dueDate()).isEqualTo(due);

        TaskView undated = tasks.update(created.id(), new TaskUpdate(null, null, null, null, null, true));
        assertThat(undated.dueDate()).isNull();
    }

    @Test
    void summaryCountsOnlyUnfinishedTasksAsOverdue() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        tasks.create("late", null, null, yesterday);
        TaskView finished = tasks.create("finished", null, null, yesterday);
        tasks.update(finished.id(), new TaskUpdate(null, null, TaskStatus.DONE, null, null, false));

        assertThat(tasks.summary()).isEqualTo(new TaskSummary(2, 1, 0, 1, 1));
    }

    @Test
    void deleteRemovesTheTask() {
        long id = tasks.create("Temporary", null, null, null).id();

        tasks.delete(id);

        assertThatThrownBy(() -> tasks.get(id)).isInstanceOf(TaskNotFoundException.class)
            .hasMessageContaining("list_tasks");
    }

}
