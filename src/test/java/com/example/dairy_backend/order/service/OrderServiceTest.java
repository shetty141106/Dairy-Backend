package com.example.dairy_backend.order.service;

import com.example.dairy_backend.branch.repository.DeliverySlotRepository;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.customer.entity.Customer;
import com.example.dairy_backend.customer.entity.CustomerAddress;
import com.example.dairy_backend.customer.entity.CustomerStatus;
import com.example.dairy_backend.customer.service.CustomerService;
import com.example.dairy_backend.inventory.service.InventoryService;
import com.example.dairy_backend.order.entity.Order;
import com.example.dairy_backend.order.repository.OrderRepository;
import com.example.dairy_backend.order.repository.OrderStatusHistoryRepository;
import com.example.dairy_backend.product.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository orderRepo;
    @Mock private OrderStatusHistoryRepository historyRepo;
    @Mock private DeliverySlotRepository slotRepo;
    @Mock private CustomerService customerService;
    @Mock private ProductService productService;
    @Mock private InventoryService inventoryService;
    @Mock private OrderStateMachine stateMachine;
    @Mock private BranchAccessService branchAccessService;
    @Mock private ObjectMapper objectMapper;

    @InjectMocks
    private OrderService service;

    @Test
    void blockedCustomerCannotPlaceOrder() {
        Customer customer = new Customer();
        customer.setStatus(CustomerStatus.BLOCKED);
        when(customerService.findCustomer(41L)).thenReturn(customer);
        when(customerService.findAddress(12L, 41L)).thenReturn(new CustomerAddress());

        assertThrows(BusinessException.class, () -> service.placeCustomerOrder(
                41L, new com.example.dairy_backend.order.dto.OrderDtos.PlaceOrderRequest(
                        12L, java.time.LocalDate.now().plusDays(3), 7L, null, java.util.List.of()
                )));

        verify(slotRepo, never()).findById(anyLong());
        verifyNoInteractions(orderRepo, historyRepo, inventoryService, productService);
    }

    @Test
    void inactiveCustomerCannotPlaceOrder() {
        Customer customer = new Customer();
        customer.setStatus(CustomerStatus.INACTIVE);
        when(customerService.findCustomer(42L)).thenReturn(customer);
        when(customerService.findAddress(13L, 42L)).thenReturn(new CustomerAddress());

        assertThrows(BusinessException.class, () -> service.placeCustomerOrder(
                42L, new com.example.dairy_backend.order.dto.OrderDtos.PlaceOrderRequest(
                        13L, java.time.LocalDate.now().plusDays(3), 8L, null, java.util.List.of()
                )));

        verify(slotRepo, never()).findById(anyLong());
        verifyNoInteractions(orderRepo, historyRepo, inventoryService, productService);
    }
    @Test
    void idempotencyKeyCannotBeReusedWithDifferentPayload() throws Exception {
        when(objectMapper.writeValueAsBytes(any()))
                .thenReturn("same-serialized-input".getBytes(StandardCharsets.UTF_8));

        Customer existingCustomer = new Customer();
        existingCustomer.setUserId(41L);
        Order existingOrder = new Order();
        existingOrder.setCustomer(existingCustomer);
        existingOrder.setRequestHash("different-request-hash");
        when(orderRepo.findByIdempotencyKey("order-key")).thenReturn(Optional.of(existingOrder));

        var request = new com.example.dairy_backend.order.dto.OrderDtos.PlaceOrderRequest(
                12L, java.time.LocalDate.now().plusDays(3), 7L, null, java.util.List.of()
        );

        assertThrows(BusinessException.class,
                () -> service.placeCustomerOrder(41L, request, "order-key"));

        verifyNoInteractions(customerService, slotRepo, inventoryService, productService);
    }
}

