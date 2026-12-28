package com.example.dairy_backend.subscription.service;

import com.example.dairy_backend.order.dto.OrderDtos.OrderItemRequest;
import com.example.dairy_backend.order.entity.OrderType;
import com.example.dairy_backend.order.entity.PaymentMode;
import com.example.dairy_backend.order.entity.PlacedVia;
import com.example.dairy_backend.order.service.OrderService;
import com.example.dairy_backend.subscription.dto.SubscriptionDtos.JobRunResponse;
import com.example.dairy_backend.subscription.entity.*;
import com.example.dairy_backend.subscription.repository.SubscriptionJobRunRepository;
import com.example.dairy_backend.subscription.repository.SubscriptionRepository;
import com.example.dairy_backend.subscription.repository.SubscriptionSkipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionOrderGenerator {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

    private final SubscriptionRepository subRepo;
    private final SubscriptionSkipRepository skipRepo;
    private final SubscriptionJobRunRepository jobRunRepo;
    private final OrderService orderService;

    // Runs automatically every day at 22:30 IST (after cut-off)
    // Add @SchedulerLock(name = "SubscriptionOrderGenerator") once ShedLock deps are added to pom.xml
    @Scheduled(cron = "0 30 22 * * *", zone = "Asia/Kolkata")
    public void runDailyJob() {
        LocalDate tomorrow = LocalDate.now(BUSINESS_ZONE).plusDays(1);
        generateForDate(tomorrow, null);
    }

    public JobRunResponse generateForDate(LocalDate targetDate, Long actorId) {
        SubscriptionJobRun run = new SubscriptionJobRun();
        run.setJobName("SubscriptionOrderGenerator");
        run.setTargetDate(targetDate);
        run.setStatus(JobRunStatus.RUNNING);
        run = jobRunRepo.save(run);

        int generated = 0;
        int skipped = 0;

        try {
            List<Subscription> activeSubs = subRepo.findByStatus(SubscriptionStatus.ACTIVE);
            for (Subscription sub : activeSubs) {
                if (!shouldDeliverOn(sub, targetDate)
                        || skipRepo.existsBySubscriptionIdAndSkipDate(sub.getId(), targetDate)) {
                    skipped++;
                    continue;
                }

                List<OrderItemRequest> itemReqs = sub.getItems().stream()
                        .filter(i -> !targetDate.isBefore(i.getEffectiveFrom())
                                && (i.getEffectiveTo() == null || !targetDate.isAfter(i.getEffectiveTo())))
                        .map(i -> new OrderItemRequest(i.getVariant().getId(), i.getQuantity()))
                        .toList();

                if (itemReqs.isEmpty()) {
                    skipped++;
                    continue;
                }

                try {
                    orderService.createOrderInternal(
                            sub.getCustomer(), sub.getAddress(), sub.getSlot(),
                            targetDate, PaymentMode.valueOf(sub.getCustomer().getBillingMode().name()),
                            itemReqs, OrderType.SUBSCRIPTION, sub.getId(),
                            PlacedVia.SCHEDULER, true, actorId
                    );
                    sub.setLastGeneratedDate(targetDate);
                    subRepo.save(sub);
                    generated++;
                } catch (DataIntegrityViolationException dup) {
                    // Unique partial index (subscription_id, delivery_date) prevented duplicate
                    skipped++;
                } catch (Exception ex) {
                    log.error("Failed generating order for subscription {}: {}", sub.getId(), ex.getMessage());
                    skipped++;
                }
            }
            run.setStatus(JobRunStatus.COMPLETED);
        } catch (Exception ex) {
            run.setStatus(JobRunStatus.FAILED);
            run.setErrorMessage(ex.getMessage());
        }

        run.setGeneratedCount(generated);
        run.setSkippedCount(skipped);
        run.setFinishedAt(Instant.now());
        run = jobRunRepo.save(run);

        return new JobRunResponse(
                run.getId(), run.getJobName(), run.getTargetDate(),
                run.getStartedAt(), run.getFinishedAt(), run.getStatus(),
                run.getGeneratedCount(), run.getSkippedCount(), run.getErrorMessage()
        );
    }

    private boolean shouldDeliverOn(Subscription sub, LocalDate date) {
        if (date.isBefore(sub.getStartDate())) return false;
        if (sub.getEndDate() != null && date.isAfter(sub.getEndDate())) return false;

        if (sub.getPausedFrom() != null && !date.isBefore(sub.getPausedFrom())
                && (sub.getPausedUntil() == null || !date.isAfter(sub.getPausedUntil()))) {
            return false;
        }

        return switch (sub.getScheduleType()) {
            case DAILY -> true;
            case ALTERNATE_DAYS -> ChronoUnit.DAYS.between(sub.getStartDate(), date) % 2 == 0;
            case WEEKDAYS -> {
                short day = (short) date.getDayOfWeek().getValue(); // 1=Mon .. 7=Sun
                yield Arrays.asList(sub.getWeekdays()).contains(day);
            }
        };
    }
}