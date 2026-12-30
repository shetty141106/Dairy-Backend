package com.example.dairy_backend.supplier.controller;

import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.supplier.dto.SupplierDtos.*;
import com.example.dairy_backend.supplier.service.SupplierService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/v1/admin/suppliers")
@PreAuthorize("hasAnyRole('OWNER','ADMIN')")
@RequiredArgsConstructor
public class SupplierAdminController {
    private final SupplierService service;
    @GetMapping public List<SupplierResponse> list(@RequestParam(required=false) String q,
        @RequestParam(required=false) ActiveStatus status) { return service.list(q,status); }
    @GetMapping("/{id}") public SupplierResponse get(@PathVariable Long id) { return service.get(id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public SupplierResponse create(@Valid @RequestBody SupplierRequest req,@AuthenticationPrincipal CurrentUser user) {
        return service.create(req,user.userId());
    }
    @PutMapping("/{id}") public SupplierResponse update(@PathVariable Long id,@Valid @RequestBody SupplierRequest req,
        @AuthenticationPrincipal CurrentUser user) { return service.update(id,req,user.userId()); }
    @PatchMapping("/{id}/status") public SupplierResponse status(@PathVariable Long id,
        @Valid @RequestBody SupplierStatusRequest req,@AuthenticationPrincipal CurrentUser user) {
        return service.changeStatus(id,req.status(),user.userId());
    }
}