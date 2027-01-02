package com.example.dairy_backend.order.service;

import com.example.dairy_backend.branch.entity.DeliverySlot;
import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.branch.repository.DeliverySlotRepository;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.common.exception.ResourceNotFoundException;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.customer.entity.Customer;
import com.example.dairy_backend.customer.entity.CustomerAddress;
import com.example.dairy_backend.customer.entity.CustomerStatus;
import com.example.dairy_backend.customer.service.CustomerService;
import com.example.dairy_backend.inventory.service.InventoryService;
import com.example.dairy_backend.order.dto.OrderDtos.*;
import com.example.dairy_backend.order.entity.*;
import com.example.dairy_backend.order.repository.OrderRepository;
import com.example.dairy_backend.delivery.repository.DeliveryStopRepository;
import com.example.dairy_backend.delivery.entity.DeliveryStopStatus;
import com.example.dairy_backend.order.repository.OrderStatusHistoryRepository;
import com.example.dairy_backend.product.entity.ProductVariant;
import com.example.dairy_backend.product.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

    private final OrderRepository orderRepo;
    private final DeliveryStopRepository deliveryStopRepo;
    private final OrderStatusHistoryRepository historyRepo;
    private final DeliverySlotRepository slotRepo;
    private final CustomerService customerService;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final OrderStateMachine stateMachine;
    private final BranchAccessService branchAccessService;
    private final ObjectMapper objectMapper;

    // --- Customer Self Orders ---
    @Transactional
    public OrderResponse placeCustomerOrder(Long customerId, PlaceOrderRequest req) {
        return placeCustomerOrder(customerId, req, null);
    }

    @Transactional
    public OrderResponse placeCustomerOrder(Long customerId, PlaceOrderRequest req, String idempotencyKey) {
        String requestHash = null;
        if (idempotencyKey != null) {
            if (idempotencyKey.isBlank() || idempotencyKey.length() > 128) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                        "Idempotency-Key must contain 1 to 128 non-whitespace characters");
            }
            requestHash = hashOrderRequest(req);
            var existing = orderRepo.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                Order prior = existing.get();
                if (!prior.getCustomer().getUserId().equals(customerId)
                        || !Objects.equals(prior.getRequestHash(), requestHash)) {
                    throw new BusinessException(ErrorCode.CONFLICT,
                            "Idempotency-Key was already used for a different order request");
                }
                return toOrderResponse(prior);
            }
        }

        Customer customer = customerService.findCustomer(customerId);
        CustomerAddress address = customerService.findAddress(req.addressId(), customerId);
        ensureCustomerCanOrder(customer);
        DeliverySlot slot = findSlot(req.slotId());
        validateDeliverySelection(customer, address, slot);
        ensureBeforeCutoff(req.deliveryDate(), slot);

        return createOrderInternal(
                customer, address, slot, req.deliveryDate(),
                req.paymentMode() != null ? req.paymentMode() : PaymentMode.valueOf(customer.getBillingMode().name()),
                req.items(), OrderType.ONE_TIME, null, PlacedVia.APP, false, customerId,
                idempotencyKey, requestHash
        );
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listCustomerOrders(Long customerId) {
        return orderRepo.findByCustomerUserIdOrderByDeliveryDateDescIdDesc(customerId).stream()
                .map(this::toOrderResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getCustomerOrder(Long customerId, Long orderId) {
        Order order = orderRepo.findByIdAndCustomerUserId(orderId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        return toOrderResponse(order);
    }

    @Transactional
    public OrderResponse cancelCustomerOrder(Long customerId, Long orderId, String reason) {
        Order order = orderRepo.findByIdAndCustomerUserId(orderId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        ensureBeforeCutoff(order.getDeliveryDate(), order.getSlot());
        return cancelOrderInternal(order, reason, customerId);
    }

    // --- Admin Orders ---
    @Transactional
    public OrderResponse createAdminOrder(AdminCreateOrderRequest req, Long adminUserId, CurrentUser user) {
        Customer customer = customerService.findCustomer(req.customerId());
        branchAccessService.assertCanAccessBranch(user, customer.getBranch().getId());
        CustomerAddress address = customerService.findAddress(req.addressId(), req.customerId());
        DeliverySlot slot = findSlot(req.slotId());
        branchAccessService.assertCanAccessBranch(user, slot.getBranch().getId());
        ensureCustomerCanOrder(customer);
        validateDeliverySelection(customer, address, slot);
        if (!slot.getBranch().getId().equals(customer.getBranch().getId())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Delivery slot must belong to the customer's branch");
        }
        if (address.getDeliveryArea() != null
                && !address.getDeliveryArea().getBranch().getId().equals(customer.getBranch().getId())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Delivery area must belong to the customer's branch");
        }

        return createOrderInternal(
                customer, address, slot, req.deliveryDate(),
                req.paymentMode() != null ? req.paymentMode() : PaymentMode.valueOf(customer.getBillingMode().name()),
                req.items(), OrderType.ONE_TIME, null, PlacedVia.ADMIN, req.allowShortage(), adminUserId
        );
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listAdminOrders(Long branchId, CurrentUser user) {
        Long scopedBranchId = branchAccessService.resolveBranchId(user, branchId);
        List<Order> list = scopedBranchId != null
                ? orderRepo.findByBranchIdOrderByDeliveryDateDescIdDesc(scopedBranchId)
                : orderRepo.findAll();
        return list.stream().map(this::toOrderResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getAdminOrder(Long orderId, CurrentUser user) {
        Order order = findOrder(orderId);
        branchAccessService.assertCanAccessBranch(user, order.getBranch().getId());
        return toOrderResponse(order);
    }

    @Transactional
    public OrderResponse cancelAdminOrder(Long orderId, String reason, Long adminUserId, CurrentUser user) {
        Order order = findOrder(orderId);
        branchAccessService.assertCanAccessBranch(user, order.getBranch().getId());
        return cancelOrderInternal(order, reason, adminUserId);
    }

    @Transactional
    public OrderResponse changeAdminOrderStatus(Long orderId, OrderStatus nextStatus, String reason,
                                                Long actorId, CurrentUser user) {
        Order order = findOrder(orderId);
        branchAccessService.assertCanAccessBranch(user, order.getBranch().getId());
        return changeStatus(orderId, nextStatus, reason, actorId);
    }

    @Transactional(readOnly = true)
    public List<OrderHistoryResponse> getAdminOrderHistory(Long orderId, CurrentUser user) {
        Order order = findOrder(orderId);
        branchAccessService.assertCanAccessBranch(user, order.getBranch().getId());
        return getHistory(orderId);
    }

    @Transactional
    public OrderResponse createAdminOrder(AdminCreateOrderRequest req, Long adminUserId) {
        Customer customer = customerService.findCustomer(req.customerId());
        CustomerAddress address = customerService.findAddress(req.addressId(), req.customerId());
        DeliverySlot slot = findSlot(req.slotId());

        return createOrderInternal(
                customer, address, slot, req.deliveryDate(),
                req.paymentMode() != null ? req.paymentMode() : PaymentMode.valueOf(customer.getBillingMode().name()),
                req.items(), OrderType.ONE_TIME, null, PlacedVia.ADMIN, req.allowShortage(), adminUserId
        );
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listOrders(Long branchId) {
        List<Order> list = branchId != null
                ? orderRepo.findByBranchIdOrderByDeliveryDateDescIdDesc(branchId)
                : orderRepo.findAll();
        return list.stream().map(this::toOrderResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId) {
        return toOrderResponse(findOrder(orderId));
    }

    @Transactional
    public OrderResponse cancelAdminOrder(Long orderId, String reason, Long adminUserId) {
        return cancelOrderInternal(findOrder(orderId), reason, adminUserId);
    }

    @Transactional
    public OrderResponse changeStatus(Long orderId, OrderStatus nextStatus, String reason, Long actorId) {
        Order order = findOrder(orderId);
        OrderStatus oldStatus = order.getStatus();
        if (oldStatus == nextStatus) {
            return toOrderResponse(order);
        }
        stateMachine.validateTransition(oldStatus, nextStatus);

        order.setStatus(nextStatus);
        order.setUpdatedBy(actorId);
        orderRepo.save(order);

        recordHistory(order, oldStatus, nextStatus, reason, actorId);
        return toOrderResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderHistoryResponse> getHistory(Long orderId) {
        return historyRepo.findByOrderIdOrderByChangedAtAsc(orderId).stream()
                .map(h -> new OrderHistoryResponse(
                        h.getId(), h.getFromStatus(), h.getToStatus(),
                        h.getReason(), h.getChangedBy(), h.getChangedAt()))
                .toList();
    }

    // --- Reusable Internal Creation (also called by Step 9 Subscription Generator) ---
    @Transactional
    public OrderResponse createOrderInternal(
            Customer customer, CustomerAddress address, DeliverySlot slot,
            LocalDate deliveryDate, PaymentMode paymentMode,
            List<OrderItemRequest> itemReqs, OrderType orderType,
            Long subscriptionId, PlacedVia placedVia, boolean allowShortage, Long actorId) {
        return createOrderInternal(customer, address, slot, deliveryDate, paymentMode,
                itemReqs, orderType, subscriptionId, placedVia, allowShortage, actorId, null, null);
    }

    @Transactional
    public OrderResponse createOrderInternal(
            Customer customer, CustomerAddress address, DeliverySlot slot,
            LocalDate deliveryDate, PaymentMode paymentMode,
            List<OrderItemRequest> itemReqs, OrderType orderType,
            Long subscriptionId, PlacedVia placedVia, boolean allowShortage, Long actorId,
            String idempotencyKey, String requestHash) {

        ensureCustomerCanOrder(customer);
        validateDeliverySelection(customer, address, slot);

        Order order = new Order();
        order.setOrderNo(generateOrderNo(deliveryDate));
        order.setBranch(customer.getBranch());
        order.setCustomer(customer);
        order.setAddress(address);
        order.setAddressSnapshot(snapshotAddress(address));
        order.setOrderType(orderType);
        order.setSubscriptionId(subscriptionId);
        order.setDeliveryDate(deliveryDate);
        order.setSlot(slot);
        order.setStatus(OrderStatus.SCHEDULED);
        order.setPaymentStatus(PaymentStatus.UNPAID);
        order.setPaymentMode(paymentMode);
        order.setPlacedVia(placedVia);
        order.setCreatedBy(actorId);
        order.setIdempotencyKey(idempotencyKey);
        order.setRequestHash(requestHash);

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;

        for (OrderItemRequest ir : itemReqs) {
            ProductVariant v = productService.findVariant(ir.variantId());
            BigDecimal base = v.getSellingPrice().multiply(ir.quantity()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal tax = base.multiply(v.getTaxPercent())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setVariant(v);
            item.setProductNameSnapshot(v.getProduct().getName() + " - " + v.getPackSize());
            item.setQuantity(ir.quantity());
            item.setUnitPrice(v.getSellingPrice());
            item.setTaxPercent(v.getTaxPercent());
            item.setLineTotal(base.add(tax));
            order.getItems().add(item);

            subtotal = subtotal.add(base);
            totalTax = totalTax.add(tax);
        }

        order.setSubtotal(subtotal);
        order.setTaxAmount(totalTax);
        order.setTotalAmount(subtotal.add(totalTax).add(order.getDeliveryFee()).subtract(order.getDiscount()));
        order = orderRepo.saveAndFlush(order);

        boolean shortage = false;
        for (OrderItem item : order.getItems()) {
            boolean reserved = inventoryService.reserveForOrderItem(
                    order.getBranch().getId(), item.getVariant().getId(),
                    item.getId(), item.getQuantity(), allowShortage, actorId
            );
            if (!reserved) {
                shortage = true;
            }
        }
        if (shortage) {
            order.setStockShortage(true);
            orderRepo.save(order);
        }

        recordHistory(order, null, OrderStatus.SCHEDULED, "Order placed via " + placedVia, actorId);
        return toOrderResponse(order);
    }

    private String hashOrderRequest(PlaceOrderRequest req) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(objectMapper.writeValueAsBytes(req));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to fingerprint order request", ex);
        }
    }

    // --- Customer and delivery eligibility ---
    private void ensureCustomerCanOrder(Customer customer) {
        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Customer account is not active and cannot place orders");
        }
    }

    private void validateDeliverySelection(Customer customer, CustomerAddress address, DeliverySlot slot) {
        Long branchId = customer.getBranch().getId();
        if (!slot.getBranch().getId().equals(branchId)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Selected delivery slot does not serve the customer's branch");
        }
        if (slot.getStatus() != ActiveStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Selected delivery slot is inactive");
        }
        if (address.getDeliveryArea() == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Selected address is not assigned to a delivery area");
        }
        var area = address.getDeliveryArea();
        if (!area.getBranch().getId().equals(branchId)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Selected delivery area does not serve the customer's branch");
        }
        if (area.getStatus() != ActiveStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Selected delivery area is inactive");
        }
        boolean pincodeServed = area.getPincodes() != null
                && Arrays.stream(area.getPincodes()).anyMatch(pin -> pin.equals(address.getPincode()));
        if (!pincodeServed) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Customer address pincode is not covered by the selected delivery area");
        }
    }

    // --- Helpers ---
    public Order findOrder(Long id) {
        return orderRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    public void ensureBeforeCutoff(LocalDate deliveryDate, DeliverySlot slot) {
        LocalDate cutoffDate = deliveryDate.minusDays(slot.getCutoffDaysBefore());
        ZonedDateTime cutoffMoment = ZonedDateTime.of(cutoffDate, slot.getCutoffTime(), BUSINESS_ZONE);
        if (ZonedDateTime.now(BUSINESS_ZONE).isAfter(cutoffMoment)) {
            throw new BusinessException(ErrorCode.ORDER_CUTOFF_PASSED);
        }
    }

    private OrderResponse cancelOrderInternal(Order order, String reason, Long actorId) {
        OrderStatus oldStatus = order.getStatus();
        stateMachine.validateTransition(oldStatus, OrderStatus.CANCELLED);

        for (OrderItem item : order.getItems()) {
            inventoryService.releaseOrderItem(item.getId(), "Order cancelled: " + order.getOrderNo(), actorId);
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelReason(reason);
        order.setCancelledBy(actorId);
        orderRepo.save(order);

        // A planned run may already contain this order. Keep the audit record,
        // but make the stop terminal so it cannot be delivered or block run closure.
        deliveryStopRepo.findByOrderId(order.getId()).ifPresent(stop -> {
            if (stop.getStatus() == DeliveryStopStatus.SCHEDULED
                    || stop.getStatus() == DeliveryStopStatus.ASSIGNED) {
                stop.setStatus(DeliveryStopStatus.CANCELLED);
                stop.setOtpHash(null);
                stop.setOtpExpiresAt(null);
            }
        });

        recordHistory(order, oldStatus, OrderStatus.CANCELLED, reason, actorId);
        return toOrderResponse(order);
    }

    private void recordHistory(Order order, OrderStatus from, OrderStatus to, String reason, Long actorId) {
        OrderStatusHistory h = new OrderStatusHistory();
        h.setOrder(order);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setReason(reason);
        h.setChangedBy(actorId);
        historyRepo.save(h);
    }

    private DeliverySlot findSlot(Long slotId) {
        return slotRepo.findById(slotId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery slot not found"));
    }

    private String generateOrderNo(LocalDate date) {
        String day = date.format(DateTimeFormatter.BASIC_ISO_DATE);
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "ORD-" + day + "-" + suffix;
    }

    private String snapshotAddress(CustomerAddress a) {
        try {
            Map<String, Object> snap = new LinkedHashMap<>();
            snap.put("label", a.getLabel());
            snap.put("line1", a.getLine1());
            snap.put("line2", a.getLine2());
            snap.put("landmark", a.getLandmark());
            snap.put("city", a.getCity());
            snap.put("pincode", a.getPincode());
            snap.put("contactName", a.getContactName());
            snap.put("contactPhone", a.getContactPhone());
            return objectMapper.writeValueAsString(snap);
        } catch (Exception e) {
            return "{}";
        }
    }

    public OrderResponse toOrderResponse(Order o) {
        List<OrderItemResponse> itemDtos = o.getItems().stream()
                .map(i -> new OrderItemResponse(
                        i.getId(), i.getVariant().getId(), i.getProductNameSnapshot(),
                        i.getQuantity(), i.getUnitPrice(), i.getTaxPercent(),
                        i.getLineTotal(), i.getDeliveredQty()))
                .toList();
        return new OrderResponse(
                o.getId(), o.getOrderNo(), o.getBranch().getId(), o.getCustomer().getUserId(),
                o.getAddress().getId(), o.getAddressSnapshot(), o.getOrderType(),
                o.getSubscriptionId(), o.getDeliveryDate(), o.getSlot().getId(),
                o.getStatus(), o.getPaymentStatus(), o.getPaymentMode(),
                o.getSubtotal(), o.getTaxAmount(), o.getDeliveryFee(), o.getDiscount(),
                o.getTotalAmount(), o.isStockShortage(), o.getPlacedVia(), o.getVersion(), itemDtos
        );
    }
}