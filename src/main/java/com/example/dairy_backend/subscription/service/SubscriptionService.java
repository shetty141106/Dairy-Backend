package com.example.dairy_backend.subscription.service;

import com.example.dairy_backend.branch.entity.DeliverySlot;
import com.example.dairy_backend.branch.repository.DeliverySlotRepository;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.common.exception.ResourceNotFoundException;
import com.example.dairy_backend.customer.entity.Customer;
import com.example.dairy_backend.customer.entity.CustomerAddress;
import com.example.dairy_backend.customer.service.CustomerService;
import com.example.dairy_backend.product.entity.ProductVariant;
import com.example.dairy_backend.product.service.ProductService;
import com.example.dairy_backend.subscription.dto.SubscriptionDtos.*;
import com.example.dairy_backend.subscription.entity.*;
import com.example.dairy_backend.subscription.repository.SubscriptionJobRunRepository;
import com.example.dairy_backend.subscription.repository.SubscriptionRepository;
import com.example.dairy_backend.subscription.repository.SubscriptionSkipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final SubscriptionRepository subRepo;
    private final SubscriptionSkipRepository skipRepo;
    private final SubscriptionJobRunRepository jobRunRepo;
    private final DeliverySlotRepository slotRepo;
    private final CustomerService customerService;
    private final ProductService productService;

    @Transactional
    public SubscriptionResponse create(Long customerId, CreateSubscriptionRequest req, Long actorId) {
        Customer customer = customerService.findCustomer(customerId);
        CustomerAddress address = customerService.findAddress(req.addressId(), customerId);
        DeliverySlot slot = slotRepo.findById(req.slotId())
                .orElseThrow(() -> new ResourceNotFoundException("Delivery slot not found"));

        if (req.scheduleType() == ScheduleType.WEEKDAYS
                && (req.weekdays() == null || req.weekdays().isEmpty())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Weekdays required for WEEKDAYS schedule");
        }

        Subscription sub = new Subscription();
        sub.setSubscriptionNo("SUB-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        sub.setCustomer(customer);
        sub.setAddress(address);
        sub.setSlot(slot);
        sub.setScheduleType(req.scheduleType());
        sub.setWeekdays(req.weekdays() != null ? req.weekdays().toArray(Short[]::new) : new Short[0]);
        sub.setStartDate(req.startDate());
        sub.setEndDate(req.endDate());
        sub.setStatus(SubscriptionStatus.ACTIVE);
        sub.setCreatedBy(actorId);

        for (SubItemRequest ir : req.items()) {
            ProductVariant v = productService.findVariant(ir.variantId());
            if (!v.getProduct().isSubscribable()) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                        v.getProduct().getName() + " is not subscribable");
            }
            SubscriptionItem item = new SubscriptionItem();
            item.setSubscription(sub);
            item.setVariant(v);
            item.setQuantity(ir.quantity());
            item.setEffectiveFrom(req.startDate());
            sub.getItems().add(item);
        }

        return toResponse(subRepo.save(sub));
    }

    @Transactional(readOnly = true)
    public List<SubscriptionResponse> listByCustomer(Long customerId) {
        return subRepo.findByCustomerUserId(customerId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SubscriptionResponse> listAll() {
        return subRepo.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SubscriptionResponse> listAllByBranch(Long branchId) {
        return subRepo.findAll().stream()
                .filter(sub -> sub.getCustomer().getBranch().getId().equals(branchId))
                .map(this::toResponse).toList();
    }

    @Transactional
    public SubscriptionResponse pause(Long subId, Long customerIdOrNull, PauseRequest req) {
        Subscription sub = findSub(subId, customerIdOrNull);
        if (sub.getStatus() != SubscriptionStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Only ACTIVE subscriptions can be paused");
        }
        sub.setStatus(SubscriptionStatus.PAUSED);
        sub.setPausedFrom(req.pausedFrom());
        sub.setPausedUntil(req.pausedUntil());
        return toResponse(subRepo.save(sub));
    }

    @Transactional
    public SubscriptionResponse resume(Long subId, Long customerIdOrNull) {
        Subscription sub = findSub(subId, customerIdOrNull);
        if (sub.getStatus() != SubscriptionStatus.PAUSED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Only PAUSED subscriptions can be resumed");
        }
        sub.setStatus(SubscriptionStatus.ACTIVE);
        sub.setPausedFrom(null);
        sub.setPausedUntil(null);
        return toResponse(subRepo.save(sub));
    }

    @Transactional
    public SubscriptionResponse cancel(Long subId, Long customerIdOrNull) {
        Subscription sub = findSub(subId, customerIdOrNull);
        if (sub.getStatus() == SubscriptionStatus.CANCELLED || sub.getStatus() == SubscriptionStatus.EXPIRED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Subscription already ended");
        }
        sub.setStatus(SubscriptionStatus.CANCELLED);
        return toResponse(subRepo.save(sub));
    }

    @Transactional
    public void addSkip(Long subId, Long customerIdOrNull, SkipRequest req, Long actorId) {
        Subscription sub = findSub(subId, customerIdOrNull);
        if (skipRepo.existsBySubscriptionIdAndSkipDate(sub.getId(), req.skipDate())) {
            return; // already skipped
        }
        SubscriptionSkip skip = new SubscriptionSkip();
        skip.setSubscription(sub);
        skip.setSkipDate(req.skipDate());
        skip.setReason(req.reason());
        skip.setCreatedBy(actorId);
        skipRepo.save(skip);
    }

    @Transactional
    public void removeSkip(Long subId, Long customerIdOrNull, LocalDate skipDate) {
        Subscription sub = findSub(subId, customerIdOrNull);
        skipRepo.findBySubscriptionIdAndSkipDate(sub.getId(), skipDate)
                .ifPresent(skipRepo::delete);
    }

    @Transactional(readOnly = true)
    public List<JobRunResponse> listJobRuns() {
        return jobRunRepo.findTop20ByOrderByStartedAtDesc().stream()
                .map(j -> new JobRunResponse(
                        j.getId(), j.getJobName(), j.getTargetDate(),
                        j.getStartedAt(), j.getFinishedAt(), j.getStatus(),
                        j.getGeneratedCount(), j.getSkippedCount(), j.getErrorMessage()))
                .toList();
    }

    private Subscription findSub(Long subId, Long customerIdOrNull) {
        if (customerIdOrNull != null) {
            return subRepo.findByIdAndCustomerUserId(subId, customerIdOrNull)
                    .orElseThrow(() -> new ResourceNotFoundException("Subscription not found"));
        }
        return subRepo.findById(subId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found"));
    }

    private SubscriptionResponse toResponse(Subscription s) {
        List<SubItemResponse> items = s.getItems().stream()
                .map(i -> new SubItemResponse(i.getId(), i.getVariant().getId(),
                        i.getQuantity(), i.getEffectiveFrom(), i.getEffectiveTo()))
                .toList();
        return new SubscriptionResponse(
                s.getId(), s.getSubscriptionNo(), s.getCustomer().getUserId(),
                s.getAddress().getId(), s.getSlot().getId(), s.getScheduleType(),
                s.getWeekdays(), s.getStartDate(), s.getEndDate(), s.getStatus(),
                s.getPausedFrom(), s.getPausedUntil(), s.getLastGeneratedDate(), items
        );
    }
}