package com.example.dairy_backend.customer.controller;

import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.customer.dto.CustomerDtos.*;
import com.example.dairy_backend.customer.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/customer")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class CustomerSelfController {

    private final CustomerService customerService;

    @GetMapping("/me")
    public CustomerResponse me(@AuthenticationPrincipal CurrentUser user) {
        return customerService.getCustomer(user.userId());
    }

    @PutMapping("/me")
    public CustomerResponse updateMe(@AuthenticationPrincipal CurrentUser user,
                                     @Valid @RequestBody UpdateSelfProfileRequest req) {
        return customerService.updateSelfProfile(user.userId(), req);
    }

    @GetMapping("/addresses")
    public List<AddressResponse> listAddresses(@AuthenticationPrincipal CurrentUser user) {
        return customerService.listAddresses(user.userId());
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse addAddress(@AuthenticationPrincipal CurrentUser user,
                                      @Valid @RequestBody AddressRequest req) {
        return customerService.addAddress(user.userId(), req);
    }

    @PutMapping("/addresses/{id}")
    public AddressResponse updateAddress(@AuthenticationPrincipal CurrentUser user,
                                         @PathVariable Long id,
                                         @Valid @RequestBody AddressRequest req) {
        return customerService.updateAddress(user.userId(), id, req);
    }

    @PatchMapping("/addresses/{id}/default")
    public AddressResponse setDefault(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return customerService.setDefaultAddress(user.userId(), id);
    }

    @DeleteMapping("/addresses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        customerService.deactivateAddress(user.userId(), id);
    }
}