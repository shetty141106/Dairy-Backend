package com.example.dairy_backend.subscription.repository;

import com.example.dairy_backend.subscription.entity.SubscriptionJobRun;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SubscriptionJobRunRepository extends JpaRepository<SubscriptionJobRun, Long> {
    List<SubscriptionJobRun> findTop20ByOrderByStartedAtDesc();
}