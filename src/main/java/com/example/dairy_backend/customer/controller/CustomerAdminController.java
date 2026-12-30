package com.example.dairy_backend.customer.controller;

import com.example.dairy_backend.customer.dto.CustomerDtos.*;
import com.example.dairy_backend.customer.service.CustomerService;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.common.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/customers")
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
@RequiredArgsConstructor
public class CustomerAdminController {

    private final CustomerService customerService;
    private final BranchAccessService branchAccessService;

    @GetMapping
    public List<CustomerResponse> list(@RequestParam(required = false) Long branchId,
                                       @AuthenticationPrincipal CurrentUser user) {
        return customerService.listCustomers(branchAccessService.resolveBranchId(user, branchId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('CUSTOMER_WRITE')")
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse create(@Valid @RequestBody CreateCustomerRequest req,
                                      @AuthenticationPrincipal CurrentUser user) {
        branchAccessService.assertCanAccessBranch(user, req.branchId());
        return customerService.createCustomer(req);
    }

    @GetMapping("/{id}")
    public CustomerResponse get(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        assertCustomerAccess(id, user);
        return customerService.getCustomer(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('CUSTOMER_WRITE')")
    public CustomerResponse update(@PathVariable Long id, @Valid @RequestBody UpdateCustomerRequest req,
                                       @AuthenticationPrincipal CurrentUser user) {
        assertCustomerAccess(id, user);
        return customerService.updateCustomer(id, req);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('CUSTOMER_WRITE')")
    public CustomerResponse updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req,
                                             @AuthenticationPrincipal CurrentUser user) {
        assertCustomerAccess(id, user);
        return customerService.updateCustomerStatus(id, req.status());
    }

    @GetMapping("/{id}/addresses")
    public List<AddressResponse> listAddresses(@PathVariable Long id,
                                               @AuthenticationPrincipal CurrentUser user) {
        assertCustomerAccess(id, user);
        return customerService.listAddresses(id);
    }

    @PostMapping("/{id}/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse addAddress(@PathVariable Long id, @Valid @RequestBody AddressRequest req,
                                          @AuthenticationPrincipal CurrentUser user) {
        assertCustomerAccess(id, user);
        return customerService.addAddress(id, req);
    }

    @PutMapping("/{id}/addresses/{addressId}")
    public AddressResponse updateAddress(@PathVariable Long id,
                                         @PathVariable Long addressId,
                                         @Valid @RequestBody AddressRequest req,
                                                @AuthenticationPrincipal CurrentUser user) {
        assertCustomerAccess(id, user);
        return customerService.updateAddress(id, addressId, req);
    }

    @DeleteMapping("/{id}/addresses/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@PathVariable Long id, @PathVariable Long addressId,
                               @AuthenticationPrincipal CurrentUser user) {
        assertCustomerAccess(id, user);
        customerService.deactivateAddress(id, addressId);
    }
    private void assertCustomerAccess(Long customerId, CurrentUser user) {
        branchAccessService.assertCanAccessBranch(
                user, customerService.findCustomer(customerId).getBranch().getId());
    }
}
