package com.taskflow.backend.config;

import com.taskflow.backend.model.*;
import com.taskflow.backend.repository.ActivityLogRepository;
import com.taskflow.backend.repository.NotificationRepository;
import com.taskflow.backend.repository.TaskRepository;
import com.taskflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Loads demo data (an admin, two members, five sample tasks).
 * Run with: mvn spring-boot:run -Dspring-boot.run.profiles=seed
 */
@Component
@Profile("seed")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final NotificationRepository notificationRepository;
    private final ActivityLogRepository activityLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        System.out.println("Clearing existing data...");
        userRepository.deleteAll();
        taskRepository.deleteAll();
        notificationRepository.deleteAll();
        activityLogRepository.deleteAll();

        System.out.println("Creating users...");
        User admin = userRepository.save(User.builder()
                .name("Admin User")
                .email("admin@example.com")
                .password(passwordEncoder.encode("admin123"))
                .role(Role.ADMIN)
                .build());

        User alice = userRepository.save(User.builder()
                .name("Alice Johnson")
                .email("alice@example.com")
                .password(passwordEncoder.encode("member123"))
                .role(Role.MEMBER)
                .build());

        User bob = userRepository.save(User.builder()
                .name("Bob Smith")
                .email("bob@example.com")
                .password(passwordEncoder.encode("member123"))
                .role(Role.MEMBER)
                .build());

        System.out.println("Creating tasks...");
        Instant now = Instant.now();

        taskRepository.saveAll(List.of(
                Task.builder()
                        .title("Design landing page mockups")
                        .description("Create high-fidelity mockups for the new marketing landing page.")
                        .status(TaskStatus.IN_PROGRESS)
                        .priority(TaskPriority.HIGH)
                        .assignedToId(alice.getId())
                        .createdById(admin.getId())
                        .tags(List.of("design", "marketing"))
                        .dueDate(now.plus(5, ChronoUnit.DAYS))
                        .build(),
                Task.builder()
                        .title("Set up CI/CD pipeline")
                        .description("Configure GitHub Actions for automated testing and deployment.")
                        .status(TaskStatus.TODO)
                        .priority(TaskPriority.URGENT)
                        .assignedToId(bob.getId())
                        .createdById(admin.getId())
                        .tags(List.of("devops"))
                        .dueDate(now.plus(2, ChronoUnit.DAYS))
                        .build(),
                Task.builder()
                        .title("Write API documentation")
                        .description("Document all REST endpoints using Postman/OpenAPI.")
                        .status(TaskStatus.REVIEW)
                        .priority(TaskPriority.MEDIUM)
                        .assignedToId(alice.getId())
                        .createdById(admin.getId())
                        .tags(List.of("docs"))
                        .dueDate(now.plus(3, ChronoUnit.DAYS))
                        .build(),
                Task.builder()
                        .title("Fix login page responsiveness")
                        .description("The login page breaks on small mobile screens.")
                        .status(TaskStatus.DONE)
                        .priority(TaskPriority.LOW)
                        .assignedToId(bob.getId())
                        .createdById(admin.getId())
                        .tags(List.of("bug", "frontend"))
                        .completedAt(now)
                        .build(),
                Task.builder()
                        .title("Research competitor pricing")
                        .description("Gather pricing data from 5 competitors for the pricing page revamp.")
                        .status(TaskStatus.TODO)
                        .priority(TaskPriority.MEDIUM)
                        .assignedToId(null)
                        .createdById(alice.getId())
                        .tags(List.of("research"))
                        .dueDate(now.plus(7, ChronoUnit.DAYS))
                        .build()
        ));

        System.out.println("----------------------------------------");
        System.out.println("Seed complete!");
        System.out.println("Admin login  -> email: admin@example.com  | password: admin123");
        System.out.println("Member login -> email: alice@example.com  | password: member123");
        System.out.println("Member login -> email: bob@example.com    | password: member123");
        System.out.println("----------------------------------------");
    }
}
