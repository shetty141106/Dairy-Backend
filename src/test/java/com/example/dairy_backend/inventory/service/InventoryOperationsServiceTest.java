package com.example.dairy_backend.inventory.service;

import com.example.dairy_backend.branch.service.BranchService;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.inventory.dto.InventoryOperationDtos.CreateTransferRequest;
import com.example.dairy_backend.inventory.dto.InventoryOperationDtos.ReturnRequest;
import com.example.dairy_backend.inventory.repository.*;
import com.example.dairy_backend.product.service.ProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class InventoryOperationsServiceTest {

    @Mock private StockBalanceRepository balanceRepo;
    @Mock private StockBatchRepository batchRepo;
    @Mock private InventoryTransactionRepository txnRepo;
    @Mock private StockReservationRepository reservationRepo;
    @Mock private StockTransferRepository transferRepo;
    @Mock private StockTransferItemRepository transferItemRepo;
    @Mock private InventoryReturnRepository returnRepo;
    @Mock private BranchService branchService;
    @Mock private ProductService productService;

    @InjectMocks
    private InventoryOperationsService service;

    @Test
    void createTransferRejectsSameSourceAndDestinationBranch() {
        CreateTransferRequest request = new CreateTransferRequest(
                10L, 10L, List.of(), "invalid transfer");

        assertThrows(BusinessException.class, () -> service.createTransfer(request, 1L));
        verifyNoInteractions(balanceRepo, batchRepo, txnRepo, reservationRepo,
                transferRepo, transferItemRepo, returnRepo, branchService, productService);
    }

    @Test
    void recordReturnRejectsQuantityMismatchBeforeChangingStock() {
        ReturnRequest request = new ReturnRequest(
                10L, 20L, 30L,
                new BigDecimal("5.000"),
                new BigDecimal("3.000"),
                new BigDecimal("1.000"),
                LocalDate.now().plusDays(2),
                "Customer returned damaged goods");

        assertThrows(BusinessException.class, () -> service.recordReturn(request, 1L));
        verifyNoInteractions(balanceRepo, batchRepo, txnRepo, reservationRepo,
                transferRepo, transferItemRepo, returnRepo, branchService, productService);
    }
}
