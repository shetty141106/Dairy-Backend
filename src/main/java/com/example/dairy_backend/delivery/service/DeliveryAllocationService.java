package com.example.dairy_backend.delivery.service;

import com.example.dairy_backend.billing.service.LedgerService;
import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.branch.entity.DeliveryArea;
import com.example.dairy_backend.branch.entity.DeliverySlot;
import com.example.dairy_backend.branch.entity.FailureReason;
import com.example.dairy_backend.branch.repository.DeliverySlotRepository;
import com.example.dairy_backend.branch.repository.FailureReasonRepository;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.common.exception.ResourceNotFoundException;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.delivery.dto.DeliveryDtos.*;
import com.example.dairy_backend.delivery.entity.*;
import com.example.dairy_backend.delivery.repository.DeliveryRunRepository;
import com.example.dairy_backend.delivery.repository.DeliveryStopRepository;
import com.example.dairy_backend.delivery.repository.DeliveryProofRepository;
import com.example.dairy_backend.inventory.service.InventoryService;
import com.example.dairy_backend.inventory.service.InventoryOperationsService;
import com.example.dairy_backend.order.entity.Order;
import com.example.dairy_backend.order.entity.OrderItem;
import com.example.dairy_backend.order.entity.OrderStatus;
import com.example.dairy_backend.order.entity.PaymentStatus;
import com.example.dairy_backend.order.repository.OrderRepository;
import com.example.dairy_backend.order.service.OrderService;
import com.example.dairy_backend.user.entity.User;
import com.example.dairy_backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryAllocationService {

    private static final int MAX_OTP_ATTEMPTS = 5;

    private final DeliveryRunRepository runRepo;
    private final DeliveryStopRepository stopRepo;
    private final DeliveryProofRepository proofRepo;
    private final OrderRepository orderRepo;
    private final OrderService orderService;
    private final InventoryService inventoryService;
    private final InventoryOperationsService inventoryOperationsService;
    private final DeliverySlotRepository slotRepo;
    private final FailureReasonRepository reasonRepo;
    private final UserRepository userRepo;
    private final SecureRandom random = new SecureRandom();
    private final LedgerService ledgerService;
    private final BranchAccessService branchAccessService;
    private final JdbcTemplate jdbcTemplate;

    // --- 1. Plan & Generate Runs (Admin) ---
    @Transactional
    public List<DeliveryRunResponse> generateRuns(GenerateRunsRequest req, Long actorId, CurrentUser user) {
        branchAccessService.assertCanAccessBranch(user, req.branchId());
        DeliverySlot slot = slotRepo.findById(req.slotId())
                .orElseThrow(() -> new ResourceNotFoundException("Delivery slot not found"));
        branchAccessService.assertCanAccessBranch(user, slot.getBranch().getId());
        if (!slot.getBranch().getId().equals(req.branchId())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Delivery slot does not belong to the selected branch");
        }

        // Serialize run generation for the same branch/date/slot across application instances.
        String lockKey = "delivery-runs:" + req.branchId() + ":" + req.deliveryDate() + ":" + req.slotId();
        jdbcTemplate.query("SELECT pg_advisory_xact_lock(hashtext(?))",
                ps -> ps.setString(1, lockKey), rs -> {
                    if (rs.next()) rs.getObject(1);
                    return null;
                });

        // Load the selected branch/date once and explain every exclusion when no
        // order can be scheduled. Returning an empty list silently looked like a
        // successful generation to the Admin UI and hid checkout/serviceability issues.
        List<Order> branchDateOrders = orderRepo.findByBranchIdAndDeliveryDate(
                req.branchId(), req.deliveryDate());
        List<Order> slotOrders = branchDateOrders.stream()
                .filter(o -> o.getSlot().getId().equals(req.slotId()))
                .toList();
        List<Order> scheduledOrders = slotOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.SCHEDULED)
                .toList();
        List<Order> ordersWithArea = scheduledOrders.stream()
                .filter(o -> o.getAddress().getDeliveryArea() != null)
                .toList();
        List<Order> eligible = ordersWithArea.stream()
                .filter(o -> !stopRepo.existsByOrderId(o.getId()))
                .toList();

        if (eligible.isEmpty()) {
            long alreadyInRun = ordersWithArea.stream()
                    .filter(o -> stopRepo.existsByOrderId(o.getId()))
                    .count();
            long missingArea = scheduledOrders.size() - ordersWithArea.size();
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "No delivery runs generated. Matching orders for this branch/date: "
                            + branchDateOrders.size()
                            + "; matching slot: " + slotOrders.size()
                            + "; SCHEDULED: " + scheduledOrders.size()
                            + "; missing delivery area: " + missingArea
                            + "; already included in a run: " + alreadyInRun
                            + ". Place an order for this exact branch, date and slot, "
                            + "and make sure its saved address has an active delivery area.");
        }

        Map<Long, List<Order>> byArea = eligible.stream()
                .collect(Collectors.groupingBy(o -> o.getAddress().getDeliveryArea().getId()));

        List<DeliveryRunResponse> created = new ArrayList<>();
        for (List<Order> areaOrders : byArea.values()) {
            DeliveryArea area = areaOrders.get(0).getAddress().getDeliveryArea();
            areaOrders.sort(Comparator.comparing(o -> o.getAddress().getPincode()));

            DeliveryRun run = new DeliveryRun();
            run.setRunNo("RUN-" + req.deliveryDate().format(DateTimeFormatter.BASIC_ISO_DATE)
                    + "-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase());
            run.setBranch(area.getBranch());
            run.setDeliveryArea(area);
            run.setDeliveryDate(req.deliveryDate());
            run.setSlot(slot);
            run.setStatus(DeliveryRunStatus.PLANNED);
            run.setCreatedBy(actorId);

            int seq = 1;
            BigDecimal expectedCash = BigDecimal.ZERO;
            for (Order order : areaOrders) {
                DeliveryStop stop = new DeliveryStop();
                stop.setRun(run);
                stop.setOrder(order);
                stop.setSequenceNo(seq++);
                stop.setStatus(DeliveryStopStatus.SCHEDULED);
                stop.setProofType(ProofType.OTP);
                run.getStops().add(stop);
                if (order.getPaymentMode() == com.example.dairy_backend.order.entity.PaymentMode.COD) {
                    expectedCash = expectedCash.add(order.getTotalAmount());
                }
            }
            run.setCashExpected(expectedCash);
            created.add(toRunResponse(runRepo.save(run)));
        }
        return created;
    }

    @Transactional(readOnly = true)
    public List<DeliveryRunResponse> listRuns(Long branchId, LocalDate date, CurrentUser user) {
        branchId = branchAccessService.resolveBranchId(user, branchId);
        return runRepo.findByBranchIdAndDeliveryDate(branchId, date).stream()
                .map(this::toRunResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<FailureReasonOption> listActiveFailureReasons() {
        return reasonRepo.findByStatusOrderByLabelAsc(ActiveStatus.ACTIVE).stream()
                .map(reason -> new FailureReasonOption(reason.getId(), reason.getCode(), reason.getLabel(),
                        reason.isRequiresPhoto(), reason.isRescheduleAllowed()))
                .toList();
    }

    @Transactional
    public List<DeliveryRunResponse> listPartnerActiveRuns(Long partnerId) {
        List<DeliveryRun> runs = runRepo.findByDeliveryPartnerIdAndStatusInOrderByDeliveryDateAsc(partnerId,
                List.of(DeliveryRunStatus.ASSIGNED, DeliveryRunStatus.LOADED, DeliveryRunStatus.IN_PROGRESS));
        runs.forEach(this::synchronizeRunCompletion);
        return runs.stream()
                .filter(run -> run.getStatus() != DeliveryRunStatus.COMPLETED
                        && run.getStatus() != DeliveryRunStatus.CLOSED)
                .map(this::toRunResponse).toList();
    }

    @Transactional
    public List<DeliveryRunResponse> listPartnerRuns(Long partnerId, LocalDate date) {
        List<DeliveryRun> runs = runRepo.findByDeliveryPartnerIdAndDeliveryDate(partnerId, date);
        runs.forEach(this::synchronizeRunCompletion);
        return runs.stream()
                .filter(run -> run.getStatus() != DeliveryRunStatus.COMPLETED
                        && run.getStatus() != DeliveryRunStatus.CLOSED)
                .map(this::toRunResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<DeliveryRunResponse> listPartnerRunHistory(Long partnerId, LocalDate beforeDate) {
        // Delivery may be completed against a run whose scheduled delivery date is
        // later than the current date. History must therefore be based on terminal
        // stop activity, not only on deliveryDate < tomorrow.
        return runRepo.findByDeliveryPartnerIdOrderByDeliveryDateDesc(partnerId).stream()
                .filter(run -> run.getStops().stream().anyMatch(stop ->
                        stop.getStatus() == DeliveryStopStatus.DELIVERED
                                || stop.getStatus() == DeliveryStopStatus.FAILED
                                || stop.getStatus() == DeliveryStopStatus.CANCELLED))
                .map(this::toRunResponse).toList();
    }

    @Transactional(readOnly = true)
    public DeliveryRunResponse getRun(Long runId) {
        return toRunResponse(findRun(runId));
    }

    @Transactional(readOnly = true)
    public DeliveryRunResponse getAdminRun(Long runId, CurrentUser user) {
        DeliveryRun run = findRun(runId);
        branchAccessService.assertCanAccessBranch(user, run.getBranch().getId());
        return toRunResponse(run);
    }

    @Transactional(readOnly = true)
    public DeliveryRunResponse getPartnerRun(Long runId, Long partnerId) {
        DeliveryRun run = findRun(runId);
        ensurePartnerOwnsRun(run, partnerId);
        return toRunResponse(run);
    }

    // --- 2. Pick List (quantities per variant to load) ---
    @Transactional(readOnly = true)
    public List<PickListItem> getPickList(Long runId) {
        DeliveryRun run = findRun(runId);
        return buildPickList(run);
    }

    @Transactional(readOnly = true)
    public List<PickListItem> getAdminPickList(Long runId, CurrentUser user) {
        DeliveryRun run = findRun(runId);
        branchAccessService.assertCanAccessBranch(user, run.getBranch().getId());
        return buildPickList(run);
    }

    @Transactional(readOnly = true)
    public List<PickListItem> getPartnerPickList(Long runId, Long partnerId) {
        DeliveryRun run = findRun(runId);
        ensurePartnerOwnsRun(run, partnerId);
        return buildPickList(run);
    }

    private List<PickListItem> buildPickList(DeliveryRun run) {
        Map<Long, PickListItem> totals = new LinkedHashMap<>();
        for (DeliveryStop stop : run.getStops()) {
            for (OrderItem item : stop.getOrder().getItems()) {
                Long vid = item.getVariant().getId();
                PickListItem existing = totals.get(vid);
                if (existing == null) {
                    totals.put(vid, new PickListItem(
                            vid, item.getVariant().getSku(),
                            item.getProductNameSnapshot(), item.getQuantity()));
                } else {
                    totals.put(vid, new PickListItem(
                            vid, existing.sku(), existing.productName(),
                            existing.totalQty().add(item.getQuantity())));
                }
            }
        }
        return new ArrayList<>(totals.values());
    }

    // --- 3. Assign Delivery Partner (Admin) ---
    @Transactional
    public DeliveryRunResponse assignPartner(Long runId, Long partnerId, Long actorId, CurrentUser user) {
        DeliveryRun run = findRun(runId);
        branchAccessService.assertCanAccessBranch(user, run.getBranch().getId());
        if (run.getStatus() != DeliveryRunStatus.PLANNED && run.getStatus() != DeliveryRunStatus.ASSIGNED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Partner can only be changed before the run is LOADED");
        }
        User partner = userRepo.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery partner not found"));
        List<Long> partnerBranches = jdbcTemplate.query(
                "SELECT dp.branch_id FROM delivery_partners dp " +
                "JOIN users u ON u.id = dp.user_id " +
                "JOIN user_roles ur ON ur.user_id = u.id " +
                "JOIN roles r ON r.id = ur.role_id " +
                "WHERE dp.user_id = ? AND dp.status = 'ACTIVE' " +
                "AND u.status = 'ACTIVE' AND u.user_type = 'DELIVERY' " +
                "AND r.code = 'DELIVERY_PARTNER'",
                (rs, rowNum) -> rs.getLong("branch_id"), partnerId);
        if (partnerBranches.isEmpty() || !partnerBranches.get(0).equals(run.getBranch().getId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN,
                    "Delivery partner must be active and assigned to the run's branch");
        }

        run.setDeliveryPartner(partner);
        run.setStatus(DeliveryRunStatus.ASSIGNED);
        for (DeliveryStop stop : run.getStops()) {
            stop.setStatus(DeliveryStopStatus.ASSIGNED);
            if (stop.getOrder().getStatus() == OrderStatus.SCHEDULED) {
                orderService.changeStatus(stop.getOrder().getId(), OrderStatus.ASSIGNED,
                        "Assigned to run " + run.getRunNo(), actorId);
            }
        }
        return toRunResponse(runRepo.save(run));
    }

    // --- 4. Dispatch / Load Vehicle (Admin) ---
    @Transactional
    public DeliveryRunResponse dispatchRun(Long runId, Long actorId, CurrentUser user) {
        DeliveryRun run = findRun(runId);
        branchAccessService.assertCanAccessBranch(user, run.getBranch().getId());
        if (run.getStatus() != DeliveryRunStatus.ASSIGNED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Run must be ASSIGNED before dispatch");
        }
        for (DeliveryStop stop : run.getStops()) {
            for (OrderItem item : stop.getOrder().getItems()) {
                inventoryService.dispatchOrderItem(item.getId(), run.getId(), actorId);
            }
        }
        run.setStatus(DeliveryRunStatus.LOADED);
        return toRunResponse(runRepo.save(run));
    }

    // --- 5. Partner Starts Run & Executes Stops ---
    @Transactional
    public DeliveryRunResponse startRun(Long runId, Long partnerId) {
        DeliveryRun run = findRunForUpdate(runId);
        ensurePartnerOwnsRun(run, partnerId);
        if (run.getStatus() != DeliveryRunStatus.LOADED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Run must be LOADED to start");
        }
        run.setStatus(DeliveryRunStatus.IN_PROGRESS);
        run.setStartedAt(Instant.now());
        return toRunResponse(runRepo.save(run));
    }

    @Transactional
    public DeliveryStopResponse startStop(Long stopId, Long partnerId) {
        DeliveryStop stop = findStopForUpdate(stopId);
        ensurePartnerOwnsRun(stop.getRun(), partnerId);
        if (stop.getRun().getStatus() != DeliveryRunStatus.IN_PROGRESS
                || (stop.getStatus() != DeliveryStopStatus.ASSIGNED && stop.getStatus() != DeliveryStopStatus.SCHEDULED)) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Stop can only start on an active run and before delivery");
        }

        stop.setStatus(DeliveryStopStatus.OUT_FOR_DELIVERY);
        stop.setArrivedAt(Instant.now());
        if (stop.getProofType() == ProofType.OTP) {
            String rawOtp = String.format("%04d", random.nextInt(10_000));
            stop.setOtpHash(sha256(rawOtp));
            stop.setOtpExpiresAt(Instant.now().plus(30, ChronoUnit.MINUTES));
            stop.setOtpAttempts(0);
            log.info("[MOCK SMS] Delivery OTP for order {}: {}", stop.getOrder().getOrderNo(), rawOtp);
        }
        orderService.changeStatus(stop.getOrder().getId(), OrderStatus.OUT_FOR_DELIVERY,
                "Out for delivery", partnerId);
        return toStopResponse(stopRepo.save(stop));
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public DeliveryStopResponse completeStop(Long stopId, CompleteStopRequest req, Long partnerId) {
        DeliveryStop stop = findStopForUpdate(stopId);
        ensurePartnerOwnsRun(stop.getRun(), partnerId);

        if (stop.getStatus() != DeliveryStopStatus.OUT_FOR_DELIVERY) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Start the stop before completing it");
        }
        if (stop.getProofType() == ProofType.PHOTO || stop.getProofType() == ProofType.SIGNATURE) {
            boolean proofExists = proofRepo.findByStopIdOrderByCapturedAtDesc(stopId).stream()
                    .anyMatch(proof -> proof.getProofType() == stop.getProofType());
            if (!proofExists) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                        "Required delivery photo or signature proof must be submitted before completion");
            }
        }
        if (stop.getProofType() == ProofType.OTP) {
            if (req.otp() == null || stop.getOtpHash() == null
                    || stop.getOtpAttempts() >= MAX_OTP_ATTEMPTS
                    || (stop.getOtpExpiresAt() != null && stop.getOtpExpiresAt().isBefore(Instant.now()))
                    || !stop.getOtpHash().equals(sha256(req.otp()))) {
                stop.setOtpAttempts(stop.getOtpAttempts() + 1);
                stopRepo.save(stop);
                throw new BusinessException(ErrorCode.INVALID_OTP, "Invalid or expired delivery OTP");
            }
        }

        Order order = stop.getOrder();
        for (OrderItem item : order.getItems()) {
            item.setDeliveredQty(item.getQuantity());
            inventoryOperationsService.completeDelivery(order.getBranch().getId(), item.getId(), partnerId);
        }

        stop.setStatus(DeliveryStopStatus.DELIVERED);
        stop.setDeliveredAt(Instant.now());
        stop.setDeliveryLat(req.latitude());
        stop.setDeliveryLng(req.longitude());
        stopRepo.save(stop);

        orderService.changeStatus(order.getId(), OrderStatus.DELIVERED, "Delivered with OTP", partnerId);
        ledgerService.chargeOrderDelivery(order, partnerId);
        updateRunCompletion(stop.getRun());
        return toStopResponse(stop);
    }

    @Transactional
    public DeliveryStopResponse failStop(Long stopId, FailStopRequest req, Long partnerId) {
        DeliveryStop stop = findStopForUpdate(stopId);
        ensurePartnerOwnsRun(stop.getRun(), partnerId);
        if (stop.getStatus() != DeliveryStopStatus.OUT_FOR_DELIVERY) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Start the stop before marking it failed");
        }

        FailureReason reason = reasonRepo.findById(req.failureReasonId())
                .orElseThrow(() -> new ResourceNotFoundException("Failure reason not found"));
        if (reason.getStatus() != ActiveStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Selected failure reason is inactive");
        }

        stop.setStatus(DeliveryStopStatus.FAILED);
        stop.setFailureReason(reason);
        stop.setFailureNote(req.note());
        stop.setDeliveryLat(req.latitude());
        stop.setDeliveryLng(req.longitude());
        stopRepo.save(stop);

        for (OrderItem item : stop.getOrder().getItems()) {
            inventoryOperationsService.recordFailedDeliveryReturn(
                    stop.getRun().getBranch().getId(), item.getId(), partnerId, reason.getLabel());
        }
        orderService.changeStatus(stop.getOrder().getId(), OrderStatus.FAILED, reason.getLabel(), partnerId);
        updateRunCompletion(stop.getRun());
        return toStopResponse(stop);
    }



    @Transactional
    public com.example.dairy_backend.billing.dto.BillingDtos.PaymentResponse collectCash(
            Long stopId, CashCollectionRequest req, Long partnerId) {
        DeliveryStop stop = findStopForUpdate(stopId);
        ensurePartnerOwnsRun(stop.getRun(), partnerId);
        Order order = stop.getOrder();
        if (stop.getStatus() != DeliveryStopStatus.DELIVERED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Cash can be collected only after the stop is delivered");
        }
        if (order.getPaymentMode() != com.example.dairy_backend.order.entity.PaymentMode.COD) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Cash collection is allowed only for cash-on-delivery orders");
        }
        if (req.amount().compareTo(order.getTotalAmount()) != 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Collected cash must equal the COD order total");
        }
        // Keep the payment request idempotent so a retry after a network timeout
        // returns the original payment instead of reporting a false failure.
        com.example.dairy_backend.billing.dto.BillingDtos.PaymentResponse payment =
                ledgerService.recordPayment(new com.example.dairy_backend.billing.dto.BillingDtos.ManualPaymentRequest(
                        order.getCustomer().getUserId(), order.getId(), null,
                        com.example.dairy_backend.billing.entity.PaymentPurpose.ORDER,
                        com.example.dairy_backend.billing.entity.PaymentMethod.CASH,
                        com.example.dairy_backend.billing.entity.PaymentChannel.COLLECTED_BY_PARTNER,
                        req.amount(), "DELIVERY_STOP_CASH_" + stopId), partnerId);
        order.setPaymentStatus(PaymentStatus.PAID);
        return payment;
    }

    @Transactional
    public Long recordProof(Long stopId, RecordProofRequest req, Long partnerId) {
        DeliveryStop stop = findStopForUpdate(stopId);
        ensurePartnerOwnsRun(stop.getRun(), partnerId);
        if (stop.getStatus() != DeliveryStopStatus.OUT_FOR_DELIVERY) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Proof can only be submitted for a stop OUT_FOR_DELIVERY");
        }
        if (req.proofType() == ProofType.OTP || req.proofType() == ProofType.NONE) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Use the OTP completion flow for OTP proof; PHOTO or SIGNATURE is required here");
        }
        String fileUrl = req.fileUrl() == null ? "" : req.fileUrl().trim();
        if (!fileUrl.startsWith("https://") || fileUrl.length() > 2000) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Proof file URL must be a valid HTTPS storage URL");
        }
        if (stop.getProofType() != req.proofType()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Submitted proof type does not match the stop's configured proof type");
        }
        DeliveryProof proof = new DeliveryProof();
        proof.setStop(stop);
        proof.setProofType(req.proofType());
        proof.setFileUrl(fileUrl);
        proof.setCapturedLat(req.latitude());
        proof.setCapturedLng(req.longitude());
        proof.setCapturedAt(Instant.now());
        return proofRepo.save(proof).getId();
    }

    // --- 6. End-of-Day Reconcile & Close (Admin) ---
    @Transactional
    public DeliveryRunResponse closeRun(Long runId, CloseRunRequest req, CurrentUser user) {
        DeliveryRun run = findRunForUpdate(runId);
        branchAccessService.assertCanAccessBranch(user, run.getBranch().getId());
        if (run.getStatus() != DeliveryRunStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "The run must be COMPLETED (all stops delivered, failed or cancelled) before it can be closed");
        }
        if (req.cashDeposited().signum() < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Cash deposited cannot be negative");
        }
        boolean hasOpenStops = run.getStops().stream().anyMatch(stop ->
                stop.getStatus() != DeliveryStopStatus.DELIVERED && stop.getStatus() != DeliveryStopStatus.FAILED
                        && stop.getStatus() != DeliveryStopStatus.CANCELLED);
        if (hasOpenStops) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "All stops must be delivered or failed before closing the run");
        }
        BigDecimal expectedCash = BigDecimal.ZERO;
        for (DeliveryStop stop : run.getStops()) {
            if (stop.getStatus() == DeliveryStopStatus.DELIVERED
                    && stop.getOrder().getPaymentMode() == com.example.dairy_backend.order.entity.PaymentMode.COD) {
                if (!ledgerService.hasDeliveryCashCollection(stop.getId())) {
                    throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                            "Record COD cash collection for every delivered COD stop before closing the run");
                }
                expectedCash = expectedCash.add(stop.getOrder().getTotalAmount());
            }
        }
        run.setCashExpected(expectedCash);
        run.setCashDeposited(req.cashDeposited());
        run.setCompletedAt(Instant.now());
        run.setClosedAt(Instant.now());
        run.setStatus(DeliveryRunStatus.CLOSED);
        return toRunResponse(runRepo.save(run));
    }

    private void updateRunCompletion(DeliveryRun run) {
        synchronizeRunCompletion(run);
    }

    // Also repairs runs completed before the automatic-completion fix was deployed.
    // This is called when the partner opens today's runs or assignments.
    private void synchronizeRunCompletion(DeliveryRun run) {
        if (run.getStatus() != DeliveryRunStatus.IN_PROGRESS) {
            return;
        }
        stopRepo.flush();
        long openStops = stopRepo.countByRunIdAndStatusNotIn(run.getId(),
                List.of(DeliveryStopStatus.DELIVERED, DeliveryStopStatus.FAILED, DeliveryStopStatus.CANCELLED));
        if (openStops == 0) {
            run.setStatus(DeliveryRunStatus.COMPLETED);
            run.setCompletedAt(Instant.now());
            runRepo.saveAndFlush(run);
            log.info("Delivery run {} repaired to COMPLETED while loading partner runs", run.getRunNo());
        }
    }

    // --- Helpers ---
    private DeliveryRun findRun(Long id) {
        return runRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Delivery run not found"));
    }

    private DeliveryRun findRunForUpdate(Long id) {
        return runRepo.findForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Delivery run not found"));
    }

    private DeliveryStop findStopForUpdate(Long id) {
        return stopRepo.findForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Delivery stop not found"));
    }

    private DeliveryStop findStop(Long id) {
        return stopRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Delivery stop not found"));
    }

    private void ensurePartnerOwnsRun(DeliveryRun run, Long partnerId) {
        if (run.getDeliveryPartner() == null || !run.getDeliveryPartner().getId().equals(partnerId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "This delivery run is not assigned to you");
        }
    }

    private String sha256(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private DeliveryStopResponse toStopResponse(DeliveryStop s) {
        return new DeliveryStopResponse(
                s.getId(), s.getRun().getId(), s.getOrder().getId(), s.getOrder().getOrderNo(),
                s.getSequenceNo(), s.getStatus(), s.getProofType(),
                s.getOrder().getAddressSnapshot(),
                new DeliveryAddressResponse(
                        s.getOrder().getAddress().getLabel(),
                        s.getOrder().getAddress().getLine1(),
                        s.getOrder().getAddress().getLine2(),
                        s.getOrder().getAddress().getLandmark(),
                        s.getOrder().getAddress().getCity(),
                        s.getOrder().getAddress().getPincode(),
                        s.getOrder().getAddress().getContactName(),
                        s.getOrder().getAddress().getContactPhone()
                ),
                s.getOrder().getTotalAmount(),
                s.getOrder().getPaymentMode().name(), s.getOrder().getPaymentStatus().name(),
                s.getOrder().getSubtotal(), s.getOrder().getTaxAmount(), s.getOrder().getDeliveryFee(),
                s.getOrder().getDiscount(),
                s.getOrder().getItems().stream().map(item -> new com.example.dairy_backend.order.dto.OrderDtos.OrderItemResponse(
                        item.getId(), item.getVariant().getId(), item.getProductNameSnapshot(), item.getQuantity(),
                        item.getUnitPrice(), item.getTaxPercent(), item.getLineTotal(), item.getDeliveredQty()
                )).toList(), s.getDeliveredAt(),
                s.getFailureReason() != null ? s.getFailureReason().getId() : null,
                s.getFailureNote()
        );
    }

    private DeliveryRunResponse toRunResponse(DeliveryRun r) {
        return new DeliveryRunResponse(
                r.getId(), r.getRunNo(), r.getBranch().getId(), r.getDeliveryArea().getId(),
                r.getDeliveryDate(), r.getSlot().getId(),
                r.getDeliveryPartner() != null ? r.getDeliveryPartner().getId() : null,
                r.getStatus(), r.getCashExpected(), r.getCashDeposited(),
                r.getCashDeposited().subtract(r.getCashExpected()), r.getStartedAt(), r.getCompletedAt(), r.getClosedAt(),
                r.getStops().stream().map(this::toStopResponse).toList()
        );
    }
}