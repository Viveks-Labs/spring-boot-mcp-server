package com.vlabs.mcpserver.config;

import java.time.Clock;
import java.time.LocalDate;

import com.vlabs.mcpserver.task.TaskPriority;
import com.vlabs.mcpserver.task.TaskRepository;
import com.vlabs.mcpserver.task.TaskService;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** General setup. Each {@code @Bean} method creates one object that Spring shares with other classes. */
@Configuration(proxyBeanMethods = false)
public class AppConfig {

    /** The computer's clock and time zone, used for due dates and timestamps. */
    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }

    /** Sample rows so there is something to query on first run. Turn off with SEED_DEMO_DATA=false. */
    @Bean
    @ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
    ApplicationRunner demoData(TaskRepository repository, TaskService tasks, Clock clock) {
        return args -> {
            // Runs once after startup. Leave an existing task list alone.
            if (repository.count() > 0) {
                return;
            }
            LocalDate today = LocalDate.now(clock);
            tasks.create("Send the monthly report", "Include the new sign-up numbers", TaskPriority.HIGH,
                    today.minusDays(1));
            tasks.create("Review the open pull requests", null, TaskPriority.MEDIUM, today);
            tasks.create("Tidy up the wiki", "Archive pages nobody has opened this year", TaskPriority.LOW, null);
        };
    }

}
