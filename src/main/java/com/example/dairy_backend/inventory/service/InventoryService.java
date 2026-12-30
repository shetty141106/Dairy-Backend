package com.example.dairy_backend.inventory.service;

import com.example.dairy_backend.billing.service.LedgerService;
import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.branch.service.BranchService;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.inventory.dto.InventoryDtos.*;
import com.example.dairy_backend.inventory.entity.*;
import com.example.dairy_backend.inventory.repository.*;
import com.example.dairy_backend.product.entity.ProductVariant;
import com.example.dairy_backend.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final StockBalanceRepository balanceRepo;
    private final StockBatchRepository batchRepo;
    private final InventoryTransactionRepository txnRepo;
    private final StockReservationRepository reservationRepo;
    private final BranchService branchService;
    private final ProductService productService;


    // --- Admin Read Queries ---
    @Transactional(readOnly = true)
    public List<StockBalanceResponse> listStock(Long branchId) {
        List<StockBalance> list = branchId != null ? balanceRepo.findByBranchId(branchId) : balanceRepo.findAll();
        return list.stream().map(this::toBalanceResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<StockBalanceResponse> listLowStock(Long branchId) {
        return listStock(branchId).stream().filter(StockBalanceResponse::lowStock).toList();
    }

    @Transactional(readOnly = true)
    public List<StockBatchResponse> listExpiringBatches(Long branchId, int days) {
        LocalDate limit = LocalDate.now().plusDays(Math.max(days, 0));
        return batchRepo
                .findByBranchIdAndExpiryDateLessThanEqualAndQtyRemainingGreaterThanOrderByExpiryDateAsc(
                        branchId, limit, BigDecimal.ZERO)
                .stream().map(this::toBatchResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<InventoryTxnResponse> listTransactions(Long branchId, Long variantId) {
        List<InventoryTransaction> list = variantId != null
                ? txnRepo.findByBranchIdAndVariantIdOrderByCreatedAtDesc(branchId, variantId)
                : txnRepo.findByBranchIdOrderByCreatedAtDesc(branchId);
        return list.stream().map(this::toTxnResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> listActiveReservations(Long branchId) {
        return reservationRepo.findByBranchIdAndStatus(branchId, ReservationStatus.RESERVED)
                .stream().map(this::toReservationResponse).toList();
    }

    // --- Stock In: Opening Stock & Purchase Receipt ---
    @Transactional
    public StockBalanceResponse addOpeningStock(OpeningStockRequest req, Long actorId) {
        return addIncomingStock(
                req.branchId(), req.variantId(), req.quantity(),
                req.batchNo(), req.expiryDate(), null,
                InventoryTxnType.OPENING, "OPENING", null, "Opening stock entry", actorId
        );
    }

    @Transactional
    public StockBalanceResponse addIncomingStock(
            Long branchId, Long variantId, BigDecimal qty,
            String batchNo, LocalDate expiryDate, Long purchaseItemId,
            InventoryTxnType txnType, String refType, Long refId, String reason, Long actorId) {

        Branch branch = branchService.findBranch(branchId);
        ProductVariant variant = productService.findVariant(variantId);
        StockBalance balance = getOrCreateBalanceForUpdate(branch, variant);

        StockBatch batch = null;
        if (variant.getProduct().isTracksExpiry()) {
            batch = new StockBatch();
            batch.setBranch(branch);
            batch.setVariant(variant);
            batch.setBatchNo(batchNo != null && !batchNo.isBlank() ? batchNo : "B-" + LocalDate.now());
            batch.setReceivedOn(LocalDate.now());
            batch.setExpiryDate(expiryDate);
            batch.setQtyReceived(qty);
            batch.setQtyRemaining(qty);
            batch.setPurchaseItemId(purchaseItemId);
            batch.setCreatedBy(actorId);
            batch = batchRepo.save(batch);
        }

        balance.setAvailableQty(balance.getAvailableQty().add(qty));
        balanceRepo.save(balance);

        writeTxn(branch, variant, batch, txnType, qty, refType, refId, reason, actorId);
        return toBalanceResponse(balance);
    }

    // --- Adjustments & Wastage ---
    @Transactional
    public StockBalanceResponse adjustStock(AdjustmentRequest req, Long actorId) {
        if (req.type() != InventoryTxnType.ADJUSTMENT_IN && req.type() != InventoryTxnType.ADJUSTMENT_OUT) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Type must be ADJUSTMENT_IN or ADJUSTMENT_OUT");
        }
        Branch branch = branchService.findBranch(req.branchId());
        ProductVariant variant = productService.findVariant(req.variantId());
        StockBalance balance = getOrCreateBalanceForUpdate(branch, variant);

        if (req.type() == InventoryTxnType.ADJUSTMENT_IN) {
            balance.setAvailableQty(balance.getAvailableQty().add(req.quantity()));
        } else {
            if (balance.getAvailableQty().compareTo(req.quantity()) < 0) {
                throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK);
            }
            if (variant.getProduct().isTracksExpiry()) {
                deductFefoBatches(branch.getId(), variant.getId(), req.quantity());
            }
            balance.setAvailableQty(balance.getAvailableQty().subtract(req.quantity()));
        }
        balanceRepo.save(balance);

        writeTxn(branch, variant, null, req.type(), req.quantity(), "ADJUSTMENT", null, req.reason(), actorId);
        return toBalanceResponse(balance);
    }

    @Transactional
    public StockBalanceResponse recordWastage(WastageRequest req, Long actorId) {
        Branch branch = branchService.findBranch(req.branchId());
        ProductVariant variant = productService.findVariant(req.variantId());
        StockBalance balance = getOrCreateBalanceForUpdate(branch, variant);

        if (balance.getAvailableQty().compareTo(req.quantity()) < 0) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK, "Not enough available stock for wastage write-off");
        }

        StockBatch batch = null;
        if (req.batchId() != null) {
            batch = batchRepo.findById(req.batchId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Batch not found"));
            if (!batch.getBranch().getId().equals(branch.getId())
                    || !batch.getVariant().getId().equals(variant.getId())) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Batch does not belong to this branch and variant");
            }
            if (batch.getQtyRemaining().compareTo(req.quantity()) < 0) {
                throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK, "Not enough remaining qty in batch");
            }
            batch.setQtyRemaining(batch.getQtyRemaining().subtract(req.quantity()));
            batchRepo.save(batch);
        } else if (variant.getProduct().isTracksExpiry()) {
            deductFefoBatches(branch.getId(), variant.getId(), req.quantity());
        }

        balance.setAvailableQty(balance.getAvailableQty().subtract(req.quantity()));
        balanceRepo.save(balance);

        writeTxn(branch, variant, batch, InventoryTxnType.WASTAGE, req.quantity(), "WASTAGE", null, req.reason(), actorId);
        return toBalanceResponse(balance);
    }

    // --- Engine Methods Called by Orders & Delivery ---
    @Transactional
    public boolean reserveForOrderItem(Long branchId, Long variantId, Long orderItemId,
                                       BigDecimal qty, boolean allowShortage, Long actorId) {
        Branch branch = branchService.findBranch(branchId);
        ProductVariant variant = productService.findVariant(variantId);
        StockBalance balance = getOrCreateBalanceForUpdate(branch, variant);

        if (balance.getAvailableQty().compareTo(qty) < 0) {
            if (allowShortage) {
                return false; // Caller flags stock_shortage = true
            }
            throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK);
        }

        BigDecimal remaining = qty;
        if (variant.getProduct().isTracksExpiry()) {
            List<StockBatch> batches = batchRepo
                    .findByBranchIdAndVariantIdAndQtyRemainingGreaterThanOrderByExpiryDateAscIdAsc(
                            branchId, variantId, BigDecimal.ZERO);
            for (StockBatch batch : batches) {
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;
                BigDecimal take = batch.getQtyRemaining().min(remaining);
                batch.setQtyRemaining(batch.getQtyRemaining().subtract(take));
                batchRepo.save(batch);

                createReservation(orderItemId, branch, variant, batch, take);
                writeTxn(branch, variant, batch, InventoryTxnType.RESERVE, take, "ORDER_ITEM", orderItemId, null, actorId);
                remaining = remaining.subtract(take);
            }
        }

        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            createReservation(orderItemId, branch, variant, null, remaining);
            writeTxn(branch, variant, null, InventoryTxnType.RESERVE, remaining, "ORDER_ITEM", orderItemId, null, actorId);
        }

        balance.setAvailableQty(balance.getAvailableQty().subtract(qty));
        balance.setReservedQty(balance.getReservedQty().add(qty));
        balanceRepo.save(balance);
        return true;
    }

    @Transactional
    public void releaseOrderItem(Long orderItemId, String reason, Long actorId) {
        List<StockReservation> active = reservationRepo.lockByOrderItemId(orderItemId).stream()
                .filter(r -> r.getStatus() == ReservationStatus.RESERVED).toList();
        Instant now = Instant.now();

        for (StockReservation res : active) {
            StockBalance balance = getOrCreateBalanceForUpdate(res.getBranch(), res.getVariant());
            balance.setReservedQty(balance.getReservedQty().subtract(res.getQuantity()));
            balance.setAvailableQty(balance.getAvailableQty().add(res.getQuantity()));
            balanceRepo.save(balance);

            if (res.getBatch() != null) {
                StockBatch batch = res.getBatch();
                batch.setQtyRemaining(batch.getQtyRemaining().add(res.getQuantity()));
                batchRepo.save(batch);
            }

            res.setStatus(ReservationStatus.RELEASED);
            res.setReleasedAt(now);
            reservationRepo.save(res);

            writeTxn(res.getBranch(), res.getVariant(), res.getBatch(),
                    InventoryTxnType.RELEASE, res.getQuantity(), "ORDER_ITEM", orderItemId, reason, actorId);
        }
    }

    @Transactional
    public void dispatchOrderItem(Long orderItemId, Long runId, Long actorId) {
        List<StockReservation> active = reservationRepo.lockByOrderItemId(orderItemId).stream()
                .filter(r -> r.getStatus() == ReservationStatus.RESERVED).toList();

        for (StockReservation res : active) {
            StockBalance balance = getOrCreateBalanceForUpdate(res.getBranch(), res.getVariant());
            balance.setReservedQty(balance.getReservedQty().subtract(res.getQuantity()));
            balance.setDispatchedQty(balance.getDispatchedQty().add(res.getQuantity()));
            balanceRepo.save(balance);

            res.setStatus(ReservationStatus.DISPATCHED);
            reservationRepo.save(res);

            writeTxn(res.getBranch(), res.getVariant(), res.getBatch(),
                    InventoryTxnType.DISPATCH, res.getQuantity(), "DELIVERY_RUN", runId, null, actorId);
        }
    }

    // --- Internal Helpers ---
    private void deductFefoBatches(Long branchId, Long variantId, BigDecimal quantity) {
        BigDecimal remaining = quantity;
        List<StockBatch> batches = batchRepo
                .findByBranchIdAndVariantIdAndQtyRemainingGreaterThanOrderByExpiryDateAscIdAsc(
                        branchId, variantId, BigDecimal.ZERO);
        for (StockBatch candidate : batches) {
            if (remaining.signum() <= 0) break;
            BigDecimal take = candidate.getQtyRemaining().min(remaining);
            candidate.setQtyRemaining(candidate.getQtyRemaining().subtract(take));
            batchRepo.save(candidate);
            remaining = remaining.subtract(take);
        }
        if (remaining.signum() > 0) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK,
                    "Batch quantities do not reconcile with available stock");
        }
    }

    private StockBalance getOrCreateBalanceForUpdate(Branch branch, ProductVariant variant) {
        return balanceRepo.findForUpdate(branch.getId(), variant.getId())
                .orElseGet(() -> {
                    StockBalance s = new StockBalance();
                    s.setBranch(branch);
                    s.setVariant(variant);
                    return balanceRepo.saveAndFlush(s);
                });
    }

    private void createReservation(Long orderItemId, Branch branch, ProductVariant variant,
                                   StockBatch batch, BigDecimal qty) {
        StockReservation r = new StockReservation();
        r.setOrderItemId(orderItemId);
        r.setBranch(branch);
        r.setVariant(variant);
        r.setBatch(batch);
        r.setQuantity(qty);
        r.setStatus(ReservationStatus.RESERVED);
        reservationRepo.save(r);
    }

    private void writeTxn(Branch branch, ProductVariant variant, StockBatch batch,
                          InventoryTxnType type, BigDecimal qty,
                          String refType, Long refId, String reason, Long actorId) {
        InventoryTransaction txn = new InventoryTransaction();
        txn.setBranch(branch);
        txn.setVariant(variant);
        txn.setBatch(batch);
        txn.setTxnType(type);
        txn.setQuantity(qty);
        txn.setReferenceType(refType);
        txn.setReferenceId(refId);
        txn.setReason(reason);
        txn.setCreatedBy(actorId);
        txnRepo.save(txn);
    }

    private StockBalanceResponse toBalanceResponse(StockBalance s) {
        BigDecimal threshold = s.getVariant().getLowStockThreshold();
        boolean low = s.getAvailableQty().compareTo(threshold) <= 0;
        return new StockBalanceResponse(
                s.getId(),
                s.getBranch().getId(),
                s.getVariant().getId(),
                s.getVariant().getSku(),
                s.getVariant().getProduct().getName() + " - " + s.getVariant().getPackSize(),
                s.getAvailableQty(),
                s.getReservedQty(),
                s.getDispatchedQty(),
                threshold,
                low
        );
    }

    private StockBatchResponse toBatchResponse(StockBatch b) {
        return new StockBatchResponse(
                b.getId(), b.getBranch().getId(), b.getVariant().getId(),
                b.getBatchNo(), b.getReceivedOn(), b.getExpiryDate(),
                b.getQtyReceived(), b.getQtyRemaining()
        );
    }

    private InventoryTxnResponse toTxnResponse(InventoryTransaction t) {
        return new InventoryTxnResponse(
                t.getId(), t.getBranch().getId(), t.getVariant().getId(),
                t.getBatch() != null ? t.getBatch().getId() : null,
                t.getTxnType(), t.getQuantity(), t.getReferenceType(),
                t.getReferenceId(), t.getReason(), t.getCreatedBy(), t.getCreatedAt()
        );
    }

    private ReservationResponse toReservationResponse(StockReservation r) {
        return new ReservationResponse(
                r.getId(), r.getOrderItemId(), r.getBranch().getId(),
                r.getVariant().getId(), r.getBatch() != null ? r.getBatch().getId() : null,
                r.getQuantity(), r.getStatus(), r.getCreatedAt()
        );
    }
}