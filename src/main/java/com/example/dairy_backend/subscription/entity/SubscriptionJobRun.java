package com.example.dairy_backend.subscription.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "subscription_job_runs")
@Getter
@Setter
public class SubscriptionJobRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_name", nullable = false, length = 80)
    private String jobName;

    @Column(name = "target_date", nullable = false)
    private LocalDate targetDate;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private JobRunStatus status = JobRunStatus.RUNNING;

    @Column(name = "generated_count", nullable = false)
    private int generatedCount = 0;

    @Column(name = "skipped_count", nullable = false)
    private int skippedCount = 0;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;
}