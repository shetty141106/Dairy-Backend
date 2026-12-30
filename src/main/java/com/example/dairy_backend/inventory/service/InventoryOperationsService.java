package com.example.dairy_backend.inventory.service;

import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.branch.service.BranchService;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.inventory.dto.InventoryOperationDtos.*;
import com.example.dairy_backend.inventory.entity.*;
import com.example.dairy_backend.inventory.repository.*;
import com.example.dairy_backend.product.entity.ProductVariant;
import com.example.dairy_backend.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InventoryOperationsService {
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final StockBalanceRepository balanceRepo;
    private final StockBatchRepository batchRepo;
    private final InventoryTransactionRepository txnRepo;
    private final StockReservationRepository reservationRepo;
    private final StockTransferRepository transferRepo;
    private final StockTransferItemRepository transferItemRepo;
    private final InventoryReturnRepository returnRepo;
    private final BranchService branchService;
    private final ProductService productService;

    @Transactional
    public TransferResponse createTransfer(CreateTransferRequest req, Long actorId) {
        if (req.sourceBranchId().equals(req.destinationBranchId()))
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Source and destination branches must differ");
        if (req.items() == null || req.items().isEmpty())
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "At least one transfer item is required");
        Branch source = branchService.findBranch(req.sourceBranchId());
        Branch destination = branchService.findBranch(req.destinationBranchId());
        StockTransfer transfer = new StockTransfer();
        transfer.setTransferNo("TR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        transfer.setSourceBranch(source);
        transfer.setDestinationBranch(destination);
        transfer.setNotes(req.notes());
        transfer.setCreatedBy(actorId);
        transfer = transferRepo.save(transfer);

        for (TransferLineRequest line : req.items()) {
            ProductVariant variant = productService.findVariant(line.variantId());
            StockBalance balance = lockBalance(source, variant);
            if (balance.getAvailableQty().compareTo(line.quantity()) < 0)
                throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK, "Insufficient stock for variant " + variant.getId());

            BigDecimal remaining = line.quantity();
            if (variant.getProduct().isTracksExpiry()) {
                List<StockBatch> batches = batchRepo
                        .findByBranchIdAndVariantIdAndQtyRemainingGreaterThanOrderByExpiryDateAscIdAsc(
                                source.getId(), variant.getId(), ZERO);
                for (StockBatch batch : batches) {
                    if (remaining.signum() <= 0) break;
                    BigDecimal take = batch.getQtyRemaining().min(remaining);
                    batch.setQtyRemaining(batch.getQtyRemaining().subtract(take));
                    batchRepo.save(batch);
                    saveTransferItem(transfer, variant, batch, take);
                    remaining = remaining.subtract(take);
                }
                if (remaining.signum() > 0)
                    throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK, "Batch stock is lower than stock balance");
            } else {
                saveTransferItem(transfer, variant, null, remaining);
            }
            balance.setAvailableQty(balance.getAvailableQty().subtract(line.quantity()));
            balance.setReservedQty(balance.getReservedQty().add(line.quantity()));
            balanceRepo.save(balance);
        }
        return toTransferResponse(transfer);
    }

    @Transactional(readOnly = true)
    public TransferResponse getTransfer(Long transferId) {
        return toTransferResponse(transferRepo.findById(transferId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Stock transfer not found")));
    }

    @Transactional
    public TransferResponse dispatchTransfer(Long transferId, Long actorId) {
        StockTransfer transfer = getTransferForUpdate(transferId);
        requireStatus(transfer, StockTransferStatus.CREATED);
        for (StockTransferItem item : transferItemRepo.findByTransferId(transferId)) {
            StockBalance source = lockBalance(transfer.getSourceBranch(), item.getVariant());
            source.setReservedQty(source.getReservedQty().subtract(item.getQuantity()));
            source.setDispatchedQty(source.getDispatchedQty().add(item.getQuantity()));
            balanceRepo.save(source);
            writeTxn(transfer.getSourceBranch(), item.getVariant(), item.getSourceBatch(),
                    InventoryTxnType.TRANSFER_OUT, item.getQuantity(), "STOCK_TRANSFER", transferId,
                    "Inter-branch transfer dispatched", actorId);
        }
        transfer.setStatus(StockTransferStatus.IN_TRANSIT);
        return toTransferResponse(transferRepo.save(transfer));
    }

    @Transactional
    public TransferResponse receiveTransfer(Long transferId, Long actorId) {
        StockTransfer transfer = getTransferForUpdate(transferId);
        requireStatus(transfer, StockTransferStatus.IN_TRANSIT);
        for (StockTransferItem item : transferItemRepo.findByTransferId(transferId)) {
            StockBalance source;
            StockBalance destination;
            if (transfer.getSourceBranch().getId() < transfer.getDestinationBranch().getId()) {
                source = lockBalance(transfer.getSourceBranch(), item.getVariant());
                destination = lockBalance(transfer.getDestinationBranch(), item.getVariant());
            } else {
                destination = lockBalance(transfer.getDestinationBranch(), item.getVariant());
                source = lockBalance(transfer.getSourceBranch(), item.getVariant());
            }
            if (source.getDispatchedQty().compareTo(item.getQuantity()) < 0)
                throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Source dispatched balance is inconsistent");
            source.setDispatchedQty(source.getDispatchedQty().subtract(item.getQuantity()));
            balanceRepo.save(source);

            destination.setAvailableQty(destination.getAvailableQty().add(item.getQuantity()));
            balanceRepo.save(destination);

            StockBatch receivedBatch = null;
            if (item.getVariant().getProduct().isTracksExpiry()) {
                receivedBatch = new StockBatch();
                receivedBatch.setBranch(transfer.getDestinationBranch());
                receivedBatch.setVariant(item.getVariant());
                receivedBatch.setBatchNo(item.getBatchNo() != null ? item.getBatchNo() : "TR-" + transferId);
                receivedBatch.setReceivedOn(LocalDate.now());
                receivedBatch.setExpiryDate(item.getExpiryDate());
                receivedBatch.setQtyReceived(item.getQuantity());
                receivedBatch.setQtyRemaining(item.getQuantity());
                receivedBatch.setCreatedBy(actorId);
                receivedBatch = batchRepo.save(receivedBatch);
            }
            writeTxn(transfer.getDestinationBranch(), item.getVariant(), receivedBatch,
                    InventoryTxnType.TRANSFER_IN, item.getQuantity(), "STOCK_TRANSFER", transferId,
                    "Inter-branch transfer received", actorId);
        }
        transfer.setStatus(StockTransferStatus.RECEIVED);
        return toTransferResponse(transferRepo.save(transfer));
    }

    @Transactional
    public TransferResponse cancelTransfer(Long transferId, Long actorId) {
        StockTransfer transfer = getTransferForUpdate(transferId);
        requireStatus(transfer, StockTransferStatus.CREATED);
        for (StockTransferItem item : transferItemRepo.findByTransferId(transferId)) {
            StockBalance source = lockBalance(transfer.getSourceBranch(), item.getVariant());
            source.setReservedQty(source.getReservedQty().subtract(item.getQuantity()));
            source.setAvailableQty(source.getAvailableQty().add(item.getQuantity()));
            balanceRepo.save(source);
            if (item.getSourceBatch() != null) {
                StockBatch batch = item.getSourceBatch();
                batch.setQtyRemaining(batch.getQtyRemaining().add(item.getQuantity()));
                batchRepo.save(batch);
            }
            writeTxn(transfer.getSourceBranch(), item.getVariant(), item.getSourceBatch(),
                    InventoryTxnType.RELEASE, item.getQuantity(), "STOCK_TRANSFER", transferId,
                    "Stock transfer cancelled", actorId);
        }
        transfer.setStatus(StockTransferStatus.CANCELLED);
        return toTransferResponse(transferRepo.save(transfer));
    }

    @Transactional
    public void completeDelivery(Long branchId, Long orderItemId, Long actorId) {
        List<StockReservation> reservations = reservationRepo
                .lockByOrderItemIdAndStatus(orderItemId, ReservationStatus.DISPATCHED);
        if (reservations.isEmpty())
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "No dispatched stock found for this order item");
        for (StockReservation reservation : reservations) {
            if (!reservation.getBranch().getId().equals(branchId))
                throw new BusinessException(ErrorCode.FORBIDDEN, "Order item belongs to another branch");
            StockBalance balance = lockBalance(reservation.getBranch(), reservation.getVariant());
            if (balance.getDispatchedQty().compareTo(reservation.getQuantity()) < 0)
                throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Dispatched stock balance is inconsistent");
            balance.setDispatchedQty(balance.getDispatchedQty().subtract(reservation.getQuantity()));
            balanceRepo.save(balance);
            reservation.setStatus(ReservationStatus.DELIVERED);
            reservationRepo.save(reservation);
        }
    }

    @Transactional
    public ReturnResponse recordReturn(ReturnRequest req, Long actorId) {
        if (req.sellableQuantity().add(req.damagedQuantity()).compareTo(req.returnedQuantity()) != 0)
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Sellable + damaged quantity must equal returned quantity");
        if (returnRepo.findByOrderItemId(req.orderItemId()).isPresent())
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "A return is already recorded for this order item");

        List<StockReservation> reservations = reservationRepo
                .lockByOrderItemIdAndStatus(req.orderItemId(), ReservationStatus.DISPATCHED);
        BigDecimal dispatched = reservations.stream().map(StockReservation::getQuantity)
                .reduce(ZERO, BigDecimal::add);
        if (dispatched.compareTo(req.returnedQuantity()) != 0)
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Returned quantity must match dispatched quantity");
        for (StockReservation reservation : reservations) {
            if (!reservation.getBranch().getId().equals(req.branchId())
                    || !reservation.getVariant().getId().equals(req.variantId()))
                throw new BusinessException(ErrorCode.FORBIDDEN, "Return does not match the dispatched branch and product");
        }

        Branch branch = branchService.findBranch(req.branchId());
        ProductVariant variant = productService.findVariant(req.variantId());
        if (variant.getProduct().isTracksExpiry() && req.sellableQuantity().signum() > 0
                && (req.expiryDate() == null || req.expiryDate().isBefore(LocalDate.now()))) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "A valid future expiry date is required for sellable returned stock");
        }
        StockBalance balance = lockBalance(branch, variant);
        if (balance.getDispatchedQty().compareTo(req.returnedQuantity()) < 0)
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Dispatched balance is inconsistent");
        balance.setDispatchedQty(balance.getDispatchedQty().subtract(req.returnedQuantity()));
        balance.setAvailableQty(balance.getAvailableQty().add(req.sellableQuantity()));
        balanceRepo.save(balance);

        InventoryReturn returned = new InventoryReturn();
        returned.setOrderItemId(req.orderItemId());
        returned.setBranch(branch);
        returned.setVariant(variant);
        returned.setReturnedQty(req.returnedQuantity());
        returned.setSellableQty(req.sellableQuantity());
        returned.setDamagedQty(req.damagedQuantity());
        returned.setExpiryDate(req.expiryDate());
        returned.setReason(req.reason());
        returned.setCreatedBy(actorId);
        returned = returnRepo.save(returned);

        if (req.sellableQuantity().signum() > 0 && variant.getProduct().isTracksExpiry()) {
            StockBatch batch = new StockBatch();
            batch.setBranch(branch);
            batch.setVariant(variant);
            batch.setBatchNo("RETURN-" + returned.getId());
            batch.setReceivedOn(LocalDate.now());
            batch.setExpiryDate(req.expiryDate());
            batch.setQtyReceived(req.sellableQuantity());
            batch.setQtyRemaining(req.sellableQuantity());
            batch.setCreatedBy(actorId);
            batchRepo.save(batch);
        }
        for (StockReservation reservation : reservations) {
            reservation.setStatus(ReservationStatus.RETURNED);
            reservationRepo.save(reservation);
        }
        if (req.sellableQuantity().signum() > 0)
            writeTxn(branch, variant, null, InventoryTxnType.DELIVERY_RETURN, req.sellableQuantity(),
                    "INVENTORY_RETURN", returned.getId(), req.reason(), actorId);
        if (req.damagedQuantity().signum() > 0)
            writeTxn(branch, variant, null, InventoryTxnType.WASTAGE, req.damagedQuantity(),
                    "INVENTORY_RETURN", returned.getId(), "Damaged returned goods: " + req.reason(), actorId);
        return new ReturnResponse(returned.getId(), returned.getOrderItemId(), returned.getReturnedQty(),
                returned.getSellableQty(), returned.getDamagedQty());
    }


    @Transactional
    public ReturnResponse recordFailedDeliveryReturn(Long branchId, Long orderItemId, Long actorId, String reason) {
        List<StockReservation> reservations = reservationRepo
                .lockByOrderItemIdAndStatus(orderItemId, ReservationStatus.DISPATCHED);
        if (reservations.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "No dispatched stock exists for failed delivery item " + orderItemId);
        }
        StockReservation first = reservations.get(0);
        BigDecimal returned = ZERO;
        BigDecimal sellable = ZERO;
        BigDecimal damaged = ZERO;
        LocalDate earliestExpiry = null;
        for (StockReservation reservation : reservations) {
            if (!reservation.getBranch().getId().equals(branchId)
                    || !reservation.getVariant().getId().equals(first.getVariant().getId())) {
                throw new BusinessException(ErrorCode.FORBIDDEN,
                        "Failed delivery reservations do not match the delivery branch and variant");
            }
            returned = returned.add(reservation.getQuantity());
            if (!reservation.getVariant().getProduct().isTracksExpiry()) {
                sellable = sellable.add(reservation.getQuantity());
            } else if (reservation.getBatch() != null && reservation.getBatch().getExpiryDate() != null
                    && !reservation.getBatch().getExpiryDate().isBefore(LocalDate.now())) {
                sellable = sellable.add(reservation.getQuantity());
                if (earliestExpiry == null || reservation.getBatch().getExpiryDate().isBefore(earliestExpiry)) {
                    earliestExpiry = reservation.getBatch().getExpiryDate();
                }
            } else {
                damaged = damaged.add(reservation.getQuantity());
            }
        }
        return recordReturn(new ReturnRequest(branchId, first.getVariant().getId(), orderItemId,
                returned, sellable, damaged, earliestExpiry,
                reason == null || reason.isBlank() ? "Failed delivery return" : reason), actorId);
    }

    private void saveTransferItem(StockTransfer transfer, ProductVariant variant, StockBatch batch, BigDecimal qty) {
        StockTransferItem item = new StockTransferItem();
        item.setTransfer(transfer);
        item.setVariant(variant);
        item.setSourceBatch(batch);
        item.setBatchNo(batch != null ? batch.getBatchNo() : null);
        item.setExpiryDate(batch != null ? batch.getExpiryDate() : null);
        item.setQuantity(qty);
        transferItemRepo.save(item);
    }

    private StockBalance lockBalance(Branch branch, ProductVariant variant) {
        return balanceRepo.findForUpdate(branch.getId(), variant.getId()).orElseGet(() -> {
            StockBalance stock = new StockBalance();
            stock.setBranch(branch);
            stock.setVariant(variant);
            return balanceRepo.saveAndFlush(stock);
        });
    }

    private StockTransfer getTransferForUpdate(Long id) {
        return transferRepo.findForUpdate(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Stock transfer not found"));
    }

    private void requireStatus(StockTransfer transfer, StockTransferStatus expected) {
        if (transfer.getStatus() != expected)
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Transfer must be in " + expected + " status");
    }

    private void writeTxn(Branch branch, ProductVariant variant, StockBatch batch, InventoryTxnType type,
                          BigDecimal qty, String refType, Long refId, String reason, Long actorId) {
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

    private TransferResponse toTransferResponse(StockTransfer transfer) {
        return new TransferResponse(transfer.getId(), transfer.getTransferNo(),
                transfer.getSourceBranch().getId(), transfer.getDestinationBranch().getId(),
                transfer.getStatus().name(), transfer.getNotes());
    }
}