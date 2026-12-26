package com.example.dairy_backend.customer.controller;

import com.example.dairy_backend.customer.dto.CustomerDtos.*;
import com.example.dairy_backend.customer.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/customers")
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
@RequiredArgsConstructor
public class CustomerAdminController {

    private final CustomerService customerService;

    @GetMapping
    public List<CustomerResponse> list(@RequestParam(required = false) Long branchId) {
        return customerService.listCustomers(branchId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse create(@Valid @RequestBody CreateCustomerRequest req) {
        return customerService.createCustomer(req);
    }

    @GetMapping("/{id}")
    public CustomerResponse get(@PathVariable Long id) {
        return customerService.getCustomer(id);
    }

    @PutMapping("/{id}")
    public CustomerResponse update(@PathVariable Long id, @Valid @RequestBody UpdateCustomerRequest req) {
        return customerService.updateCustomer(id, req);
    }

    @PatchMapping("/{id}/status")
    public CustomerResponse updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req) {
        return customerService.updateCustomerStatus(id, req.status());
    }

    @GetMapping("/{id}/addresses")
    public List<AddressResponse> listAddresses(@PathVariable Long id) {
        return customerService.listAddresses(id);
    }

    @PostMapping("/{id}/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse addAddress(@PathVariable Long id, @Valid @RequestBody AddressRequest req) {
        return customerService.addAddress(id, req);
    }

    @PutMapping("/{id}/addresses/{addressId}")
    public AddressResponse updateAddress(@PathVariable Long id,
                                         @PathVariable Long addressId,
                                         @Valid @RequestBody AddressRequest req) {
        return customerService.updateAddress(id, addressId, req);
    }

    @DeleteMapping("/{id}/addresses/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@PathVariable Long id, @PathVariable Long addressId) {
        customerService.deactivateAddress(id, addressId);
    }
}