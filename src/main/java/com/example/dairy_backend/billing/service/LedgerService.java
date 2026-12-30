package com.example.dairy_backend.billing.service;

import com.example.dairy_backend.billing.dto.BillingDtos.*;
import com.example.dairy_backend.billing.entity.*;
import com.example.dairy_backend.billing.repository.*;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.common.exception.ResourceNotFoundException;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.customer.entity.Customer;
import com.example.dairy_backend.customer.service.CustomerService;
import com.example.dairy_backend.order.entity.Order;
import com.example.dairy_backend.order.entity.OrderStatus;
import com.example.dairy_backend.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LedgerService {

    private final CustomerLedgerEntryRepository ledgerRepo;
    private final PaymentRepository paymentRepo;
    private final RefundRepository refundRepo;
    private final InvoiceRepository invoiceRepo;
    private final OrderRepository orderRepo;
    private final CustomerService customerService;
    private final BranchAccessService branchAccessService;

    // --- Balance & Ledger Reads ---
    @Transactional(readOnly = true)
    public WalletSummaryResponse getWalletSummary(Long customerId) {
        BigDecimal balance = ledgerRepo.getBalance(customerId);
        BigDecimal dues = balance.compareTo(BigDecimal.ZERO) > 0 ? balance : BigDecimal.ZERO;
        BigDecimal credit = balance.compareTo(BigDecimal.ZERO) < 0 ? balance.abs() : BigDecimal.ZERO;
        return new WalletSummaryResponse(customerId, balance, dues, credit);
    }

    @Transactional(readOnly = true)
    public List<LedgerEntryResponse> getLedger(Long customerId) {
        return ledgerRepo.findByCustomerUserIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toLedgerResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPayments(Long customerId) {
        List<Payment> list = customerId != null
                ? paymentRepo.findByCustomerUserIdOrderByCreatedAtDesc(customerId)
                : paymentRepo.findAll();
        return list.stream().map(this::toPaymentResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getInvoices(Long customerId) {
        List<Invoice> list = customerId != null
                ? invoiceRepo.findByCustomerUserIdOrderByPeriodFromDesc(customerId)
                : invoiceRepo.findAll();
        return list.stream().map(this::toInvoiceResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByBranch(Long branchId) {
        return paymentRepo.findAll().stream()
                .filter(p -> p.getCustomer().getBranch().getId().equals(branchId))
                .map(this::toPaymentResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getInvoicesByBranch(Long branchId) {
        return invoiceRepo.findAll().stream()
                .filter(i -> i.getCustomer().getBranch().getId().equals(branchId))
                .map(this::toInvoiceResponse).toList();
    }

    @Transactional
    public PaymentResponse recordPaymentForAdmin(ManualPaymentRequest req, Long actorId, CurrentUser user) {
        Customer customer = customerService.findCustomer(req.customerId());
        branchAccessService.assertCanAccessBranch(user, customer.getBranch().getId());
        return recordPayment(req, actorId);
    }

    @Transactional
    public RefundResponse createRefundForAdmin(Long paymentId, RefundRequest req, Long actorId, CurrentUser user) {
        Payment payment = paymentRepo.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        branchAccessService.assertCanAccessBranch(user, payment.getCustomer().getBranch().getId());
        return createRefund(paymentId, req, actorId);
    }

    @Transactional
    public LedgerEntryResponse addAdjustmentForAdmin(AdjustmentRequest req, Long actorId, CurrentUser user) {
        Customer customer = customerService.findCustomer(req.customerId());
        branchAccessService.assertCanAccessBranch(user, customer.getBranch().getId());
        return addAdjustment(req, actorId);
    }

    @Transactional
    public InvoiceResponse generateInvoiceForAdmin(GenerateInvoiceRequest req, Long actorId, CurrentUser user) {
        Customer customer = customerService.findCustomer(req.customerId());
        branchAccessService.assertCanAccessBranch(user, customer.getBranch().getId());
        return generateInvoice(req, actorId);
    }

    @Transactional(readOnly = true)
    public boolean hasDeliveryCashCollection(Long stopId) {
        return paymentRepo.findByIdempotencyKey("DELIVERY_STOP_CASH_" + stopId).isPresent();
    }

    // --- Called on Delivery Completion: writes positive CHARGE entry ---
    @Transactional
    public void chargeOrderDelivery(Order order, Long actorId) {
        writeEntry(order.getCustomer(), LedgerEntryType.CHARGE, order.getTotalAmount(),
                "ORDER", order.getId(), "Delivered order " + order.getOrderNo(), actorId);
    }

    // --- Record Payment / Wallet Top-up (Idempotent) ---
    @Transactional
    public PaymentResponse recordPayment(ManualPaymentRequest req, Long actorId) {
        if (req.idempotencyKey() != null && !req.idempotencyKey().isBlank()) {
            var existing = paymentRepo.findByIdempotencyKey(req.idempotencyKey());
            if (existing.isPresent()) {
                Payment prior = existing.get();
                boolean sameRequest = prior.getCustomer().getUserId().equals(req.customerId())
                        && prior.getAmount().compareTo(req.amount()) == 0
                        && prior.getPurpose() == req.purpose()
                        && prior.getMethod() == req.method()
                        && prior.getChannel() == req.channel()
                        && java.util.Objects.equals(prior.getOrderId(), req.orderId())
                        && java.util.Objects.equals(prior.getInvoiceId(), req.invoiceId());
                if (!sameRequest) {
                    throw new BusinessException(ErrorCode.CONFLICT,
                            "Idempotency key was already used for a different payment request");
                }
                return toPaymentResponse(prior);
            }
        }

        Customer customer = customerService.findCustomer(req.customerId());
        Payment p = new Payment();
        p.setPaymentNo("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        p.setCustomer(customer);
        p.setOrderId(req.orderId());
        p.setInvoiceId(req.invoiceId());
        p.setPurpose(req.purpose());
        p.setMethod(req.method());
        p.setChannel(req.channel());
        p.setAmount(req.amount());
        p.setStatus(PaymentTxnStatus.SUCCESS);
        p.setCollectedBy(actorId);
        p.setCollectedAt(Instant.now());
        p.setIdempotencyKey(req.idempotencyKey());
        p.setCreatedBy(actorId);
        p = paymentRepo.save(p);

        // Negative ledger entry because customer paid or topped up wallet
        LedgerEntryType entryType = req.purpose() == PaymentPurpose.WALLET_TOPUP
                ? LedgerEntryType.WALLET_TOPUP
                : LedgerEntryType.PAYMENT;
        writeEntry(customer, entryType, req.amount().negate(),
                "PAYMENT", p.getId(), req.purpose() + " payment " + p.getPaymentNo(), actorId);

        return toPaymentResponse(p);
    }

    // --- Refund ---
    @Transactional
    public RefundResponse createRefund(Long paymentId, RefundRequest req, Long actorId) {
        Payment p = paymentRepo.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (p.getStatus() != PaymentTxnStatus.SUCCESS
                && p.getStatus() != PaymentTxnStatus.PARTIALLY_REFUNDED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only successful or partially refunded payments can be refunded");
        }
        BigDecimal alreadyRefunded = refundRepo.findByPaymentId(paymentId).stream()
                .filter(r -> "SUCCESS".equals(r.getStatus()))
                .map(Refund::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalAfterRefund = alreadyRefunded.add(req.amount());
        if (totalAfterRefund.compareTo(p.getAmount()) > 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Cumulative refunds cannot exceed the original payment amount");
        }

        Refund r = new Refund();
        r.setRefundNo("REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        r.setPayment(p);
        r.setAmount(req.amount());
        r.setReason(req.reason());
        r.setStatus("SUCCESS");
        r.setCreatedBy(actorId);
        r = refundRepo.save(r);

        p.setStatus(totalAfterRefund.compareTo(p.getAmount()) == 0
                ? PaymentTxnStatus.REFUNDED
                : PaymentTxnStatus.PARTIALLY_REFUNDED);
        paymentRepo.save(p);

        writeEntry(p.getCustomer(), LedgerEntryType.REFUND, req.amount().negate(),
                "REFUND", r.getId(), "Refund: " + req.reason(), actorId);

        return new RefundResponse(r.getId(), r.getRefundNo(), p.getId(),
                r.getAmount(), r.getReason(), r.getStatus(), r.getCreatedAt());
    }

    // --- Manual Admin Adjustment (append-only) ---
    @Transactional
    public LedgerEntryResponse addAdjustment(AdjustmentRequest req, Long actorId) {
        Customer customer = customerService.findCustomer(req.customerId());
        CustomerLedgerEntry entry = writeEntry(
                customer, LedgerEntryType.ADJUSTMENT, req.amount(),
                "ADJUSTMENT", null, req.description(), actorId
        );
        return toLedgerResponse(entry);
    }

    // --- Generate Monthly Invoice from Delivered Orders ---
    @Transactional
    public InvoiceResponse generateInvoice(GenerateInvoiceRequest req, Long actorId) {
        if (req.periodFrom().isAfter(req.periodTo())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Invoice period start must be on or before period end");
        }
        Customer customer = customerService.findCustomer(req.customerId());
        if (invoiceRepo.existsByCustomerUserIdAndPeriodFromAndPeriodToAndStatusNot(
                req.customerId(), req.periodFrom(), req.periodTo(), InvoiceStatus.VOID)) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "An invoice already exists for this customer and billing period");
        }
        List<Order> delivered = orderRepo
                .findByCustomerUserIdOrderByDeliveryDateDescIdDesc(req.customerId()).stream()
                .filter(o -> o.getStatus() == OrderStatus.DELIVERED)
                .filter(o -> !o.getDeliveryDate().isBefore(req.periodFrom())
                        && !o.getDeliveryDate().isAfter(req.periodTo()))
                .toList();

        Invoice inv = new Invoice();
        inv.setInvoiceNo("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        inv.setCustomer(customer);
        inv.setPeriodFrom(req.periodFrom());
        inv.setPeriodTo(req.periodTo());
        inv.setIssuedOn(LocalDate.now());
        inv.setDueDate(req.dueDate() != null ? req.dueDate() : LocalDate.now().plusDays(7));
        inv.setStatus(InvoiceStatus.ISSUED);
        inv.setCreatedBy(actorId);

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal taxTotal = BigDecimal.ZERO;

        for (Order o : delivered) {
            InvoiceItem item = new InvoiceItem();
            item.setInvoice(inv);
            item.setOrderId(o.getId());
            item.setDescription("Order " + o.getOrderNo() + " (" + o.getDeliveryDate() + ")");
            item.setQuantity(BigDecimal.ONE);
            item.setRate(o.getSubtotal());
            item.setTaxAmount(o.getTaxAmount());
            item.setLineTotal(o.getTotalAmount());
            inv.getItems().add(item);

            subtotal = subtotal.add(o.getSubtotal());
            taxTotal = taxTotal.add(o.getTaxAmount());
        }

        inv.setSubtotal(subtotal);
        inv.setTaxAmount(taxTotal);
        inv.setTotalAmount(subtotal.add(taxTotal));
        return toInvoiceResponse(invoiceRepo.save(inv));
    }

    // --- Internal Helper ---
    private CustomerLedgerEntry writeEntry(Customer customer, LedgerEntryType type, BigDecimal amount,
                                           String refType, Long refId, String desc, Long actorId) {
        CustomerLedgerEntry e = new CustomerLedgerEntry();
        e.setCustomer(customer);
        e.setEntryType(type);
        e.setAmount(amount);
        e.setReferenceType(refType);
        e.setReferenceId(refId);
        e.setDescription(desc);
        e.setCreatedBy(actorId);
        return ledgerRepo.save(e);
    }

    private LedgerEntryResponse toLedgerResponse(CustomerLedgerEntry e) {
        return new LedgerEntryResponse(e.getId(), e.getCustomer().getUserId(), e.getEntryType(),
                e.getAmount(), e.getReferenceType(), e.getReferenceId(), e.getDescription(), e.getCreatedAt());
    }

    private PaymentResponse toPaymentResponse(Payment p) {
        return new PaymentResponse(p.getId(), p.getPaymentNo(), p.getCustomer().getUserId(),
                p.getPurpose(), p.getMethod(), p.getChannel(), p.getAmount(), p.getStatus(), p.getCollectedAt());
    }

    private InvoiceResponse toInvoiceResponse(Invoice i) {
        return new InvoiceResponse(
                i.getId(), i.getInvoiceNo(), i.getCustomer().getUserId(),
                i.getPeriodFrom(), i.getPeriodTo(), i.getSubtotal(), i.getTaxAmount(),
                i.getTotalAmount(), i.getStatus(), i.getIssuedOn(), i.getDueDate(),
                i.getItems().stream()
                        .map(it -> new InvoiceItemResponse(it.getId(), it.getOrderId(),
                                it.getDescription(), it.getQuantity(), it.getRate(),
                                it.getTaxAmount(), it.getLineTotal()))
                        .toList()
        );
    }
}